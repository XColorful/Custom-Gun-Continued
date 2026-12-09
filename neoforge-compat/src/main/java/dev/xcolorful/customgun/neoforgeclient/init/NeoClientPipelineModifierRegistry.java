package dev.xcolorful.customgun.neoforgeclient.init;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.init.ClientPipelineModifierRegistry;
import dev.xcolorful.customgun.neoforgeclient.minecraft.pipeline.NeoPipelineModifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.ApiStatus;

/*
为了跨版本提前知道1.21.6neoforge的移植方式，添加此类作为占位符
 */
@ApiStatus.AvailableSince("1.21.6")
@EventBusSubscriber(value = Dist.CLIENT, modid = CustomGun.MOD_ID)
public class NeoClientPipelineModifierRegistry {

    private static final ClientPipelineModifierRegistry CLIENT_PIPELINE_MODIFIER_REGISTRY = ClientPipelineModifierRegistry.get();

    /**
     * [26.4, ) 管线修饰器改为客户端注册表，不再有 {@code RegisterPipelineModifiersEvent}
     */
    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(NeoForgeClientRegistries.Keys.RENDER_PIPELINE_MODIFIER)) return;
        CLIENT_PIPELINE_MODIFIER_REGISTRY.onRegisterPipelineModifiers((modifier) -> {
            NeoPipelineModifier neoPipelineModifier = NeoPipelineModifier.of(modifier);
            event.register(NeoForgeClientRegistries.Keys.RENDER_PIPELINE_MODIFIER,
                    neoPipelineModifier.pipelineModifier.getRegistryLocation(), () -> neoPipelineModifier.modifier);
        });
    }
}
