package dev.xcolorful.customgun.core.api.entity.shooter;

import dev.xcolorful.customgun.core.api.entity.IEntityHitboxHistory;
import dev.xcolorful.customgun.core.api.entity.ShootState;
import dev.xcolorful.customgun.core.api.entity.hitbox.IEntityHitboxHistoryGetter;
import dev.xcolorful.customgun.core.api.item.IAmmo;
import dev.xcolorful.customgun.core.util.EntityUtils;
import dev.xcolorful.customgun.core.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface IShooterState extends IShooterLatency {

    /**
     * 射手是否拥有无限弹药供应，相当于{@link IAmmo#hasInfiniteFeed}
     */
    boolean cgc$hasInfiniteAmmoFeed();

    /**
     * 枪械开火是否消耗弹药 (可无限连续射击)
     */
    boolean cgc$bypassGunFireConsumption();

    /**
     * 根据情况返回玩家应当处于的冲刺状态，在玩家切换冲刺状态的时候调用。
     * 这里的逻辑应该严格与客户端端对应，如果不对应，会出现客户端表现和服务端不符的情况。
     * （例如客户端的视觉效果是玩家在冲刺，而服务端玩家实际上没有冲刺）
     * TODO
     */
    boolean cgc$getProcessedSprintStatus(boolean sprint);

    /**
     * @return 当前射击状态，可用于不准确度计算
     */
    ShootState cgc$getShootState();

    /**
     * @param livingShooter 射手生物
     * @param latencyLerp 是否考虑 {@link IShooterLatency} 和 {@link IEntityHitboxHistory} 进行插值
     * @return 射手生物眼部位置
     */
    default @NotNull Vec3 cgc$getShooterEyePos(@Nullable LivingEntity livingShooter, boolean latencyLerp) {
        return getShooterEyePos(livingShooter, latencyLerp);
    }
    /**
     * {@link #cgc$getShooterEyePos} 的默认实现
     * <ul>
     *     碰撞箱历史插值:
     *     <li>取{@link IShooterLatency#cgc$getShooterLatencyMs()}延迟</li>
     *     <li>取{@link IEntityHitboxHistory#cgc$getHistorySnapshot(int)}碰撞箱快照，位置按小数 tick 插值，眼高取较新一帧</li>
     * </ul>
     */
    static @NotNull Vec3 getShooterEyePos(@Nullable LivingEntity livingShooter, boolean latencyLerp) {
        if (livingShooter == null) return Vec3.ZERO;

        double spawnPosX;
        double spawnPosY;
        double spawnPosZ;
        if (latencyLerp) {
            // 进行插值
            @Nullable IEntityHitboxHistory entityHitboxHistory = IEntityHitboxHistoryGetter.cgc$fromEntity(livingShooter);
            if (entityHitboxHistory != null) {
                // 查碰撞箱历史
                IShooterLatency iLivingShooter = ILivingShooterGetter.cgc$fromLivingEntity(livingShooter);
                @Nullable Vec3 historyEyePos = EntityUtils.Hitbox.getHistoryEyePos(entityHitboxHistory, iLivingShooter.cgc$getShooterLatencyMs());
                if (historyEyePos != null) return historyEyePos;
            }

            // 回退到普通插值
            spawnPosX = Mth.lerp(0.5, livingShooter.xOld, livingShooter.getX());
            spawnPosY = Mth.lerp(0.5, livingShooter.yOld, livingShooter.getY()) + livingShooter.getEyeHeight();
            spawnPosZ = Mth.lerp(0.5, livingShooter.zOld, livingShooter.getZ());
            return new Vec3(spawnPosX, spawnPosY, spawnPosZ);
        } else {
            // 不插值
            return new Vec3(livingShooter.getX(), livingShooter.getY() + livingShooter.getEyeHeight(), livingShooter.getZ());
        }
    }
}
