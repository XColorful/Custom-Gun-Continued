package dev.xcolorful.customgun.core.api.minecraft;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

public interface IMcRegistry {

    @Nullable ResourceLocation createResourceLocation(String rlString);
    <T> ResourceKey<T> createResourceKey(ResourceKey<? extends Registry<T>> registryName, ResourceLocation rl);

    @Nullable Block getBlock(ResourceLocation rl);
    @Nullable ResourceLocation getBlockRl(Block block);
    @Nullable ParticleType<?> getParticleType(ResourceLocation rl);
    @Nullable ResourceLocation getParticleTypeRl(ParticleType<?> particleType);
    @Nullable MobEffect getMobEffect(ResourceLocation rl);
    /**
     * 返回类型随版本分支变化，调用方请使用 {@code var}
     * <ul>
     *     <li>[1.20.1, 1.21.1) {@code MobEffect}</li>
     *     <li>[1.21.1, ) {@code Holder<MobEffect>}</li>
     * </ul>
     * {@link net.minecraft.world.effect.MobEffectInstance} 构造函数首参也是相同的变化
     */
    @Nullable Holder<MobEffect> getMobEffect_orHolder(ResourceLocation rl);
    @Nullable ResourceLocation getMobEffectRl(MobEffect mobEffect);
    @Nullable Item getItem(ResourceLocation rl);
    @Nullable ResourceLocation getItemRl(Item item);
    @Nullable EntityType<?> getEntityType(ResourceLocation rl);
    @Nullable ResourceLocation getEntityTypeRl(EntityType<?> entityType);

    boolean isModLoaded(String modId);

    MinecraftServer getMinecraftServer();

    @ApiStatus.AvailableSince("1.21.1")
    @Nullable RegistryAccess getRegistryAccess();
}
