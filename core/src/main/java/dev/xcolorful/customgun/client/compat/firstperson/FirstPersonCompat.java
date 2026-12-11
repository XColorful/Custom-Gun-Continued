package dev.xcolorful.customgun.client.compat.firstperson;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.item.IAnimateGeoItem;
import dev.xcolorful.customgun.client.api.renderer.KeepingItemRenderer;
import dev.xcolorful.customgun.client.renderer.shooter.FirstPersonRender;
import dev.xcolorful.customgun.core.api.item.animation.IAnimationItemGetter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * First-person Model 兼容类
 * <ul>
 *     冲突项
 *     <li>FPM 读的是实时手持槽位物品，拿不到 {@link KeepingItemRenderer} 持续渲染的物品</li>
 *     <li>FPM 先接管渲染并取消事件，则 {@link FirstPersonRender} 被跳过</li>
 * </ul>
 * <ul>
 *     CGC兼容设计
 *     <li>当{@code FirstPersonCompat.shouldRenderVanillaHand} 返回 {@code false}时，根据 {@link #enableFirstPersonRenderCompat} 总开关决定是否启用兼容</li>
 *     <li>当{@code FirstPersonCompat.shouldRenderVanillaHand} 返回 {@code true}时，保持原先的 FPM 被“CGC完全接管”，第一人称仅 CGC 渲染</li>
 * </ul>
 */
public class FirstPersonCompat {

    /**
     * 给兼容模组用，判断同 {@link FirstPersonRender#onRenderHand}
     * @return 第一人称渲染物品资源位置，若没有则返回 {@code null}；不包含是否为当前玩家的判断
     */
    public static @Nullable ResourceLocation getFirstPersonAnimatedItemLocation() {
        ItemStack animationItem = KeepingItemRenderer.cgc$getRenderer().cgc$getCurrentItem();
        if (
                IAnimationItemGetter.fromItemStack(animationItem) != null
                && IAnimateGeoItem.cgc$getCustomRenderer(animationItem) != null
        ) {
            return CustomGun.getMcRegistry().getItemRl(animationItem.getItem());
        }

        return null;
    }

    /**
     * 仅用于提示有这对FPM的兼容方案
     * <ul>
     *     以下是废弃方案
     *     <li>在此注册更高优先级的 {@link dev.xcolorful.customgun.client.api.event.IRenderHandEvent} 来抢先于 FPM，而不是直接 mixin FPM 相应位置</li>
     *     <li>在此读取配置决定是否启用兼容</li>
     * </ul>
     */
    public static void init() {
        // mixin注入点
    }

    /**
     * @return 是否对第一人称渲染进行兼容，返回 {@code false} 则应不进行兼容
     */
    public static boolean enableFirstPersonRenderCompat() {
        // mixin注入点
        return false;
    }

    /**
     * <ul>
     *     <li>FPM 配置勾选了全局配置 {@code vanillaHandsMode}</li>
     *     <li>FPM 配置里勾选了 Auto Vanilla Hands（{@code autoVanillaHands}），则 FPM 只渲染身体</li>
     *     <li>FPM 配置里勾选了 Disable Items（{@code autoToggleModItems}），则 FPM 完全不接管</li>
     *     <li>任一配置都会使 FPM 不接管手部渲染</li>
     * </ul>
     * @return First-person Model 是否让出手臂渲染
     */
    public static boolean shouldRenderVanillaHand(ResourceLocation itemLocation) {
        // mixin注入点
        return false;
    }
}
