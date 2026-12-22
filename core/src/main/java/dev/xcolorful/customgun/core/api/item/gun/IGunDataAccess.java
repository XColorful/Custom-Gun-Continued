package dev.xcolorful.customgun.core.api.item.gun;

import dev.xcolorful.customgun.core.api.resource.ResourceTag;
import dev.xcolorful.customgun.core.resource.instance.data.GunIndexInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface IGunDataAccess extends IGunStateAccess,
        IGunAmmoDataAccess, IGunAttachmentDataAccess,
        IGunExpAccess,
        _IGunPropertyAccess {

    @Nullable String getManagerGroupTag(ItemStack gunItem);
    void setManagerGroupTag(ItemStack gunItem, @Nullable String managerGroupTag);

    /**
     * 获取枪械资源位置，如不存在则返回 {@link ResourceTag#NULL_LOCATION}
     */
    @NotNull ResourceLocation getGunLocation(ItemStack gunItem);
    void setGunLocation(ItemStack gunItem, ResourceLocation gunLocation);
    /**
     * 获取NBT指定的GunDisplay，其次查找{@link GunIndexInstance}，如无则返回 {@link ResourceTag#NULL_LOCATION}
     */
    @NotNull ResourceLocation getGunDisplayLocation(ItemStack gunItem);
    void setGunDisplayLocation(ItemStack gunItem, ResourceLocation gunDisplayLocation);

    // --------Deprecated--------

    @Deprecated default @NotNull ResourceLocation getGunId(ItemStack gunItem) {
        return getGunLocation(gunItem);
    }
    @Deprecated default void setGunId(ItemStack gunItem, ResourceLocation gunLocation) {
        setGunDisplayLocation(gunItem, gunLocation);
    }
    @Deprecated default @NotNull ResourceLocation getGunDisplayId(ItemStack gunItem) {
        return getGunLocation(gunItem);
    }
    @Deprecated default void setGunDisplayId(ItemStack gunItem, ResourceLocation gunDisplayLocation) {
        setGunDisplayLocation(gunItem, gunDisplayLocation);
    }
}
