package dev.xcolorful.customgun.client.compat.itemphysic;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.compat.ClientModCompat;
import dev.xcolorful.customgun.client.util.ClientModelUtils;
import dev.xcolorful.customgun.client.util.ClientRenderHelper;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import dev.xcolorful.customgun.core.util.Mth;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * ItemPhysic 掉落物渲染兼容
 * <ul>
 *     <li>ItemPhysic 渲染掉落物前会把 pose 旋转 {@code XP(90°)}，再叠加 {@code ZP(yaw)}</li>
 *     <li>掉落物还会追加 {@code YP(xRot)} 翻滚：{@code [1.20.1, 1.21.4)} 判定 {@code entity.getAge() != 0}；
 *     {@code [1.21.4, )} 判定 render state 的 {@code ageInTicks != 0}（入口在 {@code ageInTicks < 1} 时仍走原版）</li>
 *     <li>CGC 的 {@code GROUND} 定位变换（ground_origin）是按原版姿态编写的，叠加这层旋转后枪械/配件/弹药会立起来或翻倒</li>
 *     <li>最终导致模型下半截在地里，这个视觉效果是没有必要提供“取消内置兼容”的</li>
 *     <li>如刚需强行接管，则自行 {@link #setAvailable} 或 Mixin</li>
 * </ul>
 * 修复方式
 * <ul>
 *     <li>[1.20.1, 1.21.1) 实体 pose 是摄像机空间：先左乘摄像机旋转的逆得到局部旋转，再按原版姿态重建旋转与水平位置（枪口与地面平行、保留掉落物朝向），
 *     见 {@link #normalizeGroundPose_1_20_x}</li>
 *     <li>[1.21.1, 26.2) 实体 pose 已是世界空间，直接按原版姿态重建旋转与水平位置，
 *     见 {@link #normalizeGroundPose_1_21_x}</li>
 *     <li>[26.2, ) 改为延迟渲染，先抽取全部 render state 再统一提交，提交期 pose 仍是世界空间，
 *     见 {@link #normalizeGroundPose_26_2}</li>
 *     <li>[1.21.6, ) 原版抬升换成 {@code -aabb.minY + 0.0625}，移植时见常量注释</li>
 *     <li>竖直方向不沿用原版抬升：几乎所有枪包/配件/弹药在制作时就以 Blockbench 的 {@code 0 0 0} 作为 ground 位置</li>
 *     <li>所以在定位组/缩放变换之后由 {@link #alignGroundNode} 把模型原点（pose 平移）对齐到掉落物实体碰撞箱最低点（{@code ItemEntity} 的实体 y，即包围盒 minY），不考虑模型其他部分</li>
 *     <li>代价是枪在空中也不再翻滚（渲染侧拿不到 onGround）</li>
 * </ul>
 * 额外开销
 * <ul>
 *     <li>{@link #normalizeGroundPose} 仅在 {@code GROUND} 且命中 ItemPhysic 时执行，只产生少量 {@link Vector3f}/{@link Matrix3f} 临时对象</li>
 *     <li>{@link #alignGroundNode} 每次命中只做一次矩阵点变换：不遍历模型、不查节点、不建缓存</li>
 *     <li>未安装 ItemPhysic 时两个方法都是空调用</li>
 * </ul>
 */
public class ItemPhysicCompat {

    public static final String MOD_ID = "itemphysic";

    private static boolean available = false;

    @ApiStatus.Internal
    public static void setAvailable(boolean bool) {
        available = bool;
    }

    public static void init() {
        if (!CustomGun.getMcRegistry().isModLoaded(ItemPhysicCompat.MOD_ID)) return;

        try {
            available = true;
            ClientModCompat.onBuiltinCompatLoaded(ItemPhysicCompat.MOD_ID);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize Item Physic compatibility", e);
        }
    }

    /**
     * 在 {@code GROUND} 渲染最前面调用，把 ItemPhysic 叠加在掉落物上的旋转与水平位移还原成原版姿态
     * <ul>
     *     <li>返回非 {@code null} 时，必须在同一帧应用完定位组与缩放变换之后调用 {@link #alignGroundNode}</li>
     *     <li>竖直位置不在本方法确定：模型原点在定位组变换后的实际位置只有变换完才知道</li>
     * </ul>
     * @return 反推出的实体位置（y 为碰撞箱最低点）；未安装 ItemPhysic 或当前不是 ItemPhysic 的掉落物 pose 时为 {@code null}
     */
    public static @Nullable Vector3f normalizeGroundPose(PoseStack poseStack) {
        if (!available) return null;

        // [1.20.1, 1.21.1)
        return normalizeGroundPose_1_20_x(poseStack);

        // [1.21.1, 26.2)
//        return normalizeGroundPose_1_21_x(poseStack);

        // [26.2, )
//        return normalizeGroundPose_26_2(poseStack);
    }

    /**
     * 在定位组与缩放变换之后调用：把 Blockbench 的 {@code 0 0 0}（各枪包约定的 ground 位置）对齐到掉落物碰撞箱最低点
     * <ul>
     *     Blockbench 的 {@code 0 0 0} 在 CGC 的渲染模型空间里不是原点：
     *     <li>{@link ClientModelUtils#pivot_BEtoJE} 给根骨骼补了 {@code 24/16} 的渲染原点</li>
     *     <li>所以模型空间坐标是 {@code (x/16, 24/16 - y/16, z/16)}，Blockbench {@code 0 0 0} 落在 {@code (0, 1.5, 0)}</li>
     *     <li>按 pose 原点对齐会整体下沉 1.5（再乘显示缩放）</li>
     *     <li>枪/配件/弹药都按 pose 变换后的 {@code 0 0 0} 对齐，不区分配置节点</li>
     *     <li>只改平移列（沿实体世界向上），不改姿态与法线</li>
     * </ul>
     */
    public static void alignGroundNode(PoseStack poseStack, @Nullable Vector3f entityPosition) {
        if (entityPosition == null) return;

        // [1.20.1, 1.21.1) 摄像机空间：把实体世界向上换算到 pose 平移所在空间
        Matrix3f cameraInverse = cameraRotationInverse();
        Vector3f up = new Matrix3f(cameraInverse).invert().transform(new Vector3f(0.0F, 1.0F, 0.0F));

        // [1.21.1, ) 世界空间
//        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);

        Matrix4f pose = poseStack.last().pose();
        Vector3f blockbenchOrigin = pose.transformPosition(new Vector3f(0.0F, BEDROCK_RENDER_ORIGIN_Y, 0.0F));
        float originY = blockbenchOrigin.x * up.x + blockbenchOrigin.y * up.y + blockbenchOrigin.z * up.z;
        float delta = entityPosition.y - originY;
        if (Math.abs(delta) < 1.0E-5F) return;

        pose.m30(pose.m30() + up.x * delta)
                .m31(pose.m31() + up.y * delta)
                .m32(pose.m32() + up.z * delta);
    }

    /**
     * CGC 渲染模型空间里的 Blockbench 原点高度
     * <ul>
     *     <li>{@link ClientModelUtils#pivot_BEtoJE}：根骨骼 y = {@code 24 - pivot.y}（1/16 单位），x/z 不变</li>
     *     <li>所以 Blockbench 坐标 {@code (x, y, z)} 映射到渲染模型空间 {@code (x/16, 24/16 - y/16, z/16)}</li>
     * </ul>
     */
    private static final float BEDROCK_RENDER_ORIGIN_Y = 1.5F;

    /**
     * ItemPhysic 的 {@code translate(0, 0, z)}，[1.20.1, 1.21.4) 与 [1.21.6, )
     * <ul>
     *     <li>源码为 {@code -0.04 - bobOffs·0.05/(2π)}，{@code bobOffs} 在 [0, 2π) 随机</li>
     *     <li>取中间值 {@code -0.065}，竖直误差不超过 ±0.025</li>
     *     <li>[1.21.4, 1.21.6) 内只有 1.21.4 分支需要换：ItemPhysic 1.8.4 用 {@code isGui3d} 判定，改用 {@link ItemPhysicCompatAddon#ITEM_PHYSIC_OFFSET}</li>
     *     <li>1.21.6 起判定改回 {@code usesBlockLight}（{@code isBlock}），CGC 物品不是方块；1.21.10/26.1.2/26.2 的 ItemPhysic 同样走 {@code isBlock}</li>
     * </ul>
     */
    static final float ITEM_PHYSIC_Z_OFFSET = -0.065F;
    /**
     * 原版 {@code ItemEntityRenderer} 的抬升
     * <ul>
     *     <li>[1.20.1, 1.21.6) {@code f1 + 0.25·f2}，{@code f2} 是 ground display 的 scale.y
     *     （builtin/entity 为 1）；{@code f1} 是 0~0.2 的浮动，取平均 0.1</li>
     *     <li>[1.21.6, ) 改为 {@code f1 - aabb.minY + 0.0625}；本方法拿不到模型包围盒，
     *     且该抬升只影响中间姿态，最终竖直位置由 {@link #alignGroundNode} 完全覆盖，因此继续沿用本常量</li>
     *     <li>本常量只作姿态还原时的初始值，最终竖直位置由 {@link #alignGroundNode} 覆盖</li>
     * </ul>
     */
    private static final float VANILLA_GROUND_LIFT = 0.35F;

    // --------1.20.x--------

    /**
     * [1.20.1, 1.21.1)
     * <ul>
     *     <li>实体 {@link PoseStack} 处于摄像机空间</li>
     *     <li>{@code GameRenderer} 把 {@code Rz(roll)·Rx(pitch)·Ry(yaw+180)} 写进交给 {@code LevelRenderer} 的 pose</li>
     *     <li>ItemPhysic 的旋转叠在这层之后，所以 pose 的线性部分是 {@code C·R_local}</li>
     *     <li>先用摄像机旋转的逆还原出局部旋转 {@code R_local = C⁻¹·M}；直接对整条 pose 求逆会把摄像机旋转一起抹掉，且会让判据随视角变化偶发命中</li>
     * </ul>
     */
//    @Deprecated(since = "1.21.1")
    public static @Nullable Vector3f normalizeGroundPose_1_20_x(PoseStack poseStack) {
        Matrix4f pose = poseStack.last().pose();

        // 摄像机空间
        Matrix3f cameraInverse = cameraRotationInverse();
        Matrix3f localRotation = cameraInverse.mul(pose.get3x3(new Matrix3f()), new Matrix3f());

        // ItemPhysic 局部旋转 Rx(90°)·Rz(yaw)·Ry(xRot)：模型 +Y 轴像的 y 分量为 0；原版 Ry(spin) 为 1
        if (Math.abs(localRotation.m11()) > 1.0E-4F) return null;

        // 从局部旋转的 +Y 轴像 (-sin yaw, 0, cos yaw) 还原掉落物朝向
        float yaw = (float) Math.atan2(-localRotation.m10(), localRotation.m12());

        Vector3f centerOffset = new Vector3f(-0.5F, -0.5F, -0.5F); // [1.20.1, 1.21.4) ItemRenderer 的 translate(-0.5,-0.5,-0.5)

        // ItemPhysic 的平移 = C·(实体位置 + R1·(0,0,dz) + R_local·centerOffset)，先反推出实体位置
        Vector3f itemPhysicOffset = new Matrix3f()
                .rotationX((float) (Math.PI / 2))
                .rotateZ(yaw)
                .transform(new Vector3f(0.0F, 0.0F, ITEM_PHYSIC_Z_OFFSET));
        itemPhysicOffset.add(localRotation.transform(new Vector3f(centerOffset)));
        Vector3f entityPosition = cameraInverse.transform(new Vector3f(pose.m30(), pose.m31(), pose.m32())).sub(itemPhysicOffset);

        // 原版姿态：抬升 + 保留掉落物朝向
        Matrix3f spin = new Matrix3f().rotationY(yaw);
        Vector3f vanillaTranslation = new Vector3f(entityPosition)
                .add(0.0F, VANILLA_GROUND_LIFT, 0.0F)
                .add(spin.transform(new Vector3f(centerOffset)));
        new Matrix3f(cameraInverse).invert().transform(vanillaTranslation);
        pose.m30(vanillaTranslation.x).m31(vanillaTranslation.y).m32(vanillaTranslation.z);

        // 旋转：C·R_local·(R_local⁻¹·Ry(yaw)) = C·Ry(yaw)
        Matrix3f compensation = new Matrix3f(localRotation).invert().mul(spin, new Matrix3f());
        ClientRenderHelper.rotate(poseStack, compensation.getNormalizedRotation(new Quaternionf()));

        return entityPosition;
    }
    /**
     * 摄像机旋转的逆，对应 {@code GameRenderer} 写入 pose 的 {@code Rz(roll)·Rx(pitch)·Ry(yaw+180)} 的逆
     * <ul>
     *     <li>roll 默认 0，只有第三方模组会设置；非 0 时判据不命中，只是不接管，不会画错</li>
     * </ul>
     */
//    @Deprecated(since = "1.21.1")
    private static Matrix3f cameraRotationInverse() {
        Camera camera = ClientRenderUtils.getMainCamera(Minecraft.getInstance());
        float pitch = ClientRenderUtils.getCameraXRot(camera) * Mth.DEG_TO_RAD;
        float yaw = ClientRenderUtils.getCameraYRot(camera) * Mth.DEG_TO_RAD;
        return new Matrix3f()
                .rotationY(-(yaw + (float) Math.PI))
                .rotateX(-pitch);
    }

    // --------1.21.x--------

    /**
     * 物品渲染前的一次 {@code translate(-0.5,-0.5,-0.5)}，[1.21.1, )
     * <ul>
     *     <li>[1.21.1, 1.21.10) 位于 {@code ItemRenderer.render} / {@code ItemStackRenderState.LayerRenderState.render}</li>
     *     <li>[1.21.10, ) 移入 {@code ItemTransform.apply}（{@code NO_TRANSFORM} 也会平移），位置不变；26.1.2/26.2 已确认</li>
     * </ul>
     */
    @ApiStatus.AvailableSince("1.21.1")
    private static final Vector3f CENTER_OFFSET = new Vector3f(-0.5F, -0.5F, -0.5F);

    /**
     * [1.21.1, )
     * <ul>
     *     <li>实体 {@link PoseStack} 是世界空间</li>
     *     <li>{@code LevelRenderer} 用矩阵传摄像机</li>
     *     <li>实体渲染拿到的是"实体位置 - 摄像机位置"的纯平移，ItemPhysic 的旋转直接叠在这层上</li>
     *     <li>ItemPhysic 的局部旋转为 {@code Rx(90°)·Rz(yaw)·Ry(xRot)}，模型 +Y 轴像的 y 分量恒为 0</li>
     *     <li>原版 {@code ItemEntityRenderer} 只有 {@code Ry(spin)}，该分量为 1，因此可据此区分</li>
     *     <li>位移也要还原：ItemPhysic 的平移是在它自己的旋转系里算的，只撤销旋转会留下 {@code R_local·(-0.5,-0.5,-0.5)} 的竖直分量</li>
     *     <li>该分量随落地时冻结的 xRot 变化，表现为掉落物时高时低（最多约 1 格）</li>
     *     <li>这里反推出实体位置，再套用原版的抬升与 {@code -0.5} 居中</li>
     *     <li>保留 ItemPhysic 的 {@code entity.getYRot()} 作为掉落物朝向，避免所有枪都朝同一个方向</li>
     * </ul>
     * [1.21.4, )
     * <ul>
     *     <li>ItemPhysic 把 yRot 存进 render state</li>
     *     <li>[1.21.4, 1.21.10) 抽取后立即渲染，可按实体冻结首次朝向</li>
     *     <li>[1.21.10, ) 抽取与提交分离且状态每帧新建，冻结时必须在提交阶段取回实体 id（见 {@link ItemPhysicCompatAddon}）</li>
     * </ul>
     */
    @ApiStatus.AvailableSince("1.21.1")
    public static @Nullable Vector3f normalizeGroundPose_1_21_x(PoseStack poseStack) {
        Matrix4f pose = poseStack.last().pose();
        Matrix3f localRotation = pose.get3x3(new Matrix3f());

        // ItemPhysic 局部旋转 Rx(90°)·Rz(yaw)·Ry(xRot)：模型 +Y 轴像的 y 分量为 0；原版 Ry(spin) 为 1
        if (Math.abs(localRotation.m11()) > 1.0E-4F) return null;

        float yaw;
//        float poseYaw; // [1.21.4, )
//        float headingYaw; // [1.21.4, )
        {
            // [1.21.1, 1.21.4)
            // 从局部旋转的 +Y 轴像 (-sin yaw, 0, cos yaw) 还原掉落物朝向
            yaw = (float) Math.atan2(-localRotation.m10(), localRotation.m12());

            // [1.21.4, ) 最终朝向按实体冻结（1.21.10 起在提交阶段取回实体 id）；反推位置仍用 pose 自己的 yaw
//            poseYaw = (float) Math.atan2(-localRotation.m10(), localRotation.m12());
//            headingYaw = ItemPhysicCompatAddon.headingFor(ItemPhysicCompatAddon.renderedItemEntityId, poseYaw);
        }

        // ItemPhysic 的平移 = 实体位置 + R1·(0,0,dz) + R_local·centerOffset，先反推出实体位置
        Vector3f itemPhysicOffset = new Matrix3f()
                .rotationX((float) (Math.PI / 2))
                // [1.21.1, 1.21.4)
                .rotateZ(yaw)
                // [1.21.4, )
//                .rotateZ(poseYaw)
                // [1.20.1, 1.21.4) 与 [1.21.6, ) 非方块物品：translate(0, 0, -0.04 - bobOffs·0.05/(2π))
                .transform(new Vector3f(0.0F, 0.0F, ITEM_PHYSIC_Z_OFFSET));
                // [1.21.4, 1.21.6) ItemPhysic 1.8.4 用 isGui3d：translate(0, -0.2, -0.08)
//                .transform(new Vector3f(ItemPhysicCompatAddon.ITEM_PHYSIC_OFFSET));
        itemPhysicOffset.add(localRotation.transform(new Vector3f(CENTER_OFFSET)));
        Vector3f entityPosition = new Vector3f(pose.m30(), pose.m31(), pose.m32()).sub(itemPhysicOffset);

        // 原版姿态：抬升 + 保留掉落物朝向
        Matrix3f spin = new Matrix3f()
                .rotationY(
                        yaw // [1.21.1, 1.21.4)
//                        headingYaw // [1.21.4, )
                );
        Vector3f vanillaTranslation = new Vector3f(entityPosition)
                .add(0.0F, VANILLA_GROUND_LIFT, 0.0F)
                .add(spin.transform(new Vector3f(CENTER_OFFSET)));
        pose.m30(vanillaTranslation.x).m31(vanillaTranslation.y).m32(vanillaTranslation.z);

        // 旋转：R_local·(R_local⁻¹·Ry(yaw)) = Ry(yaw)
        Matrix3f compensation = new Matrix3f(localRotation).invert().mul(spin, new Matrix3f());
        ClientRenderHelper.rotate(poseStack, compensation.getNormalizedRotation(new Quaternionf()));

        return entityPosition;
    }

    // --------26.2--------

    /**
     * [26.2, )
     * <ul>
     *     <li>延迟渲染：{@code LevelExtractor} 先抽取全部 {@code EntityRenderState}，{@code LevelRenderer.submitEntities} 随后统一提交</li>
     *     <li>提交时 {@code EntityRenderDispatcher.submit} 仍以「实体位置 - 摄像机位置」给纯平移，pose 线性部分是世界空间</li>
     *     <li>26.2 ItemPhysic 1.8.15 在 {@code ItemPhysicClient.submit} 里按与 1.21.x 相同的顺序
     *     {@code XP(90°)·ZP(rotY)·translate(0,0,dz)·YP(xRot)} 修改 pose，再调用 {@code ItemStackRenderState.submit}</li>
     *     <li>局部旋转仍为 {@code Rx(90°)·Rz(yaw)·Ry(xRot)}，模型 +Y 轴像的 y 分量恒为 0；原版只有 {@code Ry(spin)}，该分量为 1</li>
     *     <li>{@code -0.5} 由 {@code ItemTransform.apply} 的 {@code NO_TRANSFORM} 分支写入，仍在本次 pose 内，{@link #CENTER_OFFSET} 继续有效</li>
     *     <li>位移判定取 {@code usesBlockLight()}，CGC 物品 {@code gui_light: front} 为 false，走 {@link #ITEM_PHYSIC_Z_OFFSET}</li>
     *     <li>抽取与提交分离、每次抽取都新建 render state，朝向冻结必须在提交阶段按 state 取回实体 id，见 {@link ItemPhysicCompatAddon}</li>
     *     <li>竖直位置最终由 {@link #alignGroundNode} 决定，原版抬升公式的变化不影响结果</li>
     * </ul>
     */
    @ApiStatus.AvailableSince("26.2")
    public static @Nullable Vector3f normalizeGroundPose_26_2(PoseStack poseStack) {
        Matrix4f pose = poseStack.last().pose();
        Matrix3f localRotation = pose.get3x3(new Matrix3f());

        // ItemPhysic 局部旋转 Rx(90°)·Rz(yaw)·Ry(xRot)：模型 +Y 轴像的 y 分量为 0；原版 Ry(spin) 为 1
        if (Math.abs(localRotation.m11()) > 1.0E-4F) return null;

        // 反推实体位置仍用 pose 自己的 yaw；最终朝向按实体冻结（提交阶段取回实体 id）
        float poseYaw = (float) Math.atan2(-localRotation.m10(), localRotation.m12());
        float headingYaw = ItemPhysicCompatAddon.headingFor(ItemPhysicCompatAddon.renderedItemEntityId, poseYaw);

        // ItemPhysic 的平移 = 实体位置 + R1·(0,0,dz) + R_local·centerOffset，先反推出实体位置
        Vector3f itemPhysicOffset = new Matrix3f()
                .rotationX((float) (Math.PI / 2))
                .rotateZ(poseYaw)
                .transform(new Vector3f(0.0F, 0.0F, ITEM_PHYSIC_Z_OFFSET));
        itemPhysicOffset.add(localRotation.transform(new Vector3f(CENTER_OFFSET)));
        Vector3f entityPosition = new Vector3f(pose.m30(), pose.m31(), pose.m32()).sub(itemPhysicOffset);

        // 原版姿态：抬升 + 保留掉落物朝向
        Matrix3f spin = new Matrix3f().rotationY(headingYaw);
        Vector3f vanillaTranslation = new Vector3f(entityPosition)
                .add(0.0F, VANILLA_GROUND_LIFT, 0.0F)
                .add(spin.transform(new Vector3f(CENTER_OFFSET)));
        pose.m30(vanillaTranslation.x).m31(vanillaTranslation.y).m32(vanillaTranslation.z);

        // 旋转：R_local·(R_local⁻¹·Ry(yaw)) = Ry(yaw)
        Matrix3f compensation = new Matrix3f(localRotation).invert().mul(spin, new Matrix3f());
        ClientRenderHelper.rotate(poseStack, compensation.getNormalizedRotation(new Quaternionf()));

        return entityPosition;
    }

}
