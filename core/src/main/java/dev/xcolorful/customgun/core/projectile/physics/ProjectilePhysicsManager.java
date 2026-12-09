/*
 * Copyright (c) 2024-2026 MCModderAnchor (https://github.com/MCModderAnchor)
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * Source: https://github.com/MCModderAnchor/TACZ
 */

package dev.xcolorful.customgun.core.projectile.physics;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.entity.IGunProjectile;
import dev.xcolorful.customgun.core.api.minecraft.IMcRegistry;
import dev.xcolorful.customgun.core.api.projectile.physics.IProjectilePhysicsManager;
import dev.xcolorful.customgun.core.api.projectile.process.IProjectileProcessRuntime;
import dev.xcolorful.customgun.core.api.resource.data.tag.RaytraceType;
import dev.xcolorful.customgun.core.config.AmmoConfig;
import dev.xcolorful.customgun.core.config.sync.HeadAABBData;
import dev.xcolorful.customgun.core.entity.projectile.GunProjectile;
import dev.xcolorful.customgun.core.util.ClassUtils;
import dev.xcolorful.customgun.core.util.Mth;
import dev.xcolorful.customgun.core.util.RayTraceUtils;
import dev.xcolorful.customgun.core.util.EntityUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

public class ProjectilePhysicsManager implements IProjectilePhysicsManager {
    public static final ProjectilePhysicsManager INSTANCE = new ProjectilePhysicsManager();

    /**
     * 构造子弹散布方向时使用的前向基准分量
     * <p>
     * 该值用于平衡散布偏移与前向方向的比例，不代表实际飞行距离
     * 在方向向量归一化后，仅影响散布角度大小
     */
    @ApiStatus.Internal
    public static final double SPREAD_FORWARD_DISTANCE = 8.0D;

    /**
     * 原版散布参数转换为方向偏移时使用的倍率。
     */
    @ApiStatus.Internal
    public static final float VANILLA_SPREAD_SCALE = 0.0172275F;

    /**
     * 缓存字段，避免每次都重新拿
     * 其他模组不应该在模组主类初始化时调用
     */
    public static final IMcRegistry mcRegistry = CustomGun.getMcRegistry();

    /**
     * 仅限于 {@link ProjectilePhysicsManager} 内部逻辑
     * 一般过滤则改用 {@link AmmoConfig#passThroughBlocksCache}
     */
    @ApiStatus.Internal
    public static Predicate<BlockState> PROJECTILE_TARGET_BLOCK_FILTER = blockState -> {
        if (blockState == null) {
            return false;
        }
        // 检查是否属于配置文件中的穿透方块
        var blockRl = mcRegistry.getBlockRl(blockState.getBlock());
        if (blockRl != null && AmmoConfig.passThroughBlocksCache.contains(blockRl.toString())) {
            return true; // 返回 true 代表需要忽略该方块（即穿透）
        }
        // 检查是否包含忽略标签
        return blockState.is(RaytraceType.BLOCK.getProjectilePassthrough());
    };

    /**
     * 仅限于 {@link ProjectilePhysicsManager} 内部逻辑
     * 一般过滤则改用 {@link RaytraceType#getProjectilePassthrough}
     */
    @ApiStatus.Internal
    public static Predicate<Entity> PROJECTILE_TARGET_ENTITY_FILTER = entity ->
            entity != null
                    && entity.isAlive()
                    && entity.isPickable()
                    && !entity.isSpectator()
                    && !EntityUtils.is(entity, RaytraceType.ENTITY.getProjectilePassthrough());

    protected ProjectilePhysicsManager() {
    }
    public static final String _MANAGER_NAME = String.format("%s:%s", CustomGun.MOD_ID, ProjectilePhysicsManager.class.getSimpleName());
    @Override public String getManagerName() {
        return _MANAGER_NAME;
    }

    // --------IProjectilePhysicsRuntime--------

