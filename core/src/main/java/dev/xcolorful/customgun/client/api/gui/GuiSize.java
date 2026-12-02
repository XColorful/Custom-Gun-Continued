package dev.xcolorful.customgun.client.api.gui;

import org.jetbrains.annotations.ApiStatus;

/**
 * 用于GUI尺寸计算
 * <ul>
 *     <li>该类以1920x1080下的像素为计算标准</li>
 * </ul>
 * TODO 可能要随{@code Minecraft#getInstance().getWindow().getGuiScale()}实时算（改成函数接口）来适配不同配置
 */
public class GuiSize {

    /**
     * 1920x1080p下，每1数值对应4像素
     */
    @ApiStatus.Internal public static final int _sizeToPixelRatio = 4;

    /**
     * 以原版聊天栏为标准
     */
    public static class Text {
        /**
         * 文本高32像素
         */
        @ApiStatus.Internal public static final int _textHeightPixel = 32;
        /**
         * 阴影在文字下方扩展2像素
         */
        @ApiStatus.Internal public static final int _textShadowExpansionPixel = 2;
        /**
         * 每行文本(含阴影)下方额外空2像素
         */
        @ApiStatus.Internal public static final int _textSpaceExpansionPixel = 2;

        public static final int TEXT_LINE_HEIGHT = (_textHeightPixel + _textShadowExpansionPixel + _textSpaceExpansionPixel) / _sizeToPixelRatio;

        /**
         * 原版物品tooltip每行间隔4像素
         */
        @ApiStatus.Internal public static final int _textLineSpacingPixel = 4;

        public static final int TEXT_LINE_SPACING = _textLineSpacingPixel / _sizeToPixelRatio;

        /**
         * 一个中文字符宽36像素 (文字+阴影32像素、文字后的空间占4像素)
         */
        public static final int CHINESE_CHAR_WIDTH = 36 / _sizeToPixelRatio;

        private Text() {}
    }

    /**
     * GUI物品尺寸 (装备栏)
     */
    public static class Item {
        /**
         * 图像高64像素
         */
        @ApiStatus.Internal public static final int _itemHeightPixel = 64;
        /**
         * 图像宽64像素
         */
        @ApiStatus.Internal public static final int _itemWidthPixel = 64;

        public static final int ITEM_HEIGHT = _itemHeightPixel / _sizeToPixelRatio;
        public static final int ITEM_WIDTH = _itemWidthPixel / _sizeToPixelRatio;

        private Item() {}
    }

    /**
     * 原版GUI尺寸
     */
    public static class Vanilla {
        /**
         * (原版渲染) 图像高60像素
         */
        @ApiStatus.Internal public static final int _crosshairHeightPixel = 60;
        /**
         * (原版渲染) 图像宽60像素
         */
        @ApiStatus.Internal public static final int _crosshairWidthPixel = 60;

        /**
         * 原版准心中心是离屏幕中心偏离0.5的
         * @see net.minecraft.client.gui.Gui
         */
        public static final int CROSSHAIR_HEIGHT = _crosshairHeightPixel / _sizeToPixelRatio;
        public static final int CROSSHAIR_WIDTH = _crosshairWidthPixel / _sizeToPixelRatio;

        /**
         * 原版action bar位置距离中心往下偏252像素
         */
        @ApiStatus.Internal public static final int _overlayHeightOffsetPixel = 252;

        /**
         * 如需在action bar下渲染还需要偏移一行间距（{@link GuiSize.Text#TEXT_LINE_HEIGHT}）
         */
        public static final int OVERLAY_HEIGHT_OFFSET = _overlayHeightOffsetPixel / _sizeToPixelRatio;
    }

    private GuiSize() {}
}
