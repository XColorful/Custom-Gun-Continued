package dev.xcolorful.customgun.core.projectile.physics;

import dev.xcolorful.customgun.core.api.entity.shooter.ILivingShooterGetter;
import dev.xcolorful.customgun.core.api.entity.shooter.modifier.ShooterGunModifierCache;
import dev.xcolorful.customgun.core.api.item.attachment.modifier.AttachmentModifierType;
import dev.xcolorful.customgun.core.api.item.gun.modifier.IBulletSpeedModifier;
import dev.xcolorful.customgun.core.config.SyncConfig;
import dev.xcolorful.customgun.core.gun.attack._DefaultGunFire;
import dev.xcolorful.customgun.core.resource.data.data.gun._BulletData;
import dev.xcolorful.customgun.core.util.Mth;
import dev.xcolorful.customgun.core.util.RayTraceUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * 弹道模拟
 * <ul>
 *     <li>与服务端 {@link ProjectilePhysicsManager} 子弹初速度、重力、阻力保持一致，散布取 0，不模拟水中减速</li>
 *     <li>逐 tick 检测首个命中的方块或实体并停止</li>
 * </ul>
 * 临时类，等别的渲染更新再移到相应位置
 */
@Deprecated(forRemoval = true)
@ApiStatus.Internal
public class BallisticSimulation {
    private static final int MAX_SIMULATION_TICKS = 20 * 30;

    public record SimulationResult(@Nullable Entity hitEntity, @NotNull Vec3 hitPos, double distance) {}

    private record EntityHit(Entity entity, Vec3 hitPos) {}

    private BallisticSimulation() {}

    /**
     * 与 {@link _DefaultGunFire#_getGunFireContext} 的子弹速度计算保持一致
     */
    @ApiStatus.Internal
    public static float _getBulletSpeedPerTick(LivingEntity livingShooter, _BulletData bulletData) {
        @Nullable ShooterGunModifierCache shooterGunModifierCache = ILivingShooterGetter.cgc$fromLivingEntity(livingShooter).cgc$getGunModifierCache();
        @Nullable Float modifiedSpeed = shooterGunModifierCache != null
                ? IBulletSpeedModifier.getValue(shooterGunModifierCache, AttachmentModifierType.BULLET_SPEED)
                : null;
        float speed = modifiedSpeed != null ? modifiedSpeed : bulletData.getBulletSpeed();
        speed = (float) (speed * SyncConfig.getProjectileSpeedMultiplier());
        return Mth.clamp(speed / 20.0F, 0.0F, Float.MAX_VALUE);
    }

    /**
     * @param maxDistance 命中点到发射起点的最大距离，超出视为未命中
     */
    public static @Nullable SimulationResult simulate(LivingEntity livingShooter, _BulletData bulletData, double maxDistance) {
        float bulletSpeedPerTick = _getBulletSpeedPerTick(livingShooter, bulletData);
        if (!(bulletSpeedPerTick > 0.0F)) return null;

        float friction = bulletData.getFriction();
        float gravity = bulletData.getGravity();
        if (!(friction >= 0.0F) || !(friction < 1.0F)) return null;
        if (!Float.isFinite(gravity)) return null;
        int lifetimeTicks = (int) (bulletData.getLifetimeSeconds() * 20.0F);
        if (lifetimeTicks <= 0) return null;
        int maxTicks = Math.min(lifetimeTicks, MAX_SIMULATION_TICKS);

        Vec3 origin = ILivingShooterGetter.cgc$fromLivingEntity(livingShooter).cgc$getShooterEyePos(livingShooter, true);
        Vec3 shooterVelocity = livingShooter.getDeltaMovement();
        Vec3 initialVelocity = new Vec3(0.0D, 0.0D, ProjectilePhysicsManager.SPREAD_FORWARD_DISTANCE)
                .xRot(-(livingShooter.getXRot() * Mth.DEG_TO_RAD))
                .yRot(-(livingShooter.getYRot() * Mth.DEG_TO_RAD))
                .normalize()
                .scale(bulletSpeedPerTick)
                .add(shooterVelocity.x, livingShooter.onGround() ? 0.0D : shooterVelocity.y, shooterVelocity.z);
        if (!(initialVelocity.lengthSqr() > 1.0E-12D)) return null;

        Level level = livingShooter.level();
        Vec3 currentStartPos = origin;
        Vec3 velocity = initialVelocity;
        for (int tick = 0; tick < maxTicks; tick++) {
            Vec3 endPos = currentStartPos.add(velocity);

            ClipContext clipContext = new ClipContext(currentStartPos, endPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, livingShooter);
            BlockHitResult blockHitResult = RayTraceUtils.BlockTrace.rayTraceBlocksWithFilter(
                    level,
                    currentStartPos,
                    endPos,
                    (blockState, blockPos) -> clipContext.getBlockShape(blockState, level, blockPos),
                    (fluidState, blockPos) -> clipContext.getFluidShape(fluidState, level, blockPos),
                    ProjectilePhysicsManager.PROJECTILE_TARGET_BLOCK_FILTER
            );
            boolean hitBlock = blockHitResult.getType() != HitResult.Type.MISS;
            Vec3 traceEndPos = hitBlock ? blockHitResult.getLocation() : endPos;

            @Nullable EntityHit entityHit = findNearestEntityHit(livingShooter, level, currentStartPos, traceEndPos);
            if (entityHit != null) {
                return toResult(entityHit.entity(), entityHit.hitPos(), origin, maxDistance);
            }
            if (hitBlock) {
                return toResult(null, blockHitResult.getLocation(), origin, maxDistance);
            }
            if (endPos.distanceTo(origin) > maxDistance) {
                return null;
            }

            currentStartPos = endPos;
            velocity = velocity.scale(1.0F - friction).add(0.0D, -gravity, 0.0D);
        }
        return null;
    }

    private static @Nullable EntityHit findNearestEntityHit(LivingEntity livingShooter, Level level, Vec3 startPos, Vec3 endPos) {
        AABB searchBox = new AABB(startPos, endPos).inflate(1.0D);
        List<Entity> candidates = level.getEntities(livingShooter, searchBox, ProjectilePhysicsManager.PROJECTILE_TARGET_ENTITY_FILTER);

        @Nullable EntityHit nearest = null;
        double nearestDistanceSqr = Double.MAX_VALUE;
        for (Entity entity : candidates) {
            if (entity.isPassengerOfSameVehicle(livingShooter) || entity.equals(livingShooter.getVehicle())) continue;

            Optional<Vec3> clipResult = entity.getBoundingBox().clip(startPos, endPos);
            if (clipResult.isEmpty()) continue;
            double distanceSqr = clipResult.get().distanceToSqr(startPos);
            if (distanceSqr < nearestDistanceSqr) {
                nearestDistanceSqr = distanceSqr;
                nearest = new EntityHit(entity, clipResult.get());
            }
        }
        return nearest;
    }

    private static @Nullable SimulationResult toResult(@Nullable Entity hitEntity, Vec3 hitPos, Vec3 origin, double maxDistance) {
        double distance = origin.distanceTo(hitPos);
        if (distance > maxDistance) return null;

        return new SimulationResult(hitEntity, hitPos, distance);
    }
}
