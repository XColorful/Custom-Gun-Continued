package dev.xcolorful.customgun.core.mixin.entity;

import dev.xcolorful.customgun.core.api.entity.hitbox.TracedHitbox;
import dev.xcolorful.customgun.core.api.entity.shooter.ILivingShooterConfig;
import dev.xcolorful.customgun.core.api.entity.victim.IBulletVictimEntityHitbox;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Player.class)
public class PlayerMixin implements ILivingShooterConfig, IBulletVictimEntityHitbox {

    // --------ILivingShooterConfig--------

    @Override
    public boolean cgc$enableDefaultLivingShooterTick() {
        return true;
    }

    // --------IBulletVictimEntityHitbox--------

    /**
     * <li>碰撞箱 0.6 x 1.8</li>
     * <li>眼睛高 1.62</li>
     * <li>眼睛距离头顶 0.18</li>
     * <li>头高定为 0.45 = 0.27 + 0.18</li>
     */
    private static final @NotNull AABB cgc$STAND_HEAD = new AABB(-0.301, -0.271, -0.301, 0.301, 0.181, 0.301);
    /**
     * <li>碰撞箱 0.6 x 1.5</li>
     * <li>眼睛高 1.27</li>
     * <li>眼睛距离头顶 0.23</li>
     * <li>头高定为 0.45 = 0.23 + 0.22</li>
     */
    private static final @NotNull AABB cgc$SNEAK_HEAD = new AABB(-0.301, -0.221, -0.301, 0.301, 0.231, 0.301);
    /**
     * 游泳 / 鞘翅飞行 / 三叉戟旋转攻击共用
     * <li>碰撞箱 0.6 x 0.6</li>
     * <li>眼睛高 0.4</li>
     * <li>眼睛距离头顶 0.2</li>
     * <li>头高定为 0.45 = 0.2 + 0.25</li>
     */
    private static final @NotNull AABB cgc$PRONE_HEAD = new AABB(-0.301, -0.251, -0.301, 0.301, 0.201, 0.301);
    /**
     * 睡觉
     * <li>碰撞箱 0.2 x 0.2，位于床 HEAD 方块中心</li>
     * <li>眼睛高 0.2，恰在碰撞箱顶面</li>
     * <li>眼睛距离头顶 0</li>
     * <li>躺姿实际头部为 8px 头立方 × 0.9375 渲染缩放 ≈ 0.469 的立方体，中心在眼睛下方 0.2</li>
     * <li>渲染往脚方向平移 1.52，头相对实体位置沿床 FACING（脚→头）约 0.12，所以按床朝向偏移 0.12</li>
     */
    private static final @NotNull AABB cgc$SLEEPING = new AABB(-0.235, -0.435, -0.235, 0.235, 0.035, 0.235);
    /**
     * 没头脑
     * <li>碰撞箱 0.2 x 0.2</li>
     * <li>眼睛高 1.62</li>
     * <li>眼睛距离头顶 -1.42</li>
     * <li>头高定为 0</li>
     */
    private static final @NotNull AABB cgc$DYING_HEAD = new AABB(0, 0, 0, 0, 0, 0);

    /**
     * 当前状态（渲染用）
     */
    @Override
    public @Nullable AABB cgc$getHeadAABB(Entity victimEntity) {
        if (!(victimEntity instanceof Player player)) return IBulletVictimEntityHitbox.super.cgc$getHeadAABB(victimEntity);

        return cgc$getHeadAABB(player, player.getPose(), player.getYRot());
    }

    /**
     * 延迟补偿判定使用 {@link TracedHitbox} 中记录的延迟时刻眼位、姿势与朝向
     */
    @Override
    public boolean cgc$isHeadshot(Entity victimEntity, Vec3 hitPos, @NotNull TracedHitbox tracedHitbox) {
        if (!(victimEntity instanceof Player player)) return IBulletVictimEntityHitbox.super.cgc$isHeadshot(victimEntity, hitPos, tracedHitbox);

        AABB headAABB = cgc$getHeadAABB(player, tracedHitbox.pose(), tracedHitbox.yRot());
        Vec3 hitBoxPos = hitPos.subtract(tracedHitbox.eyePos());
        return headAABB.contains(hitBoxPos);
    }

    /**
     * <ul>
     *     <li>不考虑实体缩放模组</li>
     *     <li>趴下时，在平面上往实体朝向偏移 {@code 0.3}，即碰撞箱中心取值范围为圆</li>
     * </ul>
     * @return 站立时 {@link #cgc$STAND_HEAD}；蹲 {@link #cgc$SNEAK_HEAD}；趴姿 {@link #cgc$PRONE_HEAD}+朝向偏移；睡觉 {@link #cgc$SLEEPING}+床朝向偏移
     */
    private static @NotNull AABB cgc$getHeadAABB(Player player, Pose pose, float yRot) {
        return switch (pose) {
            case STANDING -> cgc$STAND_HEAD;
            case CROUCHING -> cgc$SNEAK_HEAD;
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> {
                Vec3 direction = Vec3.directionFromRotation(0.0F, yRot);
                Vec3 offset = direction.scale(0.3);
                yield cgc$PRONE_HEAD.move(offset);
            }
            case SLEEPING -> {
                Direction bedDirection = player.getBedOrientation();
                if (bedDirection == null || bedDirection.getAxis().isVertical()) yield cgc$SLEEPING;
                yield cgc$SLEEPING.move(bedDirection.getStepX() * 0.12, 0.0, bedDirection.getStepZ() * 0.12);
            }
            /*
            [26.3, ) 坐垫
            玩家是骑乘，姿势仍是 STANDING（Entity#startRiding 设为 STANDING）
            位置随骑乘挂点下沉 0.6 - 0.25 = 0.35，头顶在坐垫上方约 1.45（模型约 1.53），相对眼睛与站立一致
            即使被模组强制成 SITTING，原版尺寸和眼高也回退站姿
             */
            case SITTING -> cgc$STAND_HEAD;
            case DYING -> cgc$DYING_HEAD;
            default -> cgc$STAND_HEAD;
        };
    }
}
