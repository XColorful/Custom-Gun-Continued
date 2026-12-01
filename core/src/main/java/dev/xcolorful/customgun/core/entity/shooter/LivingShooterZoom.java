package dev.xcolorful.customgun.core.entity.shooter;

import dev.xcolorful.customgun.core.api.entity.ShooterProperty;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentCategory;
import dev.xcolorful.customgun.core.api.item.attachment.AttachmentNBTAccessor;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.api.resource.ResourceApi;
import dev.xcolorful.customgun.core.developer.PlannedRefactor;
import dev.xcolorful.customgun.core.resource.data.data.AttachmentData;
import dev.xcolorful.customgun.core.resource.data.data.attachment._ScopeData;
import dev.xcolorful.customgun.core.resource.instance.data.AttachmentIndexInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class LivingShooterZoom extends LivingShooterAspect {

    public LivingShooterZoom(LivingEntity livingShooter, ShooterProperty shooterProperty) {
        super(livingShooter, shooterProperty);
    }

    public void zoom(int fromScopeViewIndex, int toScopeViewIndex) {
        // 1. 手持枪械检查
        if (this.shooterProperty.currentGunItem == null) return;
        ItemStack gunItem = this.shooterProperty.currentGunItem.get();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return;

        _doZoom(iGun, gunItem, fromScopeViewIndex, toScopeViewIndex);
    }
    private void _doZoom(IGun iGun, ItemStack gunItem,
                         int fromScopeViewIndex, int toScopeViewIndex) {
        final var SCOPE = AttachmentCategory.SCOPE;
        @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
        if (scopeCustomDataTag == null) return;

        var scopeLocation = iGun.getAttachmentLocation(gunItem, SCOPE);
        @Nullable AttachmentIndexInstance attachmentIndexInstance = ResourceApi.getAttachmentIndexInstance(scopeLocation);
        if (attachmentIndexInstance == null) return;

//        // ↓旧实现
//        int scopeViewIndex = AttachmentNBTAccessor.INSTANCE.getScopeViewIndex(scopeCustomDataTag);
//        scopeViewIndex++;
//        zoomNumber = zoomNumber % (Integer.MAX_VALUE - 1); // 取模不能避免变负，原模组的注释有误
//        if (scopeViewIndex < 0) {
//            if (PlannedRefactor.MOVE_SCOPE_VIEW_INDEX_TO_CORE) {}
//            scopeViewIndex = 0;
//        }

        int scopeViewIndex = AttachmentNBTAccessor.INSTANCE.getScopeViewIndex(scopeCustomDataTag);
        if (scopeViewIndex != fromScopeViewIndex) { // 客户端还没收到更新就又缩放
            // 允许客户端快速滚轮，只是开镜散布判定跟客户端有点延迟
//            if (scopeViewIndex >= 0) {
//                // 服务端数据合法，强行再写入一次 (不提前return)
//                toScopeViewIndex = scopeViewIndex;
//            }
        }

        if (toScopeViewIndex < 0) {
            if (PlannedRefactor.MOVE_SCOPE_VIEW_INDEX_TO_CORE) {}
            toScopeViewIndex = 0;
        }

        { // 写入操作需要保存
            AttachmentNBTAccessor.INSTANCE.setScopeViewIndex(scopeCustomDataTag, toScopeViewIndex);
        }
        iGun.setAttachmentCustomDataTag(gunItem, SCOPE, scopeCustomDataTag);

        return;
    }

    /**
     * TODO 临时测试用数据
     */
    public static final int[] tempZeroingData = new int[]{0, 100, 200, 300};

    public void zeroing(int fromScopeZeroingIndex, int toScopeZeroingIndex) {
        // 1. 手持枪械检查
        if (this.shooterProperty.currentGunItem == null) return;
        ItemStack gunItem = this.shooterProperty.currentGunItem.get();
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return;

        _doZeroing(iGun, gunItem, fromScopeZeroingIndex, toScopeZeroingIndex);
    }
    /**
     * TODO
     */
    private void _doZeroing(IGun iGun, ItemStack gunItem,
                            int fromScopeZeroingIndex, int toScopeZeroingIndex) {
        final var SCOPE = AttachmentCategory.SCOPE;
        @Nullable CompoundTag scopeCustomDataTag = iGun.getAttachmentCustomDataTag(gunItem, SCOPE);
        if (scopeCustomDataTag == null) return;

        var scopeLocation = iGun.getAttachmentLocation(gunItem, SCOPE);
        @Nullable AttachmentIndexInstance attachmentIndexInstance = ResourceApi.getAttachmentIndexInstance(scopeLocation);
        if (attachmentIndexInstance == null) return;

        AttachmentData attachmentData = attachmentIndexInstance.getAttachmentData();
        @Nullable _ScopeData scopeData = attachmentData.getScopeData();
        int[] zeroingData = tempZeroingData;

        if (zeroingData.length == 0) return;

        int scopeZeroingIndex = AttachmentNBTAccessor.INSTANCE.getScopeZeroingIndex(scopeCustomDataTag);
        if (scopeZeroingIndex != fromScopeZeroingIndex) { // 客户端还没收到更新就又调整
            // 同_doZoom，但是没有鼠标滚轮，人工点按基本按不出这个问题
        }

        toScopeZeroingIndex = Mth.clamp(toScopeZeroingIndex, 0, zeroingData.length - 1);
        if (scopeZeroingIndex == toScopeZeroingIndex) return;

        { // 写入操作需要保存
            AttachmentNBTAccessor.INSTANCE.setScopeZeroingIndex(scopeCustomDataTag, toScopeZeroingIndex);
        }
        iGun.setAttachmentCustomDataTag(gunItem, SCOPE, scopeCustomDataTag);

        return;
    }
}
