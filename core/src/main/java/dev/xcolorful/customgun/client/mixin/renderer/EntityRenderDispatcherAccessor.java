package dev.xcolorful.customgun.client.mixin.renderer;

import org.jetbrains.annotations.ApiStatus;

/*
为了跨版本提前知道1.21.4的移植方式，添加此类作为占位符
 */
/**
 * <ul>
 *     <li>第一人称手臂盔甲需要 {@code EquipmentAssetManager} 来复用原版 {@code EquipmentLayerRenderer}</li>
 *     <li>该字段只有 {@code EntityRendererProvider.Context} 能拿到，这里从 dispatcher 取出</li>
 * </ul>
 */
@ApiStatus.AvailableSince("1.21.4")
//@Mixin(EntityRenderDispatcher.class)
public interface EntityRenderDispatcherAccessor {

//    @Accessor("equipmentAssets")
//    EquipmentAssetManager cgc$getEquipmentAssets();
}
