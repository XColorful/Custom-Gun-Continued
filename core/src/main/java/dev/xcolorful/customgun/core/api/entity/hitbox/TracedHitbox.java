package dev.xcolorful.customgun.core.api.entity.hitbox;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 射线追踪得到的碰撞箱信息（延迟补偿后）
 * <ul>
 *     <li>{@code box} 用于射线裁剪的碰撞箱</li>
 *     <li>{@code eyePos} / {@code yRot} / {@code pose} 为该碰撞箱对应时刻的视觉姿态，用于命中后的爆头等判定</li>
 * </ul>
 * @param box 射线裁剪用的碰撞箱
 * @param eyePos 该时刻的眼部位置
 * @param yRot 该时刻的朝向
 * @param pose 该时刻的姿势
 */
public record TracedHitbox(AABB box, Vec3 eyePos, float yRot, Pose pose) {
}
