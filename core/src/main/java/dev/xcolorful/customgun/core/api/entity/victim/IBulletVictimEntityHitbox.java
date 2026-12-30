package dev.xcolorful.customgun.core.api.entity.victim;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.entity.hitbox.TracedHitbox;
import dev.xcolorful.customgun.core.config.sync.HeadAABBData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface IBulletVictimEntityHitbox {

    /**
     * 相对于实体眼部位置的爆头 {@link AABB}
     * <ul>
     *     <li>重载该方法即为特殊爆头判定箱</li>
     *     <li>可用于客户端渲染</li>
     * </ul>
     */
    @ApiStatus.Internal
    default @Nullable AABB cgc$getHeadAABB(Entity victimEntity) {
        var entityRl = CustomGun.getMcRegistry().getEntityTypeRl(victimEntity.getType());
        if (entityRl != null) {
            return HeadAABBData.getHeadAABB(entityRl);
        }

        return null;
    }

    /**
     * 判定目标实体在指定碰撞点下是否达成爆头
     * @param victimEntity 目标实体
     * @param hitPos 碰撞点绝对坐标
     * @param tracedHitbox 射线命中的延迟补偿后碰撞箱信息
     * @return 是否爆头
     */
    default boolean cgc$isHeadshot(Entity victimEntity, Vec3 hitPos, @NotNull TracedHitbox tracedHitbox) {
        Vec3 hitBoxPos = hitPos.subtract(tracedHitbox.eyePos()); // 相对于眼睛位置
        @Nullable AABB headAABB = this.cgc$getHeadAABB(victimEntity);
        if (headAABB != null) {
            // 有AABB配置优先用
            return headAABB.contains(hitBoxPos);
        }

        // 没有AABB就取玩家头部高度范围
        return -0.231 < hitBoxPos.y && hitBoxPos.y < 0.231;
    }
}
