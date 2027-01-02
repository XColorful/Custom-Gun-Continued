package dev.xcolorful.customgun.core.api.entity;

import dev.xcolorful.customgun.core.api.entity.hitbox.TracedHitbox;
import dev.xcolorful.customgun.core.api.entity.victim.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/*
文档译名: 受弹实体 (XiaoColorful译); 否决译名: 受弹物(没指明Entity), 受击实体(范围超出Bullet), 子弹承受者(太啰嗦), 中弹实体(跟一般会出现的描述混淆)
 */
public interface IBulletVictimEntity extends IBulletVictimEntityHitbox,
        IBulletVictimEntityImpact,
        IBulletVictimKnockback,
        IBulletVictimVision {

    /**
     * 非受弹实体默认没有爆头判定，比如载具
     */
    static boolean isHeadshot(Entity victimEntity, Vec3 hitPos, @NotNull TracedHitbox tracedHitbox) {
        @Nullable IBulletVictimEntity iBulletVictimEntity = IBulletVictimEntityGetter.fromEntity(victimEntity);
        if (iBulletVictimEntity == null) return false;

        return iBulletVictimEntity.cgc$isHeadshot(victimEntity, hitPos, tracedHitbox);
    }
}
