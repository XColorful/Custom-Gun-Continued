package dev.xcolorful.customgun.client.input.shooter;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.entity.ILocalShooter;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ProneKey extends InputKey implements IEventHandler {

    private static final class ProneKeyHolder {
        private static final ProneKey INSTANCE = new ProneKey();
    }

    public static ProneKey get() {
        return ProneKeyHolder.INSTANCE;
    }

    private ProneKey() {
        super(CustomInputKey.PRONE);
    }
    @Override protected IKeyMapping createKeyMapping(IKeyMapping.Creator creator) {
        return creator.create(this.key.getCategoryLang().getString(),
                IKeyConflictContext.Type.IN_GAME,
                IKeyModifier.Type.NONE,
                ClientInputUtils.KeyType.keyboard(),
                ClientInputUtils.KeyCode._KEY_C(),
                ClientInputCategory.SHOOTER);
    }

    public static final String _MANAGER_NAME = String.format("%s:%s", CustomGun.MOD_ID, ProneKey.class.getSimpleName());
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
        this.onPronePress(event.getAction());
    }
    @Override
    public void onMouseInput(IInputKeyManager inputKeyManager, IMouseButtonEvent event) {
        this.onPronePress(event.getAction());
    }
    private void onPronePress(int action) {
        if (!ClientInputUtils.isGameplayFocused()) return; // 不在焦点

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        ILocalShooter localShooter = ILocalShooterGetter.fromLocalPlayer(player);
        boolean holdToProne = KeyConfig.HOLD_TO_PRONE.get();

        switch (InputAction.of(action)) {
            case PRESS -> {
                localShooter.cgc$prone(holdToProne || !localShooter.cgc$isProne());
            }
            case RELEASE -> {
                if (holdToProne) localShooter.cgc$prone(false);
            }
        }
    }

    /**
     * 上一tick是否按着蹲键，用于检测趴姿下新按下蹲键
     */
    private boolean lastShiftKeyDown = false;
    /**
     * 本tick是否按着蹲键
     */
    private boolean shiftKeyDown = false;

    private void onPrepareClientTick(IPrepareClientTickEvent event) {
        this.shiftKeyDown = ClientInputUtils.Key.shift(Minecraft.getInstance().player);
        onProneHoldingPreInput(event);
        this.lastShiftKeyDown = shiftKeyDown;
    }

    /**
     * 判定优先级
     * <ol>
     *     <li>{@link KeyConfig#HOLD_TO_PRONE} 长按保持趴姿（焦点窗口+保持输入）</li>
     *     <li>{@link KeyConfig#SNEAK_INTERRUPT_PRONE} 蹲键取消趴姿</li>
     * </ol>
     */
    private void onProneHoldingPreInput(IPrepareClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        ILocalShooter localShooter = ILocalShooterGetter.fromLocalPlayer(player);

        boolean isProne = localShooter.cgc$isProne(); {
            // 蹲键取消趴姿
            if (isProne && KeyConfig.SNEAK_INTERRUPT_PRONE.get()) {
                if (!this.lastShiftKeyDown && this.shiftKeyDown) {
                    isProne = false;
                }
            }

            // 长按保持趴姿，覆盖蹲键取消
            if (KeyConfig.HOLD_TO_PRONE.get()) {
                isProne = ClientInputUtils.isGameplayFocused() // 在焦点
                        && this.keyMapping.get().isDown(); // 按住了趴键
            }
        }
        if (localShooter.cgc$isProne() != isProne) {
            localShooter.cgc$prone(isProne);
        }
    }

    // --------Deprecated--------

    /**
     * Controllable联动的写法要改, 至少肯定不是写在这里
     */
    @Deprecated(forRemoval = true)
    public static boolean onProneControllerPress(boolean isPress) {
        return false;
    }
}