    @Override
    public void physicTick(IProjectileProcessRuntime.TickContext tickContext,
                           IGunProjectile iGunProjectile, Entity gunProjectile) {
        tickContext.startPos = gunProjectile.position();
        tickContext.deltaMovement = gunProjectile.getDeltaMovement();
        tickContext.endPos = tickContext.startPos.add(tickContext.deltaMovement);

        if (tickContext.logicalSide.isClient()) return;
        // ----仅逻辑服务端执行----

        // ----Block射线检测----

        ClipContext context = new ClipContext(tickContext.startPos, tickContext.endPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, gunProjectile);
        BlockHitResult blockHitResult = RayTraceUtils.BlockTrace.rayTraceBlocksWithFilter(
                gunProjectile.level(),
                context.getFrom(),
                context.getTo(),
                (blockState, blockPos) -> context.getBlockShape(blockState, gunProjectile.level(), blockPos),
                (fluidState, blockPos) -> context.getFluidShape(fluidState, gunProjectile.level(), blockPos),
                PROJECTILE_TARGET_BLOCK_FILTER
        );
        if (blockHitResult.getType() != HitResult.Type.MISS) {
            tickContext.endPos = blockHitResult.getLocation();
        }
        tickContext.blockHitResult = blockHitResult;

        // ----Entity射线检测----

        tickContext.entityHitResults = RayTraceUtils.EntityTrace.rayTraceEntities(
                gunProjectile,
                gunProjectile instanceof Projectile projectile ? projectile.getOwner() : null,
                tickContext.startPos,
                tickContext.endPos,
                1.0,
                PROJECTILE_TARGET_ENTITY_FILTER,
                (entity, hitPos) -> {
                    boolean headshot = this.checkHeadshot(entity, hitPos);
                    return this.createWithFilter(entity, hitPos, headshot, gunProjectile);
                }
        );
        // 按距离排序，使 for (int i = 0) 就从近到远
        // 放在Impact里处理的话职责越界
        this.sortHitResults(tickContext.entityHitResults, tickContext.startPos);
    }

    @Override
    public void physicMove(IProjectileProcessRuntime.TickContext tickContext,
                           IGunProjectile iGunProjectile, Entity gunProjectile) {
        Vec3 thisTickMovement = tickContext.deltaMovement;

        // ----暂时照搬原版----
        Entity _this = gunProjectile;
        double x = thisTickMovement.x;
        double y = thisTickMovement.y;
        double z = thisTickMovement.z;
        double distance = thisTickMovement.horizontalDistance();
        gunProjectile.setYRot((float) Math.toDegrees(Mth.atan2(x, z)));
        _this.setXRot((float) Math.toDegrees(Mth.atan2(y, distance)));
        // 初始朝向设置
        if (_this.xRotO == 0.0F && _this.yRotO == 0.0F) {
            _this.yRotO = _this.getYRot();
            _this.xRotO = _this.getXRot();
        }
        // 运动时的旋转（不包含自转）
        _this.setXRot(GunProjectile.lerpRotation(_this.xRotO, _this.getXRot()));
        _this.setYRot(GunProjectile.lerpRotation(_this.yRotO, _this.getYRot()));
        // 位置更新
        double nextPosX = _this.getX() + x;
        double nextPosY = _this.getY() + y;
        double nextPosZ = _this.getZ() + z;
        _this.setPos(nextPosX, nextPosY, nextPosZ);
        // 基础环境阻力与重力
        float friction = iGunProjectile.getFriction(_this);
        float gravity = iGunProjectile.getGravity(_this);
        // 入水后的调整
        if (_this.isInWater()) {
            var _this_level = _this.level();
            for (int i = 0; i < 4; i++) {
                _this_level.addParticle(ParticleTypes.BUBBLE, nextPosX - x * 0.25F, nextPosY - y * 0.25F, nextPosZ - z * 0.25F, x, y, z);
            }
            // 在水中的阻力与重力更新
            friction = 0.4F;
            gravity *= 0.6F;
        }
        // 重力与阻力更新速度状态
        _this.setDeltaMovement(thisTickMovement
                .scale(1.0F - friction)
                .add(0.0D, -gravity, 0.0D));
        // ----照搬原版结束----

        tickContext.group.projectileEffectManager().moveEffect(tickContext, iGunProjectile, gunProjectile);
    }

    // --------归零计算--------
    // 目前放在ProjectilePhysicsManager，作为CGC默认指定实现

