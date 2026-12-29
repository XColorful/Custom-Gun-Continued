package dev.xcolorful.customgun.client.util;

import dev.xcolorful.customgun.client.CustomGunClient;
import dev.xcolorful.customgun.client.api.gui.GuiSize;
import dev.xcolorful.customgun.client.api.minecraft.texture.CustomTexture;
import dev.xcolorful.customgun.core.util.ColorUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class ClientGuiUtils {

    /**
     * {@code 返回值 / 2} 即屏幕中心的 {@code xOffset}
     * @return 渲染用的尺寸，缩放同 {@link GuiSize#_sizeToPixelRatio}
     */
    public static int getGuiScreenWidth(Minecraft minecraft) {
        return minecraft.getWindow().getGuiScaledWidth();
    }
    /**
     * {@code 返回值 / 2} 即屏幕中心的 {@code yOffset}
     * @return 渲染用的尺寸，缩放同 {@link GuiSize#_sizeToPixelRatio}
     */
    public static int getGuiScreenHeight(Minecraft minecraft) {
        return minecraft.getWindow().getGuiScaledHeight();
    }

    public static @Nullable Screen getCurrentScreen(Minecraft minecraft) {
        return minecraft.screen; // minecraft.gui.screen()
    }
    public static void setCurrentScreen(Minecraft minecraft, Screen screen) {
        minecraft.setScreen(screen); // minecraft.gui.setScreen(screen)
    }

    public static @Nullable Overlay getOverlay(Minecraft minecraft) {
        return minecraft.getOverlay(); // minecraft.gui.overlay()
    }
    public static void setOverlay(Minecraft minecraft, Overlay overlay) {
        minecraft.setOverlay(overlay); // minecraft.gui.setOverlay(overlay)
    }

    public static boolean isGuiHidden(Minecraft minecraft) {
        return minecraft.options.hideGui; // minecraft.gui.hud.isHidden();
    }

    public static @Nullable Component getActionBarMessage(Gui gui) {
        return CustomGunClient.getAccessTransformer().getOverlayMessageString(gui);
    }
    public static void setActionBarMessage(Gui gui, Component message, boolean animatedColor) {
        // [1.20.1, 26.2)
        gui.setOverlayMessage(message, animatedColor);

        // [26.2, )
//        gui.hud.setOverlayMessage(message, animatedColor);
    }

    public static void blitGuiTexture(GuiGraphics guiGraphics,
                                      CustomTexture customTexture,
                                      int startX, int startY,
                                      int width, int height,
                                      int uOffset, int vOffset,
                                      int uWidth, int vHeight) {
        Graphics.blitGuiTexture(guiGraphics,
                customTexture.getLocation(),
                startX, startY,
                width, height,
                uOffset, vOffset,
                uWidth, vHeight,
                customTexture.getWidth(), customTexture.getHeight());

    }

    public static class Widget {

        /**
         * 26.4 移除了 {@code AbstractWidget#isHoveredOrFocused}，改为直接调用
         */
        public static boolean isHoveredOrFocused(AbstractWidget widget) {
            return widget.isHovered() || widget.isFocused();
        }
    }

    public static class Graphics {

        public static void blitGuiTexture(GuiGraphics guiGraphics,
                                          ResourceLocation textureLocation,
                                          int startX, int startY,
                                          int width, int height,
                                          int uOffset, int vOffset,
                                          int uWidth, int vHeight,
                                          int textureWidth, int textureHeight) {
            guiGraphics.blit(
//                    RenderType::guiTextured, // [1.21.4, 1.21.6)
                    RenderPipelines.GUI_TEXTURED, // [1.21.6, 26.4)
//                    GuiPipeline.TEXTURED, // [26.4, )
                    textureLocation,
                    startX, startY,
//                  width, height, // [1.20.1, 1.21.4)
                    uOffset, vOffset,
                    width, height, // [1.21.4, )
                    uWidth, vHeight,
                    textureWidth, textureHeight);
        }
        public static void blitGuiTexture(GuiGraphics guiGraphics,
                                          ResourceLocation textureLocation,
                                          int startX, int startY,
                                          int width, int height,
                                          int uOffset, int vOffset,
                                          int uWidth, int vHeight,
                                          int textureWidth, int textureHeight,
                                          int rgb) {
            /* [1.20.1, 1.21.4)
            guiGraphics.setColor(
                    ColorUtils.ARGB32.toRed(rgb) / 255.0F,
                    ColorUtils.ARGB32.toGreen(rgb) / 255.0F,
                    ColorUtils.ARGB32.toBlue(rgb) / 255.0F,
                    ColorUtils.ARGB32.toAlpha(rgb) / 255.0F
            ); {
                blitGuiTexture(guiGraphics,
                        textureLocation,
                        startX, startY,
                        width, height,
                        uOffset, vOffset,
                        uWidth, vHeight,
                        textureWidth, textureHeight);
            }
            guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F); // 原版复位用白色
            */

//            /* [1.21.4, )

            guiGraphics.blit(
//                    RenderType::guiTextured, // [1.21.4, 1.21.6)
                    RenderPipelines.GUI_TEXTURED, // [1.21.6, 26.4)
//                    GuiPipeline.TEXTURED, // [26.4, )
                    textureLocation,
                    startX, startY,
                    uOffset, vOffset,
                    width, height,
                    uWidth, vHeight,
                    textureWidth, textureHeight,
                    rgb);
//             */
        }
        public static void blitCrosshairTexture(GuiGraphics guiGraphics,
                                                ResourceLocation textureLocation,
                                                int startX, int startY,
                                                int width, int height,
                                                int uOffset, int vOffset,
                                                int uWidth, int vHeight,
                                                int textureWidth, int textureHeight) {
            guiGraphics.blit(
//                    RenderType::guiTextured, // [1.21.4, 1.21.6)
                    RenderPipelines.GUI_TEXTURED, // [1.21.6, 26.4)
//                    GuiPipeline.TEXTURED, // [26.4, )
                    textureLocation,
                    startX, startY,
//                  width, height, // [1.20.1, 1.21.4)
                    uOffset, vOffset,
                    width, height, // [1.21.4, )
                    uWidth, vHeight,
                    textureWidth, textureHeight);
        }

        public static void drawText(GuiGraphics guiGraphics,
                                    Font font,
                                    Component component,
                                    int startX, int startY,
                                    int rgb) {
            guiGraphics.drawString(font, // text
                    component,
                    startX, startY,
                    ColorUtils.ARGB32.transparentable(rgb));
        }
        public static void drawText(GuiGraphics guiGraphics,
                                    Font font,
                                    FormattedCharSequence sequence,
                                    int startX, int startY,
                                    int rgb) {
            guiGraphics.drawString(font, // text
                    sequence,
                    startX, startY,
                    ColorUtils.ARGB32.transparentable(rgb));
        }

        public static void drawCenteredText(GuiGraphics guiGraphics,
                                            Font font,
                                            Component component,
                                            int startX, int startY,
                                            int rgb) {
            guiGraphics.drawCenteredString( // centeredText
                    font,
                    component,
                    startX, startY,
                    ColorUtils.ARGB32.transparentable(rgb));
        }
        public static void drawCenteredText(GuiGraphics guiGraphics,
                                            Font font,
                                            FormattedCharSequence sequence,
                                            int startX, int startY,
                                            int rgb) {
            guiGraphics.drawCenteredString( // centeredText
                    font,
                    sequence,
                    startX, startY,
                    ColorUtils.ARGB32.transparentable(rgb));
        }

        public static void drawTooltip(GuiGraphics guiGraphics,
                                       Font font,
                                       int startX, int startY,
                                       ItemStack itemStack) {
            guiGraphics.setTooltipForNextFrame(
                    font,
                    itemStack,
                    startX, startY);
        }

        public static void drawItem(GuiGraphics guiGraphics,
                                    ItemStack itemStack,
                                    int startX, int startY) {
            guiGraphics.renderItem( // item
                    itemStack,
                    startX, startY);
        }

        public static void fill(GuiGraphics guiGraphics,
                                int startX, int startY,
                                int width, int height,
                                int rgb) {
            guiGraphics.fill(startX, startY,
                    width, height,
                    rgb);
        }
        public static void outline(GuiGraphics guiGraphics,
                                   int startX, int startY,
                                   int width, int height,
                                   int rgb) {
            /*
            1.21.10 只有 submitOutline
            延迟到 renderDeferredElements 才绘制，不等价于原 renderOutline 语义
             */
            guiGraphics.fill(startX, startY, startX + width, startY + 1, rgb);
            guiGraphics.fill(startX, startY + height - 1, startX + width, startY + height, rgb);
            guiGraphics.fill(startX, startY + 1, startX + 1, startY + height - 1, rgb);
            guiGraphics.fill(startX + width - 1, startY + 1, startX + width, startY + height - 1, rgb);
        }
    }
}
