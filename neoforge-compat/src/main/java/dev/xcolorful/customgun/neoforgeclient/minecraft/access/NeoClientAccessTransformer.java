package dev.xcolorful.customgun.neoforgeclient.minecraft.access;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.xcolorful.customgun.client.CustomGunClient;
import dev.xcolorful.customgun.client.api.minecraft.access.IClientAccessTransformer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class NeoClientAccessTransformer implements IClientAccessTransformer {
    public static final NeoClientAccessTransformer INSTANCE = new NeoClientAccessTransformer();

    /**
     * 手动传NeoForge类为旧实现方式，现直接调用 {@link CustomGunClient#getAccessTransformer()} 即可
     */
    @SuppressWarnings("DeprecatedIsStillUsed")
    @Deprecated(forRemoval = false)
    public NeoClientAccessTransformer() {
    }

    @Override public void
    startUseItem(
            Minecraft minecraft
    ) {
        minecraft.startUseItem();
    }

    @Override public @Nullable Component
    getOverlayMessageString(
            Gui gui
    ) {
        // [1.20.1, 26.2)
//        return gui.overlayMessageString;

        // [26.2, )
        return gui.hud.overlayMessageString;
    }

    @Override public void
    ensureHasSentCarriedItem(
            MultiPlayerGameMode gameMode
    ) {
        gameMode.ensureHasSentCarriedItem();
    }

    @Override public Identifier
    getArmorTexture(
            Entity entity,
            ItemStack armor,
            Object layer,
            boolean inner,
            EquipmentSlot slot
    ) {
//        return null;
        // [1.21.1, )
//        return net.neoforged.neoforge.client.ClientHooks.getArmorTexture(entity, armor, layer, inner, slot);
        return null;
    }

    @Override public @Nullable Object
    getOutputState(
            RenderType renderType
    ) {
//        return null;
        // [1.20.6, 1.21.11)
//        return ((RenderType.CompositeRenderType) renderType).state.outputState;

        // [1.21.11, 26.3)
//        return renderType.state.outputTarget;

        // [26.3, )
        // OutputTarget 整体删除，改由 OitPipelineSet 表达；本方法没有调用方
        return null;
    }

    @Override public RenderPipeline
    getRenderPipeline(
            RenderType renderType
    ) {
//        return null;

        // [1.20.6, 1.21.11)
//        return ((RenderType.CompositeRenderType) renderType).renderPipeline;

        // [1.21.11, 26.4)
//        return renderType.pipeline();

        // [26.4, )
        // 管线改为按 OitStage 选择的 provider：非 OIT 阶段（stage == null）即原 RenderType#pipeline()
        return renderType.state.pipelineProvider.apply(null);
    }

    @Override public RenderSetup
    getState(
            RenderType renderType
    ) {
        return renderType.state;
    }

    @Override public @NotNull Map<String, Object>
    getRenderSetupTextures(
            RenderType renderType
    ) {
        return new HashMap<>();
    }

    @Override public @NotNull Matrix4f
    getRenderSetupTextureTransform(
            RenderType renderType
    ) {
//        return new Matrix4f();

        // [1.21.11, 26.2)
//        return renderType.state.textureTransform.getMatrix();

        // [26.2, )
        return renderType.state.textureTransform.createMatrix();
    }

    @Override public @Nullable Consumer<Matrix4f>
    getRenderSetupLayering(
            RenderType renderType
    ) {
        return renderType.state.layeringTransform.getModifier();
    }

    @Override public RenderSetup
    new_RenderSetup(
            RenderPipeline renderPipeline,
            RenderSetup renderSetup
    ) {
        /*
        26.3 的 RenderSetup 是不可变类：OutputTarget 被 OitPipelineSet 取代
        多出 outlineTextureName / forceSolidModelPhase，构造参数顺序也随之调整
        26.4：OitPipelineSet 换成按 OitStage 选择的 pipelineProvider，只替换非 OIT 阶段，其余阶段沿用原 provider
         */
        return new RenderSetup(
                stage -> stage == null ? renderPipeline : renderSetup.pipelineProvider.apply(stage),
                renderSetup.textures,
                renderSetup.useLightmap,
                renderSetup.useOverlay,
                renderSetup.layeringTransform,
                renderSetup.textureTransform,
                renderSetup.outlineProperty,
                renderSetup.outlineTextureName,
                renderSetup.affectsCrumbling,
                renderSetup.sortOnUpload
//                , renderSetup.bufferSize // [26.2, ) 移除
                , renderSetup.forceSolidModelPhase
        );
    }

    @Override public RenderPipeline
    RenderSystem_getPIPELINE_MODIFIERS_apply(
            RenderPipeline renderPipeline
    ) {
        return RenderSystem.PIPELINE_MODIFIERS.apply(renderPipeline);
    }
}
