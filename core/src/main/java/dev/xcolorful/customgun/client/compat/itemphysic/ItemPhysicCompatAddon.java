package dev.xcolorful.customgun.client.compat.itemphysic;

import dev.xcolorful.customgun.client.mixin.renderer.ItemEntityRendererMixin;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * [1.21.4, ) ItemPhysic 兼容
 * <ul>
 *     <li>ItemPhysic 1.8.4-1.8.15 的旋转公式完全相同，yRot 都取自 render state 的 {@code rotY}（extract 时写入 {@code entity.getYRot()}）</li>
 * </ul>
 * [1.21.4, 1.21.10)
 * <ul>
 *     <li>原版复用同一个 {@code EntityRenderer} state</li>
 *     <li>抽取后立即渲染 → 抽取期捕获的实体 id 有效，见 {@link #captureItemEntity(ItemEntity)}</li>
 * </ul>
 * [1.21.10, )
 * <ul>
 *     <li>原版每次抽取都新建 state</li>
 *     <li>先抽完整场景再统一提交（{@code LevelExtractor} 填 {@code LevelRenderState.entityRenderStates}，{@code LevelRenderer.submitEntities} 提交）→ 抽取期不能直接写 {@link #renderedItemEntityId}</li>
 *     <li>改为按 state 记录、提交阶段取回，见 {@link #captureExtracted(ItemEntityRenderState, ItemEntity)} / {@link #captureSubmitting(ItemEntityRenderState)}</li>
 *     <li>冻结只影响最终 {@code Ry(yaw)} 的取值，反推实体位置仍用 pose 自己的 yaw</li>
 * </ul>
 * 按源码
 * <ul>
 *     <li>pose 的 +Y 轴像恒为 {@code (-sin yaw, 0, cos yaw)}，yaw 与 xRot 无关、且等于实体的 yRot（生成后不变）</li>
 *     <li>冻结是 1.21.4/1.21.6 实测出现落地 yaw 跳变后的兜底，移植时按该版本的 {@code EntityRenderer.createRenderState} 与抽取/提交时序确认</li>
 * </ul>
 */
@ApiStatus.AvailableSince("1.21.4")
public class ItemPhysicCompatAddon {
    /**
     * [1.21.4, 1.21.6) ItemPhysic 1.8.4 在掉落物 pose 上的局部位移
     * <ul>
     *     <li>1.8.4 分支判定从 {@code usesBlockLight} 改成 {@code isGui3d}</li>
     *     <li>gui3d 物品（CGC 的枪/配件/弹药）改走 {@code translate(0, -0.2, -0.08)}，不再叠加 {@link ItemPhysicCompat#ITEM_PHYSIC_Z_OFFSET}</li>
     *     <li>1.21.6 起判定改成 {@code isBlock}（{@code usesBlockLight}），CGC 物品不是方块，仍走 {@link ItemPhysicCompat#ITEM_PHYSIC_Z_OFFSET}</li>
     *     <li>1.21.10、26.1.2、26.2 的 ItemPhysic 同样走 {@code isBlock}；本区间内实际只有 1.21.4 分支需要该偏移</li>
     *     <li>漏掉这段位移会把反推出的实体位置沿水平方向偏 0.2 格（偏移方向随掉落物朝向变化）</li>
     * </ul>
     */
    @Deprecated(since = "1.21.6")
    @ApiStatus.AvailableSince("1.21.4")
    static final Vector3f ITEM_PHYSIC_OFFSET = new Vector3f(0.0F, -0.2F, -0.08F);

    /**
     * 当前正在渲染的掉落物实体 id
     * <ul>
     *     <li>[1.21.4, 1.21.10) 由 {@link ItemEntityRendererMixin} 在 {@code extractRenderState} 末尾直接写入：抽取与渲染紧邻，值有效</li>
     *     <li>[1.21.10, ) 由 {@code EntityRenderDispatcher} 的提交钩子在 {@code submit} 开头按 render state 取回</li>
     * </ul>
     */
    static int renderedItemEntityId = Integer.MIN_VALUE;

    /**
     * 抽取阶段记下的「render state → 实体 id」，[1.21.10, )
     * <ul>
     *     <li>抽取与提交分成两个阶段时，中间隔着整个场景，提交时静态 id 已不可信，必须按 state 对象取回</li>
     *     <li>每次提交读取即移除，正常情况下在一帧内清空；超过上限时整体清空兜底</li>
     * </ul>
     */
    private static final Map<ItemEntityRenderState, Integer> ENTITY_ID_BY_STATE = new IdentityHashMap<>();

    @ApiStatus.Internal
    public static void captureExtracted(ItemEntityRenderState state,
                                        ItemEntity entity) {
        if (ENTITY_ID_BY_STATE.size() > 1024) ENTITY_ID_BY_STATE.clear();
        ENTITY_ID_BY_STATE.put(state, entity.getId());
    }
    @ApiStatus.Internal
    public static void captureSubmitting(ItemEntityRenderState state) {
        Integer id = ENTITY_ID_BY_STATE.remove(state);
        if (id != null) renderedItemEntityId = id;
    }

    /**
     * 每件掉落物第一次命中兼容层时确定的朝向
     * <ul>
     *     <li>实测出现“落地后朝向被定在一个新角度并保持”</li>
     *     <li>按源码 pose yaw 恒等于实体 yRot（生成后不变），所以把首次命中的朝向按实体冻结，作为兜底</li>
     *     <li>只用于最终旋转与原版居中；反推实体位置仍用 pose 自己的 yaw</li>
     * </ul>
     */
    private static final Map<Integer, Float> GROUND_HEADING_BY_ENTITY = new HashMap<>();

    /**
     * [1.21.4, 1.21.10) 抽取期捕获：抽取后立即渲染时，静态 id 即当前物品
     */
    @Deprecated(since = "1.21.10")
    @ApiStatus.Internal
    public static void captureItemEntity(ItemEntity entity) {
        renderedItemEntityId = entity.getId();
    }

    static float headingFor(int itemEntityId, float poseYaw) {
        if (itemEntityId == Integer.MIN_VALUE) return poseYaw;

        Float heading = GROUND_HEADING_BY_ENTITY.get(itemEntityId);
        if (heading != null) return heading;

        if (GROUND_HEADING_BY_ENTITY.size() > 512) GROUND_HEADING_BY_ENTITY.clear();
        GROUND_HEADING_BY_ENTITY.put(itemEntityId, poseYaw);
        return poseYaw;
    }
}
