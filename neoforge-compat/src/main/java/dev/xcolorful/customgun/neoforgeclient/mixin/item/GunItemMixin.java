package dev.xcolorful.customgun.neoforgeclient.mixin.item;

import dev.xcolorful.customgun.client.api.item.IAnimateGeoItem;
import dev.xcolorful.customgun.client.api.item.IItemBEWLR;
import dev.xcolorful.customgun.client.compat.minecraft.BlockEntityWithoutLevelRenderer;
import dev.xcolorful.customgun.client.renderer.item.GunItemRenderer;
import dev.xcolorful.customgun.core.item.gun.GunItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Consumer;

@Mixin(GunItem.class)
public abstract class GunItemMixin extends Item implements IAnimateGeoItem, IItemBEWLR {

    public GunItemRenderer cgc$renderer;

    public GunItemMixin(Properties properties) {
        super(properties);
    }

    // --------IClientItemExtensions-------

    @OnlyIn(Dist.CLIENT)
//    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Deprecated(since = "1.21.4")
//            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return GunItemMixin.this.cgc$getBEWLR();
            }

            @Deprecated(since = "1.21.4")
//            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity livingEntity, InteractionHand hand, ItemStack gunItem) {
                return GunItem.getArmPose(gunItem, livingEntity, hand);
            }
        });
    }

    // --------IAnimateGeoItem--------

    @Override
    public GunItemRenderer cgc$getCustomRenderer() {
        if (this.cgc$renderer == null) this.cgc$renderer = new GunItemRenderer();

        return this.cgc$renderer;
    }

    // --------IItemBEWLR--------

    @Override
    public GunItemRenderer cgc$getBEWLR() {
        return this.cgc$getCustomRenderer();
    }
}
