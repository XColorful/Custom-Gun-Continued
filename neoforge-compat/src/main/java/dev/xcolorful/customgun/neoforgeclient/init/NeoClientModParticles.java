package dev.xcolorful.customgun.neoforgeclient.init;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.init.ClientModParticles;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = CustomGun.MOD_ID)
public class NeoClientModParticles {

    public static ClientModParticles CLIENT_MOD_PARTICLES = ClientModParticles.get();

    /**
     * [26.4, ) 粒子工厂改为客户端注册表，不再有 {@code RegisterParticleProvidersEvent}；
     * 注册键必须等于粒子类型 id
     */
    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(ClientRegistries.PARTICLE_PROVIDER)) return;
        CLIENT_MOD_PARTICLES.onRegisterParticleProviders(
                new ClientModParticles.ParticleRegisterer() {
                    @Override
                    public <T extends ParticleOptions> void register(ParticleType<T> type,
                                                                    ParticleProvider<T> provider) {
                        var location = BuiltInRegistries.PARTICLE_TYPE.getKey(type);
                        if (location == null) {
                            throw new IllegalStateException("Particle type " + type + " is not registered");
                        }
                        event.register(ClientRegistries.PARTICLE_PROVIDER,
                                location,
                                () -> provider);
                    }
                });
    }
}
