package dev.xcolorful.customgun.client.renderer.shooter;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.config.RenderConfig;
import dev.xcolorful.customgun.client.resource.assets.display.GunDisplay;
import dev.xcolorful.customgun.client.resource.assets.display.gun._SurroundDisplay;
import dev.xcolorful.customgun.client.resource.instance.assets.GunDisplayInstance;
import dev.xcolorful.customgun.client.util.ClientRenderHelper;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.util.InventoryUtils;
import dev.xcolorful.customgun.core.util.MathUtil;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

public class HumanoidOffhandRender {

    public static
    <S extends ArmedEntityRenderState>
    void renderGun(S renderState,
                   PoseStack matrixStack,
                   SubmitNodeCollector submitNodeCollector,
                   int lightCoords,
                   LivingEntity entity) {
        if (RenderConfig.HIDE_SURROUNDING_GUN.get()) return;
        renderOffhandGun(renderState, matrixStack, submitNodeCollector, lightCoords, entity);
        renderHotbarGun(renderState, matrixStack, submitNodeCollector, lightCoords, entity);
    }

    private static
    <S extends ArmedEntityRenderState>
    void renderOffhandGun(S renderState,
                          PoseStack matrixStack,
                          SubmitNodeCollector submitNodeCollector,
                          int lightCoords,
                          LivingEntity entity) {
        ItemStack gunItem = entity.getOffhandItem();
        if (gunItem.isEmpty()) return;
        
        @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
        if (iGun == null) return;
        
        @Nullable GunDisplayInstance gunDisplayInstance = ClientResourceApi.getGunDisplayInstance(gunItem);
        if (gunDisplayInstance == null) return;

        GunDisplay gunDisplay = gunDisplayInstance.getPojo();
        _SurroundDisplay surroundDisplay = gunDisplay.getSurroundDisplayByOffhand();
        _renderGunItem(renderState, matrixStack, submitNodeCollector, lightCoords, entity, gunItem, surroundDisplay);
    }

    private static
    <S extends ArmedEntityRenderState>
    void renderHotbarGun(S renderState,
                         PoseStack matrixStack,
                         SubmitNodeCollector submitNodeCollector,
                         int lightCoords,
                         LivingEntity entity) {
        if (!(entity instanceof Player player)) return;

        Inventory inventory = player.getInventory();
        int selected = InventoryUtils.getSelectedSlot(inventory);
        for (int i = 0; i < 9; i++) {
            if (i == selected) continue;

            ItemStack gunItem = inventory.getItem(i);
            if (gunItem.isEmpty()) continue;

            @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
            if (iGun == null) continue;

            @Nullable GunDisplayInstance gunDisplayInstance = ClientResourceApi.getGunDisplayInstance(gunItem);
            if (gunDisplayInstance == null) continue;

            @Nullable Int2ObjectArrayMap<_SurroundDisplay> surroundDisplayList = gunDisplayInstance.getSurroundDisplayByHotbar();
            if (surroundDisplayList == null || surroundDisplayList.isEmpty()) continue;

            if (!surroundDisplayList.containsKey(i)) continue;

            _SurroundDisplay surroundDisplay = surroundDisplayList.get(i);
            _renderGunItem(renderState, matrixStack, submitNodeCollector, lightCoords, entity, gunItem, surroundDisplay);
        }
    }
    
    private static
    <S extends ArmedEntityRenderState>
    void _renderGunItem(S renderState,
                        PoseStack matrixStack,
                        SubmitNodeCollector submitNodeCollector,
                        int lightCoords,
                        LivingEntity entity,
                        ItemStack gunItem,
                        _SurroundDisplay surroundDisplay) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && entity.equals(mc.player) && mc.options.getCameraType().isFirstPerson()) {
            // 第一人称不渲染自身背后枪械
            return;
        }

        float[] pos = surroundDisplay.getPos();
        float[] rotate = surroundDisplay.getRotate();
        float[] scale = surroundDisplay.getScale();

        matrixStack.pushPose(); {
            matrixStack.translate(-pos[0] / 16f, 1.5 - pos[1] / 16f, pos[2] / 16f);
            matrixStack.scale(-scale[0], -scale[1], scale[2]);
            Quaternionf rotation = new Quaternionf();
            MathUtil.Quaternion.set(rotation, (float) Math.toRadians(rotate[0]), (float) Math.toRadians(rotate[1]), (float) Math.toRadians(rotate[2]));
            ClientRenderHelper.rotate(matrixStack, rotation);

            // [1.20.1, 1.21.10)
//            ItemRenderer renderer = mc.getItemRenderer();
//            renderer.renderStatic(gunItem, ItemDisplayContext.FIXED, lightCoords, OverlayTexture.NO_OVERLAY, matrixStack, buffer, entity.level(), entity.getId());

            // [1.21.10, )
            // 原版删除了 ItemRenderer#renderStatic，改为 ItemModelResolver + ItemStackRenderState#submit
            // xiao.battleroyale.client.renderer.block.LootContainerRenderer#renderItems的ItemDisplayContext.GROUND是用来模拟掉在地上的物品的
            // 上下文仍继续用 FIXED：包围显示的 pos/rotate/scale 是按展示框定位组的姿态编排的
            ItemModelResolver itemModelResolver = mc.getItemModelResolver();
            ItemStackRenderState itemStackRenderState = new ItemStackRenderState();
            itemModelResolver.updateForTopItem(itemStackRenderState,
                    gunItem,
                    ItemDisplayContext.FIXED,
                    entity.level(),
                    null,
                    0); // 这应该不需要随机种子
            itemStackRenderState.submit(matrixStack, submitNodeCollector, renderState.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        }
        matrixStack.popPose();
    }
}
