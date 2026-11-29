package dev.xcolorful.customgun.core.item.gun;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.entity.IGunProjectile;
import dev.xcolorful.customgun.core.api.entity.ILivingShooter;
import dev.xcolorful.customgun.core.api.entity.ReloadState;
import dev.xcolorful.customgun.core.api.entity.ShooterProperty;
import dev.xcolorful.customgun.core.api.gun.attack.IGunAttackRuntime;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.gun.GunDataAccessor;
import dev.xcolorful.customgun.core.api.item.gun.MeleeType;
import dev.xcolorful.customgun.core.api.item.gun.modifier.GunModifierType;
import dev.xcolorful.customgun.core.api.minecraft.capability.IInventoryCapability;
import dev.xcolorful.customgun.core.api.minecraft.item.ItemType;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.api.script.context.GunScriptApi;
import dev.xcolorful.customgun.core.gui.tooltip.gun.GunTooltip;
import dev.xcolorful.customgun.core.init.registry.ModItems;
import dev.xcolorful.customgun.core.resource.data.index.GunIndex;
import dev.xcolorful.customgun.core.resource.instance.data.GunIndexInstance;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Supplier;

public class GunItem extends Item implements IGun, GunDataAccessor {

    protected GunItem(Properties properties) {
        super(properties);
    }
    public GunItem() {
        this(ModItems.CUSTOM_ITEM_PROPERTY.apply(ItemType.GUN.getRegistryLocation()));
    }

    // --------
    // 可用于Forge IClientItemExtensions#getArmPose
    /**
     * 第三人称主手持枪手臂使用原版弩蓄满姿态
     * <ul>
     *     原版
     *     <li>{@code AvatarRenderer} 会在 {@code setupAnim} 前读取该值，把手臂写成弩蓄满<</li>
     *     <li>一般来说用原版方式更容易被兼容/接管</li>
     * </ul>
     * <ul>
     *     Entity Model Features
     *     <li>FA 玩家包通过比对 {@code right_arm} 的 rx/ry 识别弩蓄满（{@code varb.rcrossbow_hold}）</li>
     *     <li>这个原版姿态可以被它自动接管，不需要额外资源包</li>
     * </ul>
     * <ul>
     *     副手
     *     <li>副手枪械由 {@code HumanoidOffhandRender} 按固定姿态挂在背后渲染，不跟随手臂</li>
     *     <li>用弩蓄满只会让空着的副手摆出持弩姿势，所以返回 {@link HumanoidModel.ArmPose#EMPTY}</li>
     * </ul>
     */
    public static HumanoidModel.ArmPose getArmPose(ItemStack gunItem,
                                                   LivingEntity livingEntity, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? HumanoidModel.ArmPose.CROSSBOW_HOLD
                : HumanoidModel.ArmPose.EMPTY;
    }

    // --------Item--------

    /**
     * 阻止玩家手臂挥动
     * @deprecated 不需要，并且也不是原版方法
     */
    @Deprecated
    public boolean onEntitySwing(ItemStack gunItem, LivingEntity livingShooter, InteractionHand hand) {
        return false;
    }

    /**
     * {@code Item.getDescriptionId(ItemStack)} 在 1.21.4 被移除
     */
    @Override
    public @NotNull Component getName(@NotNull ItemStack gunItem) {
        var gunLocation = this.getGunLocation(gunItem);
        @Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(gunLocation);
        if (gunIndexInstance == null) return super.getName(gunItem);

        GunIndex gunIndex = gunIndexInstance.getPojo();
        return Component.translatable(gunIndex.getNameLang());
    }

    /**
     * 获取供客户端使用的 Tooltip 信息
     */
    @Override
    public @NotNull Optional<TooltipComponent> getTooltipImage(@NotNull ItemStack gunItem) {
        return Optional.ofNullable(GunTooltip.fromItem(gunItem));
    }

    // --------IGunRuntime--------

    // ----IGunActionRuntime----
    @Override public boolean startBolt(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunActionManager()
                .startBolt(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter);
    }
    @Override public boolean tickBolt(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunActionManager()
                .tickBolt(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter);
    }
    @Override public boolean canReload(@NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunActionManager()
                .canReload(iGun, gunItem, iLivingShooter, livingShooter);
    }
    @Override public boolean startReload(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunActionManager()
                .startReload(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter);
    }
    @Override public ReloadState tickReload(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunActionManager()
                .tickReload(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter);
    }
    @Override public void interruptReload(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter) {
        CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunActionManager()
                .interruptReload(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter);
    }
    @Override public boolean switchFireMode(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunActionManager()
                .switchFireMode(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter);
    }
    // ----IGunAttackRuntime----
    @Override public @NotNull IGunAttackRuntime.ShooterFireResult shooterFire(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter, Supplier<Float> pitch, Supplier<Float> yaw, float clientChargeProgress) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunAttackManager()
                .shooterFire(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter, pitch, yaw, clientChargeProgress);
    }
    @Override public @NotNull IGunAttackRuntime.GunFireResult gunFire(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter, Supplier<Float> pitch, Supplier<Float> yaw) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunAttackManager()
                .gunFire(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter, pitch, yaw);
    }
    @Override public void doBulletSpread(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter, @NotNull IGunProjectile iGunProjectile, @NotNull Projectile projectile, int bulletId, float xRot, float yRot, float pow, float uncertainty) {
        CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunAttackManager()
                .doBulletSpread(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter, iGunProjectile, projectile, bulletId, xRot, yRot, pow, uncertainty);
    }
    @Override public @Nullable MeleePreparation prepareMelee(@NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunAttackManager()
                .prepareMelee(iGun, gunItem, iLivingShooter, livingShooter);
    }
    @Override public void melee(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter, MeleeType meleeType) {
        CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunAttackManager()
                .melee(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter, meleeType);
    }
    // ----IGunInventoryRuntime----
    @Override public void retrieveAmmoFromGun(@NotNull IGun iGun, @NotNull ItemStack gunItem, @Nullable ILivingShooter iLivingShooter, @Nullable LivingEntity livingShooter) {
        CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunInventoryManager()
                .retrieveAmmoFromGun(iGun, gunItem, iLivingShooter, livingShooter);
    }
    @Override public int findAndExtractInventoryAmmo(@NotNull IInventoryCapability inventoryCapability, @NotNull IGun iGun, @NotNull ItemStack gunItem, int requiredAmmoCount) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunInventoryManager()
                .findAndExtractInventoryAmmo(inventoryCapability, iGun, gunItem, requiredAmmoCount);
    }
    @Override public int findAndExtractDummyAmmo(@NotNull IGun iGun, @NotNull ItemStack gunItem, int requiredAmmoCount) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunInventoryManager()
                .findAndExtractDummyAmmo(iGun, gunItem, requiredAmmoCount);
    }
    // ----IGunScriptRuntime----
    @Override public @NotNull <V> V evalByScript(ItemStack gunItem, GunScriptApi scriptApi, GunModifierType modifierType, @NotNull V value) {
        return CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunScriptManager()
                .evalByScript(gunItem, scriptApi, modifierType, value);
    }
    // ----IGunStateRuntime----
    @Override public void tickHeatCooldown(ShooterProperty shooterProperty, @NotNull IGun iGun, @NotNull ItemStack gunItem, ILivingShooter iLivingShooter, LivingEntity livingShooter) {
        CustomGun.getGunManager().getManagerGroup(this.getManagerGroupTag(gunItem))
                .gunStateManager()
                .tickHeatCooldown(shooterProperty, iGun, gunItem, iLivingShooter, livingShooter);
    }
}
