package dev.xcolorful.customgun.client.init;

import dev.xcolorful.customgun.client.compat.emf.EntityModelFeaturesCompat;
import dev.xcolorful.customgun.client.compat.firstperson.FirstPersonCompat;
import dev.xcolorful.customgun.client.compat.itemphysic.ItemPhysicCompat;
import dev.xcolorful.customgun.client.compat.playerrevive.PlayerReviveClientCompat;
import dev.xcolorful.customgun.client.compat.shouldersurfing.ShoulderSurfingCompat;
import dev.xcolorful.customgun.client.gui.overlay.crosshair.DefaultCrosshair;
import dev.xcolorful.customgun.client.gui.overlay.gunhud.DefaultGunHud;
import dev.xcolorful.customgun.client.gui.overlay.shooteroperation.DefaultShooterOperation;
import dev.xcolorful.customgun.client.init.registry.ClientRenderRegistry;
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
        LocalShooterNameParser.init();
        ItemPhysicCompat.init();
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

        [26.4, ) TODO: 26.4 的 RenderPassLayouts 固定要求 D32_FLOAT，
        主目标开模板后会变成 D32_FLOAT_S8_UINT，原版主通道 createRenderPass 直接抛格式不匹配。
        在不改动原版/其他模组渲染行为的前提下无法给主通道加模板附件，先关闭；
        瞄具遮罩（模板窗口）暂时失效，待 CGC 内部另行实现遮罩
         */
//        config.enableStencil();
    }
}
