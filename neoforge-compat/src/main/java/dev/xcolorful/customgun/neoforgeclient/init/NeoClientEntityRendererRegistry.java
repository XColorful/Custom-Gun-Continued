package dev.xcolorful.customgun.neoforgeclient.init;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.init.ClientEntityRendererRegistry;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = CustomGun.MOD_ID)
public class NeoClientEntityRendererRegistry {

    private static final ClientEntityRendererRegistry CLIENT_ENTITY_RENDERER_REGISTRY = ClientEntityRendererRegistry.get();

    /**
     * [26.4, ) 实体渲染器改为客户端注册表，不再有 {@code EntityRenderersEvent.RegisterRenderers}；
     * 注册键必须等于实体类型 id
     */
    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER)) return;
        CLIENT_ENTITY_RENDERER_REGISTRY.registerEntityRenderers(
                new ClientEntityRendererRegistry.EntityRendererRegistrar() {
                    @Override
                    public <T extends Entity> void register(EntityType<? extends T> entityType,
                                                            EntityRendererProvider<T> entityRendererProvider) {
                        var location = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
                        if (location == null) {
                            throw new IllegalStateException("Entity type " + entityType + " is not registered");
                        }
                        event.register(ClientRegistries.ENTITY_RENDERER,
                                location,
                                () -> entityRendererProvider);
                    }
                });
    }
}