    /**
     * 归零解算
     * <ul>
     *     <li>在保持实际发射方向（{@code xRot}/{@code yRot}，即服务端读取到的射手朝向）不变的前提下，求出准心应当指向的方向</li>
     *     <li>子弹沿实际方向发射后，轨迹上距发射点恰好为 {@code zeroingDistance} 的点，应当落在准心射线上</li>
     * </ul>
     * 弹道与 {@link #physicMove} 一致：
     * <ul>
     *     <li>每 tick 先按当前速度位移</li>
     *     <li>再按 {@code v = v * (1 - friction) + (0, -gravity, 0)} 更新速度</li>
     *     <li>因此第 n tick 结束时相对发射点的位移有解析式：</li>
     *     <pre>
     *         p(n) = v0 * A(n) + (0, -gravity * B(n), 0)
     *         A(n) = Σ(k=0..n-1) a^k,  B(n) = Σ(k=0..n-1) A(k),  a = 1 - friction
     *     </pre>
     *     <li>先用 {@code A(n)} 估算跨越归零距离的 tick 数</li>
     *     <li>再用解析式修正到「上一 tick 未超过、该 tick 超过」的区间</li>
     *     <li>最后对该 tick 的直线轨迹解一元二次方程，得到准确落点，不取 tick 头 / 尾近似</li>
     *     <li>不包含散布、世界碰撞</li>
     * </ul>
     * @param xRot 实际发射俯仰角（度，正为向下）
     * @param yRot 实际发射偏航角（度）
     * @param pow 子弹初速度（每 tick 位移，即 bulletSpeed / 20）
     * @param shooterVelocity 射手速度（射击时叠加到子弹上的惯性）
     * @param shooterOnGround 射手是否在地面（在地面时只继承水平速度）
     * @param gravity 每 tick 重力加速度
     * @param friction 每 tick 速度衰减比例
     * @param zeroingDistance 归零距离（距发射点的直线距离）
     * @param maxTicks 最大推进 tick 数，一般取子弹生命周期
     * @return 准心方向单位向量，以发射点为原点；参数非法或子弹在 {@code maxTicks} 内到不了该距离时返回 {@code null}
     */
    @ApiStatus.Internal
    public static @Nullable Vec3 zeroingCalculation(float xRot, float yRot,
                                                    float pow,
                                                    Vec3 shooterVelocity, boolean shooterOnGround,
                                                    float gravity, float friction,
                                                    double zeroingDistance, int maxTicks) {
        if (!(zeroingDistance > 0.0D) || !(pow > 0.0F)) return null;
        if (maxTicks <= 0) return null;
        if (!(friction >= 0.0F) || !(friction < 1.0F)) return null;
        if (!Float.isFinite(gravity)) return null;

        // 与 shootFromRotation 相同的初速度构造（散布取 0）
        Vec3 initialVelocity = new Vec3(0.0D, 0.0D, SPREAD_FORWARD_DISTANCE)
                .xRot(-(xRot * Mth.DEG_TO_RAD))
                .yRot(-(yRot * Mth.DEG_TO_RAD))
                .normalize()
                .scale(pow)
                .add(shooterVelocity.x, shooterOnGround ? 0.0D : shooterVelocity.y, shooterVelocity.z);

        double initialSpeed = initialVelocity.length();
        if (!(initialSpeed > 1.0E-6D)) return null;

        // 与 physicMove 的 (1.0F - friction) 保持一致
        final double decay = (double) (1.0F - friction);

        int crossingTick;
        {
            // 忽略下坠估算会超过归零距离的 tick 数
            int estimate;
            double reach = zeroingDistance * friction;
            if (friction <= 1.0E-9F) {
                estimate = (int) Math.ceil(zeroingDistance / initialSpeed);
            } else if (reach < initialSpeed) {
                estimate = (int) Math.ceil(Math.log(1.0D - reach / initialSpeed) / Math.log(decay));
            } else {
                // 速度衰减后的位移上限小于归零距离，只能靠下坠达到，交给回退扫描
                estimate = maxTicks;
            }
            estimate = Math.clamp(estimate, 1, maxTicks);

            crossingTick = estimate;
            if (trajectoryDistance(initialVelocity, gravity, friction, crossingTick) >= zeroingDistance) {
                // 估算偏大（下坠会增大距离），向前找到第一个超过归零距离的 tick
                while (crossingTick > 1
                        && trajectoryDistance(initialVelocity, gravity, friction, crossingTick - 1) >= zeroingDistance) {
                    crossingTick--;
                }
            } else {
                // 估算偏小（向上射击时下坠会减小距离），向后推进
                while (crossingTick < maxTicks
                        && trajectoryDistance(initialVelocity, gravity, friction, crossingTick) < zeroingDistance) {
                    crossingTick++;
                }
                if (trajectoryDistance(initialVelocity, gravity, friction, crossingTick) < zeroingDistance) {
                    return null; // 子弹在生命周期内到不了归零距离
                }
            }
        }

        // 跨越 tick 的起点与该 tick 使用的速度
        int previousTick = crossingTick - 1;
        double decayPow = Math.pow(decay, previousTick);
        double distanceSum = friction <= 1.0E-9F
                ? previousTick
                : (1.0D - decayPow) / friction; // A(previousTick)
        double weightedSum = friction <= 1.0E-9F
                ? (double) previousTick * (previousTick - 1) / 2.0D
                : (previousTick - distanceSum) / friction; // B(previousTick)
        Vec3 segmentStart = new Vec3(
                initialVelocity.x * distanceSum,
                initialVelocity.y * distanceSum - gravity * weightedSum,
                initialVelocity.z * distanceSum);
        Vec3 segmentVelocity = new Vec3(
                initialVelocity.x * decayPow,
                initialVelocity.y * decayPow - gravity * distanceSum,
                initialVelocity.z * decayPow);

        // 在 segmentStart + s * segmentVelocity（s ∈ [0, 1]）上解 |位移| = zeroingDistance
        double segmentLengthSqr = segmentVelocity.lengthSqr();
        if (!(segmentLengthSqr > 1.0E-12D)) return null;
        double startDotVelocity = segmentStart.dot(segmentVelocity);
        double discriminant = startDotVelocity * startDotVelocity
                - segmentLengthSqr * (segmentStart.lengthSqr() - zeroingDistance * zeroingDistance);
        double progress = (-startDotVelocity + Math.sqrt(Math.max(discriminant, 0.0D))) / segmentLengthSqr;
        progress = Math.clamp(progress, 0.0D, 1.0D);

        Vec3 aimVector = segmentStart.add(segmentVelocity.scale(progress));
        if (!(aimVector.lengthSqr() > 1.0E-12D)) return null;
        return aimVector.normalize();
    }
    /**
     * 第 {@code ticks} tick 结束时子弹相对发射点的距离，与 {@link #zeroingCalculation} 使用同一解析式
     */
    @ApiStatus.Internal
    public static double trajectoryDistance(Vec3 initialVelocity, double gravity, double friction, int ticks) {
        if (ticks <= 0) return 0.0D;
        double decay = (double) (1.0F - friction);
        double decayPow = Math.pow(decay, ticks);
        double distanceSum = friction <= 1.0E-9F
                ? ticks
                : (1.0D - decayPow) / friction; // A(ticks)
        double weightedSum = friction <= 1.0E-9F
                ? (double) ticks * (ticks - 1) / 2.0D
                : (ticks - distanceSum) / friction; // B(ticks)
        double x = initialVelocity.x * distanceSum;
        double y = initialVelocity.y * distanceSum - gravity * weightedSum;
        double z = initialVelocity.z * distanceSum;
        return Math.sqrt(x * x + y * y + z * z);
    }

