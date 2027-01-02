package dev.xcolorful.customgun.core.api.entity.hitbox;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;

/**
 * 单 tick 的碰撞箱历史快照
 * <ul>
 *     <li>{@code eyeHeight} / {@code yRot} / {@code pose} 用于延迟补偿时还原当时的眼位与爆头盒</li>
 * </ul>
 * @param box 该 tick 的碰撞箱
 * @param eyeHeight 眼高
 * @param yRot 朝向
 * @param pose 姿势
 */
public record HitboxHistorySnapshot(AABB box, float eyeHeight, float yRot, Pose pose) {
}
