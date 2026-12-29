package dev.xcolorful.customgun.core.util;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.minecraft.IMcRegistry;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.commands.arguments.ValidationWrapper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.entity.AreaEffectCloud;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ParticleUtils {

    /**
     * @param particleLocation 简单粒子的资源位置
     * @return 粒子选项
     */
    public static @Nullable ParticleOptions getParticle(Identifier particleLocation) {
        IMcRegistry mcRegistry = CustomGun.getMcRegistry();

        @Nullable ParticleType<?> particleType = mcRegistry.getParticleType(particleLocation);
        if (particleType instanceof SimpleParticleType simpleParticleType) {
            return simpleParticleType;
        }

        return null;
    }
    /**
     * @param particleString 可以用粒子资源位置（同 {@link #getParticle}），也可以带参解析
     * @return 粒子选项
     */
    public static @Nullable ParticleOptions parseParticle(@Nullable String particleString) {
        if (particleString == null || particleString.isEmpty()) return null;

        try {
//            return ParticleArgument.readParticle(new StringReader(particleString),
                    // [1.20.1, 1.21.1)
//                    BuiltInRegistries.PARTICLE_TYPE.asLookup()
                    // [1.21.1, 26.4)
//                    CustomGun.getRegistryAccess()
//            );

            // [26.4, )
            // 26.4 起 readParticle 改为实例方法且需要 ParseContext
            return ParticleArgument.INSTANCE.parse(new StringReader(particleString),
                    new ParseContext.Simple(PermissionSet.NO_PERMISSIONS,
                            CustomGun.getRegistryAccess(),
                            FeatureFlagSet.of(),
                            ValidationWrapper.Provider.IMMEDIATE)
            );
        } catch (CommandSyntaxException e) {
            return null;
        }
    }

    public static void setCustomParticle(AreaEffectCloud cloud, @NotNull ParticleOptions particle) {
        // [1.20.1, 1.21.6)
        cloud.setParticle(particle);

        // [1.21.6, )
//        cloud.setCustomParticle(particle);
    }
}