    // --------IProjectilePhysicsExtension--------

    @Override
    public void shootFromRotation(Entity livingShooter, @NotNull Projectile projectile, float xRot, float yRot, float yOffset, float pow, Vec2 spreadOffset) {
        // 根据散布和射击角度计算子弹方向
        Vec3 projectileDirection = new Vec3(spreadOffset.x, spreadOffset.y, SPREAD_FORWARD_DISTANCE)
                /*
                Minecraft 的 Vec3.xRot / Vec3.yRot 与视角向量旋转方向相反，需对 pitch/yaw 取反
                使方向对齐原版 Projectile.shootFromRotation 的 (-sin yaw cos pitch, -sin pitch, cos yaw cos pitch) 约定
                 */
                .xRot(-(xRot + yOffset) * Mth.DEG_TO_RAD)
                .yRot(-yRot * Mth.DEG_TO_RAD);
        // 将方向向量转换为指定速度的子弹速度
        Vec3 projectileVelocity = projectileDirection.normalize().scale(pow);

        // 根据速度方向同步子弹实体朝向
        double horizontalDistance = projectileVelocity.horizontalDistance();
        projectile.setYRot((float) (Mth.atan2(projectileVelocity.x, projectileVelocity.z) * (double) (180f / (float) Math.PI)));
        projectile.setXRot((float) (Mth.atan2(projectileVelocity.y, horizontalDistance) * (double) (180f / (float) Math.PI)));

        // 初始化上一帧旋转，避免首帧插值异常
        projectile.yRotO = projectile.getYRot();
        projectile.xRotO = projectile.getXRot();

        // 叠加射击者自身速度，继承移动惯性
        Vec3 shooterVelocity = livingShooter.getDeltaMovement();
        projectile.setDeltaMovement(
                projectileVelocity.add(
                        shooterVelocity.x,
                        livingShooter.onGround() ? 0 : shooterVelocity.y,
                        shooterVelocity.z
                )
        );
    }

