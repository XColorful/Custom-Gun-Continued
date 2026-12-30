package dev.xcolorful.customgun.client.input.shooter;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.entity.shooter.ILocalShooterGetter;
import dev.xcolorful.customgun.client.api.event.IInputKeyEvent;
import dev.xcolorful.customgun.client.api.event.IMouseButtonEvent;
import dev.xcolorful.customgun.client.api.event.IPrepareClientTickEvent;
import dev.xcolorful.customgun.client.api.input.*;
import dev.xcolorful.customgun.client.api.minecraft.input.CustomInputKey;
import dev.xcolorful.customgun.client.config.KeyConfig;
import dev.xcolorful.customgun.client.init.registry.ClientInputCategory;
import dev.xcolorful.customgun.client.input.InputKey;
import dev.xcolorful.customgun.client.util.ClientInputUtils;
import dev.xcolorful.customgun.core.api.event.*;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.gun.BoltType;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.resource.data.data.GunData;
import dev.xcolorful.customgun.core.resource.instance.data.GunIndexInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class BoltKey extends InputKey implements IEventHandler {

    private static final class BoltKeyHolder {
        private static final BoltKey INSTANCE = new BoltKey();
    }

    public static BoltKey get() {
        return BoltKeyHolder.INSTANCE;
    }

    private BoltKey() {
        super(CustomInputKey.BOLT);
    }
    @Override protected IKeyMapping createKeyMapping(IKeyMapping.Creator creator) {
        return creator.create(this.key.getCategoryLang().getString(),
                IKeyConflictContext.Type.IN_GAME,
                IKeyModifier.Type.NONE,
                ClientInputUtils.KeyType.keyboard(),
                ClientInputUtils.KeyCode._UNBOUND(),
                ClientInputCategory.SHOOTER);
    }

    public static final String _MANAGER_NAME = String.format("%s:%s", CustomGun.MOD_ID, BoltKey.class.getSimpleName());
    @Override public String getManagerName() {
        return _MANAGER_NAME;
    }

    @Override
    public boolean registerEventHandler() {
        ICustomEventRegister customEventRegister = CustomGun.getEventRegister();
        customEventRegister.register(this, EventType.PREPARE_CLIENT_TICK_EVENT, EventPriority.NORMAL, false);
        return true;
    }
    @Override
    public boolean unregisterEventHandler() {
        ICustomEventRegister customEventRegister = CustomGun.getEventRegister();
        customEventRegister.unregister(this, EventType.PREPARE_CLIENT_TICK_EVENT, EventPriority.NORMAL, false);
        return true;
    }

    @Override public String getEventHandlerName() {
        return this.getClass().getName();
    }
    @Override
    public void handleEvent(EventType eventType, IEvent event) {
        if (eventType == EventType.PREPARE_CLIENT_TICK_EVENT) {
            onPrepareClientTick((IPrepareClientTickEvent) event);
        } else {
            onReceiveWrongEvent(eventType);
        }
    }

    // --------IInputHandler--------

    @Override
    public void onKeyInput(IInputKeyManager inputKeyManager, IInputKeyEvent event) {
        this.onBoltKeyInput(event.getAction());
    }
    @Override
    public void onMouseInput(IInputKeyManager inputKeyManager, IMouseButtonEvent event) {
        this.onBoltKeyInput(event.getAction());
    }
    private void onBoltKeyInput(int action) {
        if (InputAction.of(action) != InputAction.PRESS) return;

        if (!ClientInputUtils.isGameplayFocused()) return; // 不在焦点

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) return; // 旁观模式

        this.hasPressedBolt = true;
    }

    /**
     * 本tick是否出现过按压
     */
    private boolean hasPressedBolt = false;

    private void onPrepareClientTick(IPrepareClientTickEvent event) {
        this.tickBolt(event);
        this.hasPressedBolt = false;
    }
    private void tickBolt(IPrepareClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        if (this.hasPressedBolt || this.canAutoBolt(player)) {
            ILocalShooterGetter.fromLocalPlayer(player).cgc$bolt();
        }
    }
    /**
     * 判定优先级
     * <ol>
     *     <li>{@link BoltType#autoBoltBarrelAmmo()} 始终放行</li>
     *     <li>{@link BoltType#useBarrelAmmo()}+{@link KeyConfig#HOLD_SHOOT_PREVENT_BOLT} 按住射击键拦截拉栓</li>
     *     <li>{@link KeyConfig#AUTO_BOLT} 配置兜底</li>
     * </ol>
     */
    public boolean canAutoBolt(LocalPlayer player) {
        // 只检查类型，不检查枪管子弹
        ItemStack gunItem = player.getMainHandItem();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return false;

        var gunLocation = iGun.getGunLocation(gunItem);
        @Nullable GunIndexInstance gunIndexInstance = ResourceApi.getGunIndexInstance(gunLocation);
        if (gunIndexInstance == null) return false;

        GunData gunData = gunIndexInstance.getGunData();
        BoltType boltType = gunData.getBoltType();
        if (boltType.autoBoltBarrelAmmo()) return true;

        if (boltType.useBarrelAmmo()) {
            if (KeyConfig.HOLD_SHOOT_PREVENT_BOLT.get()) {
                IKeyMapping keyMapping = ShootKey.get().getKeyMapping();
                if (keyMapping.get().isDown()) return false;
            }
        }

        return KeyConfig.AUTO_BOLT.get();
    }
}
