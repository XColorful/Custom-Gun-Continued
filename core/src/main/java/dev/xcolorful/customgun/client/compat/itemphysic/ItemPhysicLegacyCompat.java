package dev.xcolorful.customgun.client.compat.itemphysic;

import dev.xcolorful.customgun.client.mixin.renderer.ItemEntityRendererMixin;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * [1.21.4, 1.21.10) ItemPhysic 旧版本兼容
 * <ul>
 *     <li>ItemPhysic 1.8.4/1.8.8 把 yRot 存进 render state</li>
 *     <li>而 1.21.4/1.21.6 的原版复用同一个 {@code EntityRenderer} state 实例</li>
 *     <li>实测落地时读到的 yaw 会变一次并保持，表现为落地瞬间被定在一个随机角度</li>
 *     <li>这一段需要按 {@code ItemEntity} 冻结首次命中的朝向（见 1.21.4 分支的 {@code ItemEntityRendererMixin} 与朝向缓存）</li>
 * </ul>
 * 1.21.10 起原版每次抽取都新建 render state，yRot 与实体一一对应，移植时按该版本的 {@code EntityRenderer.createRenderState} 确认
 */
//@Deprecated(since = "1.21.10")
@ApiStatus.AvailableSince("1.21.4")
public class ItemPhysicLegacyCompat {
    /**
     * ItemPhysic 1.8.4 在掉落物 pose 上的局部位移 [1.21.4, 1.21.6)
     * <ul>
     *     <li>1.8.4 分支判定从 {@code usesBlockLight} 改成 {@code isGui3d}</li>
     *     <li>gui3d 物品（CGC 的枪/配件/弹药）改走 {@code translate(0, -0.2, -0.08)}，不再叠加 {@link ItemPhysicCompat#ITEM_PHYSIC_Z_OFFSET}</li>
     *     <li>1.21.6 起判定改成 {@code isBlock}（{@code usesBlockLight}），CGC 物品不是方块，仍走 {@link ItemPhysicCompat#ITEM_PHYSIC_Z_OFFSET}</li>
     *     <li>漏掉这段位移会把反推出的实体位置沿水平方向偏 0.2 格（偏移方向随掉落物朝向变化）</li>
     * </ul>
     */
//    @Deprecated(since = "1.21.6")
    @ApiStatus.AvailableSince("1.21.4")
    static final Vector3f ITEM_PHYSIC_OFFSET = new Vector3f(0.0F, -0.2F, -0.08F);

    /**
     * 当前正在渲染的掉落物实体 id
     * <ul>
     *     <li>由 {@link ItemEntityRendererMixin} 在 {@code extractRenderState} 末尾写入</li>
     *     <li>[1.21.4, 1.21.10) 的抽取与渲染在同一帧、同一线程内紧邻执行</li>
     * </ul>
     */
    private static int renderedItemEntityId = Integer.MIN_VALUE;

    /**
     * 每件掉落物第一次命中兼容层时确定的朝向
     * <ul>
     *     <li>1.21.4 实测：ItemPhysic 的 pose 朝向在落地后不是同一个值（yaw 会变一次并保持），而实体自身的 yRot 不会变</li>
     *     <li>所以按实体 id 冻结第一次看到的朝向，之后落地不再改变</li>
     *     <li>只用于最终旋转与原版居中；反推实体位置仍用 pose 自己的 yaw</li>
     * </ul>
     */
    private static final Map<Integer, Float> GROUND_HEADING_BY_ENTITY = new HashMap<>();

    @ApiStatus.Internal
    public static void captureItemEntity(ItemEntity entity) {
        renderedItemEntityId = entity.getId();
    }

    private static float headingFor(int itemEntityId, float poseYaw) {
        if (itemEntityId == Integer.MIN_VALUE) return poseYaw;

        Float heading = GROUND_HEADING_BY_ENTITY.get(itemEntityId);
        if (heading != null) return heading;

        if (GROUND_HEADING_BY_ENTITY.size() > 512) GROUND_HEADING_BY_ENTITY.clear();
        GROUND_HEADING_BY_ENTITY.put(itemEntityId, poseYaw);
        return poseYaw;
    }
}
