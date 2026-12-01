package dev.xcolorful.customgun.core.api.item.attachment;

import dev.xcolorful.customgun.client.resource.assets.display.AttachmentDisplay;
import dev.xcolorful.customgun.core.api.resource.ResourceTag;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * 非 ItemStack 形式的 Access，用于枪械NBT的情况
 */
public interface IAttachmentNBTAccess {

    /**
     * 获取配件资源位置，如不存在则返回 {@link ResourceTag#NULL_LOCATION}
     */
    @NotNull ResourceLocation getAttachmentLocation(CompoundTag attachmentCustomDataTag);
    void setAttachmentLocation(CompoundTag attachmentCustomDataTag, ResourceLocation location);

    /**
     * 获取配件类型，如无则返回 {@link AttachmentCategory#NONE}
     */
    @NotNull AttachmentCategory getAttachmentCategory(CompoundTag attachmentCustomDataTag);
    void setAttachmentCategory(CompoundTag attachmentCustomDataTag, AttachmentCategory attachmentCategory);

    /**
     * {@link AttachmentDisplay#getScopeViewIndex()}
     */
    int getScopeViewIndex(CompoundTag attachmentCustomDataTag);
    void setScopeViewIndex(CompoundTag attachmentCustomDataTag, int scopeViewIndex);

    /**
     * {@link _ScopeData#getScopeZeroing()}
     */
    int getScopeZeroingIndex(CompoundTag attachmentCustomDataTag);
    void setScopeZeroingIndex(CompoundTag attachmentCustomDataTag, int scopeZeroingIndex);

    /**
     * {@link AttachmentDisplay#getLaserDisplay()}
     */
    boolean hasLaserColor(CompoundTag attachmentCustomDataTag);
    int getLaserColor(CompoundTag attachmentCustomDataTag);
    void setLaserColor(CompoundTag attachmentCustomDataTag, int laserColor);

    // --------Deprecated--------

    @Deprecated static int getZoomNumberFromTag(CompoundTag attachmentCustomDataTag) {
        return AttachmentNBTAccessor.INSTANCE.getScopeViewIndex(attachmentCustomDataTag);
    }
    @Deprecated static void setZoomNumberToTag(CompoundTag attachmentCustomDataTag, int zoomNumber) {
        AttachmentNBTAccessor.INSTANCE.setScopeViewIndex(attachmentCustomDataTag, zoomNumber);
    }
}
