package dev.xcolorful.customgun.core.api.item.attachment;

import dev.xcolorful.customgun.client.resource.assets.display.AttachmentDisplay;
import dev.xcolorful.customgun.core.api.resource.ResourceTag;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import dev.xcolorful.customgun.core.resource.data.index.AttachmentIndex;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

public interface IAttachmentDataAccess extends IAttachmentStateAccess,
        IAttachmentNBTAccess,
        _IAttachmentPropertyAccess {

    /**
     * 获取配件资源位置，如不存在则返回 {@link ResourceTag#NULL_LOCATION}
     */
    @NotNull ResourceLocation getAttachmentLocation(ItemStack attachmentItem);
    void setAttachmentLocation(ItemStack attachmentItem, ResourceLocation attachmentLocation);

    /**
     * 获取配件类型，如无则返回 {@link AttachmentCategory#NONE}
     */
    @NotNull AttachmentCategory getAttachmentCategory(ItemStack attachmentItem);
    void setAttachmentCategory(ItemStack attachmentItem, AttachmentCategory attachmentCategory);

    /**
     * 请优先使用 {@link #getAttachmentCategory(ItemStack)}
     * <br>
     * 获取{@link AttachmentIndex}定义的配件类型，如无则返回 {@link AttachmentCategory#NONE}
     */
    @ApiStatus.Internal
    @NotNull AttachmentCategory getBuiltinAttachmentCategory(ItemStack attachmentItem);

    /**
     * {@link AttachmentDisplay#getScopeViewIndex()}
     */
    int getScopeViewIndex(ItemStack attachmentItem);
    void setScopeViewIndex(ItemStack attachmentItem, int scopeViewIndex);

    /**
     * {@link _ScopeData#getScopeZeroing()}
     */
    int getScopeZeroingIndex(ItemStack attachmentItem);
    void setScopeZeroingIndex(ItemStack attachmentItem, int scopeZeroingIndex);

    /**
     * {@link AttachmentDisplay#getLaserDisplay()}
     */
    boolean hasLaserColor(ItemStack attachmentItem);
    int getLaserColorInt(ItemStack attachmentItem);
    void setLaserColorInt(ItemStack attachmentItem, int laserColor);

    // --------Deprecated--------

    @Deprecated default ResourceLocation getAttachmentId(ItemStack attachmentItem) {
        return getAttachmentLocation(attachmentItem);
    }
    @Deprecated default void setAttachmentId(ItemStack attachmentItem, ResourceLocation attachmentId) {
        setAttachmentLocation(attachmentItem, attachmentId);
    }

    @Deprecated default AttachmentCategory getType(ItemStack attachmentItem) {
        return getAttachmentCategory(attachmentItem);
    }

    @Deprecated default int getZoomNumber(ItemStack attachmentItem) {
        return getScopeViewIndex(attachmentItem);
    }
    @Deprecated default void setZoomNumber(ItemStack attachmentItem, int zoomNumber) {
        setScopeViewIndex(attachmentItem, zoomNumber);
    }

    @Deprecated default boolean hasCustomLaserColor(ItemStack attachmentItem) {
        return hasLaserColor(attachmentItem);
    }
}