    // --------便利方法--------
    // 如果要引入其他filter/checker，直接调用自己写的就行

    /**
     * 包含自主合法性过滤的实例化工厂方法
     * @param targetEntity   射线碰撞到的目标实体
     * @param hitPos         精确碰撞坐标点
     * @param headshot       是否判定为爆头
     * @param contextEntity  引发当前检测的射线基准实体（用于判定所有者与骑乘状态）
     * @return 如果目标实体合法则返回实例，若属于自身/载具/乘客则返回 null
     */
    public @Nullable EntityHitResult createWithFilter(
            Entity targetEntity,
            Vec3 hitPos,
            boolean headshot,
            Entity contextEntity
    ) {
        Entity owner = null;
        if (contextEntity instanceof Projectile projectile) {
            owner = projectile.getOwner();
        }

        // 禁止对自己造成伤害
        if (targetEntity.equals(owner)) return null;

        // 射击无视自己的载具和该载具上的其他乘客
        if (owner != null
                && (targetEntity.isPassengerOfSameVehicle(owner) || targetEntity.equals(owner.getVehicle()))
        ) return null;

        return new EntityHitResult(targetEntity, hitPos, headshot);
    }

    /**
     * 判定目标实体在指定碰撞点下是否达成爆头
     * @param targetEntity 目标实体
     * @param hitPos 碰撞点绝对坐标
     * @return 是否爆头
     */
    public boolean checkHeadshot(Entity targetEntity, Vec3 hitPos) {
        Vec3 hitBoxPos = hitPos.subtract(targetEntity.position());
        var entityRl = mcRegistry.getEntityTypeRl(targetEntity.getType());

        if (entityRl != null) {
            AABB aabb = HeadAABBData.getHeadAABB(entityRl);
            if (aabb != null) {
                return aabb.contains(hitBoxPos);
            }
        }

        // 没有配置的默认给一个眼部高度范围判定
        float eyeHeight = targetEntity.getEyeHeight();
        return (eyeHeight - 0.25) < hitBoxPos.y && hitBoxPos.y < (eyeHeight + 0.25);
    }

    /**
     * 对检测出的命中实体按照离射击起点的距离进行升序排序
     */
    public void sortHitResults(List<EntityHitResult> hitResults, Vec3 startPos) {
        if (hitResults.isEmpty()) return;

        hitResults.sort(Comparator.comparingDouble(result -> result.hitPos().distanceToSqr(startPos)));
    }

    // --------Deprecated--------

    @Deprecated public static Predicate<Entity> PROJECTILE_TARGET = PROJECTILE_TARGET_ENTITY_FILTER;
}
