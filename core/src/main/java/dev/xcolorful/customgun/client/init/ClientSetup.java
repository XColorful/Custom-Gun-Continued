package dev.xcolorful.customgun.client.init;

import dev.xcolorful.customgun.client.compat.emf.EntityModelFeaturesCompat;
import dev.xcolorful.customgun.client.compat.firstperson.FirstPersonCompat;
import dev.xcolorful.customgun.client.compat.itemphysic.ItemPhysicCompat;
import dev.xcolorful.customgun.client.compat.itemphysic.ItemPhysicLiteCompat;
import dev.xcolorful.customgun.client.compat.playerrevive.PlayerReviveClientCompat;
import dev.xcolorful.customgun.client.compat.shouldersurfing.ShoulderSurfingCompat;
import dev.xcolorful.customgun.client.gui.overlay.crosshair.DefaultCrosshair;
import dev.xcolorful.customgun.client.gui.overlay.gunhud.DefaultGunHud;
import dev.xcolorful.customgun.client.gui.overlay.shooteroperation.DefaultShooterOperation;
import dev.xcolorful.customgun.client.init.registry.ClientRenderRegistry;
import dev.xcolorful.customgun.client.text.placeholder.attachment.LocalHitDistanceParser;
import dev.xcolorful.customgun.client.text.placeholder.attachment.LocalZeroingParser;
import dev.xcolorful.customgun.client.text.placeholder.shooter.LocalShooterNameParser;

public class ClientSetup {

    private static final ClientSetup INSTANCE = new ClientSetup();
    public static ClientSetup get() {
        return INSTANCE;
    }
    private ClientSetup() {}

    @SuppressWarnings("deprecation")
    public void onClientSetup() {
        ClientRenderRegistry._registerRenderPipelines();

        this._onBuiltinAddonClientSetup();
    }
    /**
     * 模组内置的扩展模块，相当于可拆卸的独立扩展模组
     */
    private void _onBuiltinAddonClientSetup() {
        DefaultCrosshair.init();
        DefaultGunHud.init();
        DefaultShooterOperation.init();
//        DefaultShooterAnimator.init(); // 已改用别的方案
        FirstPersonCompat.init();
        ShoulderSurfingCompat.init();
        LocalZeroingParser.init();
        LocalHitDistanceParser.init();
        LocalShooterNameParser.init();
        ItemPhysicCompat.init();
        ItemPhysicLiteCompat.init();
        PlayerReviveClientCompat.init();
        EntityModelFeaturesCompat.init();
    }

    @FunctionalInterface
    public interface MainRenderTargetConfig {
        void enableStencil();
    }
    public void onConfigureMainRenderTarget(MainRenderTargetConfig config) {
        /*
        可以让第一次用模板的时候不会出现一帧黑屏
        也可能增加一些对其他模组兼容性

        [26.4, ) 主目标深度会变成 D32_FLOAT_S8_UINT，而原版 RenderPassLayouts 固定声明 D32_FLOAT。
        逐 pass 的 layout 适配见 neoforge-compat 的 StencilRenderPassLayouts：
        RenderPassDescriptor.Builder 与管线预编译都会换成与主目标匹配的 stencil 变体，
        因此这里可以正常开启模板
         */
        config.enableStencil();
    }
}
