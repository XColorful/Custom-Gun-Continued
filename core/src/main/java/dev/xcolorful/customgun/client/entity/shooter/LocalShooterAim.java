package dev.xcolorful.customgun.client.entity.shooter;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.entity.LocalShooterProperty;
import dev.xcolorful.customgun.core.api.common.McLogicalSide;
import dev.xcolorful.customgun.core.api.entity.ILivingShooter;
import dev.xcolorful.customgun.core.api.entity.shooter.ILivingShooterGetter;
import dev.xcolorful.customgun.core.api.event.shooter.ShooterSwitchAimEvent;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.entity.shooter.LivingShooterAim;
import dev.xcolorful.customgun.core.network.message.shooter.C2SMessageShooterAim;
import dev.xcolorful.customgun.core.resource.data.data.GunData;
import dev.xcolorful.customgun.core.resource.instance.data.GunIndexInstance;
import dev.xcolorful.customgun.core.util.Mth;
import dev.xcolorful.customgun.core.util.SendUtils;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

public final class LocalShooterAim extends LocalShooterAspect {

    public LocalShooterAim(LocalPlayer localShooter, LocalShooterProperty localShooterProperty) {
        super(localShooter, localShooterProperty);
    }

    public void aim(boolean isAiming) {
        // 1. 手持枪械检查
        ItemStack gunItem = this.localShooter.getMainHandItem();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return;

        if (this.localShooterProperty.clientIsAiming == isAiming) return;

        ShooterSwitchAimEvent event = new ShooterSwitchAimEvent(McLogicalSide.CLIENT,
                ILivingShooterGetter.cgc$fromLivingEntity(this.localShooter), this.localShooter,
                iGun, gunItem,
                isAiming);
        if (CustomGun.getEventPoster().postCustomEvent(event)) {
            return;
        }

        isAiming = event.getIsAiming();
        this.localShooterProperty.clientIsAiming = isAiming;
        SendUtils.sendMessageToServer(new C2SMessageShooterAim(isAiming));
    }

    public float getRenderAimingProgress(float partialTicks) {
        // TODO 非线性映射
        /**
         * ↑可能不需要了，功能可以在{@link dev.xcolorful.customgun.client.renderer.item.gun.GunRendererAddon}调整
         */
        return Mth.lerp(partialTicks, LocalShooterProperty.oldAimingProgress, this.localShooterProperty.clientAimingProgress);
    }

    public boolean isAim() {
        return this.localShooterProperty.clientIsAiming;
    }

    @ApiStatus.Internal private void _resetAiming() {
        this.localShooterProperty.clientIsAiming = false;
        this.localShooterProperty.clientAimingProgress = 0;
        LocalShooterProperty.oldAimingProgress = 0;
    }
    public void tickAimingProgress() {
        // 1. 手持枪械检查
        ItemStack gunItem = this.localShooter.getMainHandItem();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) {
            _resetAiming();
            return;
        }

        long currentTimeMillis = System.currentTimeMillis();
        if ( // 2.2 检查状态
                // 正在收枪时不能瞄准
                currentTimeMillis < this.localShooterProperty.clientDrawFinishTimestamp
        ) {
            _resetAiming();
            return;
        }

        _doAiming(iGun, gunItem, currentTimeMillis);
    }
    private void _doAiming(IGun iGun, ItemStack gunItem, long currentTimeMillis) {
        var gunLocation = iGun.getGunLocation(gunItem);
        @Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(gunLocation);
        if (gunIndexInstance == null) {
            _resetAiming();
            return;
        }

        GunData gunData = gunIndexInstance.getGunData();
        ILivingShooter iLivingShooter = ILivingShooterGetter.cgc$fromLivingEntity(this.localShooter);
        float alphaProgress = LivingShooterAim._getAlphaProgress(iLivingShooter, gunData, this.localShooterProperty.clientIsAiming, currentTimeMillis, this.localShooterProperty.clientAimingTimestamp);

        _aimProgressCalculate(this.localShooterProperty.clientIsAiming, alphaProgress, currentTimeMillis);
    }
    private void _aimProgressCalculate(boolean isAiming,
                                       float alphaProgress, long currentTimeMillis) {
        LocalShooterProperty.oldAimingProgress = this.localShooterProperty.clientAimingProgress;

        float aimProgress = this.localShooterProperty.clientAimingProgress + (isAiming ? alphaProgress : -alphaProgress);
        this.localShooterProperty.clientAimingProgress = Math.clamp(aimProgress, 0, 1f);

        this.localShooterProperty.clientAimingTimestamp = currentTimeMillis;
    }
}
