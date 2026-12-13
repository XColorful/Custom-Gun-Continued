package dev.xcolorful.customgun.neoforgeclient.minecraft.access;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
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

        // [1.21.11, )
        return renderType.pipeline();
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
         */
        return new RenderSetup(renderPipeline,
                renderSetup.oitPipelineSet,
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
