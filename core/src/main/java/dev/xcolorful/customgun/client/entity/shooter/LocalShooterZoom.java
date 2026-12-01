package dev.xcolorful.customgun.client.entity.shooter;

import dev.xcolorful.customgun.client.api.entity.LocalShooterProperty;
import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.resource.assets.display.AttachmentDisplay;
import dev.xcolorful.customgun.client.resource.instance.data.ClientAttachmentIndexInstance;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentCategory;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentNBTAccessor;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.developer.PlannedRefactor;
import dev.xcolorful.customgun.core.entity.shooter.LivingShooterZoom;
import dev.xcolorful.customgun.core.network.message.shooter.C2SMessageShooterZeroing;
import dev.xcolorful.customgun.core.network.message.shooter.C2SMessageShooterZoom;
import dev.xcolorful.customgun.core.resource.data.data.AttachmentData;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import dev.xcolorful.customgun.core.resource.instance.data.AttachmentIndexInstance;
import dev.xcolorful.customgun.core.util.SendUtils;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class LocalShooterZoom extends LocalShooterAspect {

    public LocalShooterZoom(LocalPlayer localShooter, LocalShooterProperty localShooterProperty) {
        super(localShooter, localShooterProperty);
    }

    /**
     * 对应 {@link LivingShooterZoom#zoom}
     */
    public void zoom(int offset, boolean cycle) {
        // 1. 手持枪械检查
        ItemStack gunItem = this.localShooter.getMainHandItem();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return;

        _doZoom(iGun, gunItem, offset, cycle);
    }
    private void _doZoom(IGun iGun, ItemStack gunItem,
                         int offset, boolean cycle) {
        final var SCOPE = AttachmentCategory.SCOPE;
        @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
        if (scopeCustomDataTag == null) return;

        var scopeLocation = iGun.getAttachmentLocation(gunItem, SCOPE);
        @Nullable ClientAttachmentIndexInstance clientAttachmentIndexInstance = ClientResourceApi.getClientAttachmentIndexInstance(scopeLocation);
        if (clientAttachmentIndexInstance == null) return;

        AttachmentDisplay attachmentDisplay = clientAttachmentIndexInstance.getAttachmentDisplay();

        final int fromScopeViewIndex = AttachmentNBTAccessor.INSTANCE.getScopeViewIndex(scopeCustomDataTag);
        int scopeViewIndex = fromScopeViewIndex;
        if (scopeViewIndex < 0) {
            scopeViewIndex = 0;
        }

        if (PlannedRefactor.MOVE_SCOPE_VIEW_INDEX_TO_CORE) {} // 放在资源包，服务端就没法做校验了
        int @Nullable [] scopeViewIndexList = attachmentDisplay.getScopeViewIndex();
        if (scopeViewIndexList == null) return;

        /**
         * {@link ClientAttachmentIndexInstance#checkScopeViewIndex}不保证列表长度不为0
         */
        if (scopeViewIndexList.length == 0) return;

        int toScopeViewIndex; {
            toScopeViewIndex = scopeViewIndex + offset;
            if (cycle) { // 循环
                toScopeViewIndex = (toScopeViewIndex % scopeViewIndexList.length + scopeViewIndexList.length) % scopeViewIndexList.length;
            } else { // 不循环，限制到列表上下界
                toScopeViewIndex = Math.max(0, Math.min(toScopeViewIndex, scopeViewIndexList.length - 1));
            }
        }
        if (fromScopeViewIndex == toScopeViewIndex) return;

        if (PlannedRefactor.SMOOTH_ZOOM_SCROLLING) {}
        SendUtils.sendMessageToServer(new C2SMessageShooterZoom(fromScopeViewIndex, toScopeViewIndex));
    }

    public void zeroing(int offset) {
        // 1. 手持枪械检查
        ItemStack gunItem = this.localShooter.getMainHandItem();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return;

        _doZeroing(iGun, gunItem, offset);
    }
    /**
     * 对齐 {@link LivingShooterZoom#_doZeroing}
     * TODO
     */
    private void _doZeroing(IGun iGun, ItemStack gunItem,
                            int offset) {
        final var SCOPE = AttachmentCategory.SCOPE;
        @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
        if (scopeCustomDataTag == null) return;

        var scopeLocation = iGun.getAttachmentLocation(gunItem, SCOPE);
        @Nullable AttachmentIndexInstance attachmentIndexInstance = ResourceApi.getAttachmentIndexInstance(scopeLocation);
        if (attachmentIndexInstance == null) return;

        AttachmentData attachmentData = attachmentIndexInstance.getAttachmentData();
        @Nullable _ScopeData scopeData = attachmentData.getScopeData();
        if (scopeData == null) return;
        int @Nullable [] scopeZeroing = scopeData.getScopeZeroing();
        if (scopeZeroing == null || scopeZeroing.length == 0) return;

        final int fromScopeZeroingIndex = AttachmentNBTAccessor.INSTANCE.getScopeZeroingIndex(scopeCustomDataTag);
        int scopeZeroingIndex = fromScopeZeroingIndex;
        if (scopeZeroingIndex < 0) {
            scopeZeroingIndex = 0;
        }

        int toScopeZeroingIndex; {
            toScopeZeroingIndex = Mth.clamp(scopeZeroingIndex + offset, 0, scopeZeroing.length);
        }
        if (fromScopeZeroingIndex == toScopeZeroingIndex) return;

        SendUtils.sendMessageToServer(new C2SMessageShooterZeroing(fromScopeZeroingIndex, toScopeZeroingIndex));
    }
}
