package dev.xcolorful.customgun.core.text.placeholder.attachment;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentCategory;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentNBTAccessor;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.api.text.placeholder.IPlaceholderParser;
import dev.xcolorful.customgun.core.api.text.placeholder.attachment.ZeroingParserTag;
import dev.xcolorful.customgun.core.entity.shooter.LivingShooterZoom;
import dev.xcolorful.customgun.core.resource.data.data.AttachmentData;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import dev.xcolorful.customgun.core.resource.instance.data.AttachmentIndexInstance;
import dev.xcolorful.customgun.core.util.Mth;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 读取枪械归零信息
 * <li>如需客户端解析，应改用本地直读的 {@code LocalZeroingParser}</li>
 */
public class ZeroingParser implements IPlaceholderParser {
    public static final ZeroingParser INSTANCE = new ZeroingParser();

    public static void init() {
        CustomGun.getPlaceholderManager().register(INSTANCE);
    }

    // --------IPlaceholderParser--------

    @Override
    public String getPlaceholderKey() {
        return ZeroingParserTag.PLACEHOLDER_KEY;
    }

    /**
     * 对齐 {@link LivingShooterZoom#_doZeroing}
     */
    @Override
    public @NotNull String parsePlaceholderKey(ItemStack gunItem) {
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return "";

        int zeroing = this.getZeroing(iGun, gunItem);
        if (zeroing < 0) return "";

        return String.valueOf(zeroing);
    }

    /**
     * @return {@code < 0} 表示取消，{@code 0} 为可显示归零
     */
    private int getZeroing(IGun iGun, ItemStack gunItem) {
        final var SCOPE = AttachmentCategory.SCOPE;
        @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
        if (scopeCustomDataTag == null) return -1;

        var scopeLocation = iGun.getAttachmentLocation(gunItem, SCOPE);
        @Nullable AttachmentIndexInstance attachmentIndexInstance = ResourceApi.getAttachmentIndexInstance(scopeLocation);
        if (attachmentIndexInstance == null) return -1;

        AttachmentData attachmentData = attachmentIndexInstance.getAttachmentData();
        @Nullable _ScopeData scopeData = attachmentData.getScopeData();
        if (scopeData == null) return -1;
        int @Nullable [] scopeZeroing = scopeData.getScopeZeroing();
        if (scopeZeroing == null || scopeZeroing.length == 0) return -1;

        int scopeZeroingIndex = AttachmentNBTAccessor.INSTANCE.getScopeZeroingIndex(scopeCustomDataTag);
        int zeroingIndex = Mth.clamp(scopeZeroingIndex, 0, scopeZeroing.length - 1);
        return scopeZeroing[zeroingIndex];
    }
}
