package dev.xcolorful.customgun.client.entity.shooter;

import dev.xcolorful.customgun.client.api.entity.ILocalShooter;
import dev.xcolorful.customgun.client.api.entity.LocalShooterProperty;
import dev.xcolorful.customgun.client.api.entity.shooter.ILocalShooterGetter;
import dev.xcolorful.customgun.core.api.entity.ILivingShooter;
import dev.xcolorful.customgun.core.api.entity.ReloadState;
import dev.xcolorful.customgun.core.api.entity.shooter.ILivingShooterGetter;
import dev.xcolorful.customgun.core.config.SyncConfig;
import dev.xcolorful.customgun.core.entity.shooter.LivingShooterSprint;
import net.minecraft.client.player.LocalPlayer;

public final class LocalShooterSprint extends LocalShooterAspect {

    /**
     * 是否强制取消疾跑，目前是纯客户端拦截
     */
    public static boolean forceDisableSprint = false; // TODO 移除static

    public LocalShooterSprint(LocalPlayer localShooter, LocalShooterProperty localShooterProperty) {
        super(localShooter, localShooterProperty);
    }

    public boolean onSprint(boolean isSprint) {
        ILivingShooter iLivingShooter = ILivingShooterGetter.cgc$fromLivingEntity(this.localShooter);
        ILocalShooter iLocalShooter = ILocalShooterGetter.fromLocalPlayer(this.localShooter);
        if ( // 2.2 检查状态
                // 禁止疾跑的状态
                _shouldForceDisableSprint(iLivingShooter, iLocalShooter, isSprint)
        ) return false;

        return isSprint;
    }
    /**
     * 对应{@link LivingShooterSprint#_shouldForceDisableSprint}
     */
    private boolean _shouldForceDisableSprint(ILivingShooter iLivingShooter, ILocalShooter iLocalShooter,
                                              boolean isSprint) {
        if (LivingShooterSprint.isIllegalSprintState(iLivingShooter, this.localShooter)) return true;

        {
            // 瞄准
            if (!SyncConfig.ENABLE_SPRINT_WHILE_AIMING.get() && iLocalShooter.cgc$isAim()) {
                return true;
            }

            // 装弹
            if (!SyncConfig.ENABLE_SPRINT_WHILE_RELOADING.get()) {
                ReloadState.StateType reloadStateType = iLivingShooter.cgc$getSynReloadState().getStateType();
                if (reloadStateType.isReloading() && !reloadStateType.isReloadFinishing()) return true;
            }

            // 趴姿
            if (iLocalShooter.cgc$isProne()) return true;
        }

        if (forceDisableSprint && !SyncConfig.ENABLE_SPRINT_WHILE_SHOOTING.get()) return true;

        return false;
    }
}
