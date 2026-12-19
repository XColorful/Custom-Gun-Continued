package dev.xcolorful.customgun.neoforgeclient.mixin.renderer;

import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 在 {@code DirectStateAccess} 基类上暴露 {@code stateManager} 访问器
 * <ul>
 *     <li>{@code stateManager} 声明在 {@code DirectStateAccess} 基类上</li>
 *     <li>Mixin 的 {@code @Shadow} 不会查找父类字段</li>
 *     <li>供 Core 与 Emulated 混入读取</li>
 * </ul>
 */
@ApiStatus.AvailableSince("26.4")
@Mixin(DirectStateAccess.class)
public interface GlDirectStateAccessAccessor {

    @Accessor("stateManager")
    GlStateManager cgc$stateManager();
}
