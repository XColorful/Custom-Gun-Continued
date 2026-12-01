package dev.xcolorful.customgun.core.api.entity.shooter;

import dev.xcolorful.customgun.core.api.entity.ShootResult;
import dev.xcolorful.customgun.core.developer.PlannedRefactor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;

import java.util.function.Supplier;

public interface IGunOperator extends ICommonGunOperator {

    // --------行为动作--------

    /**
     * 应用趴下 (服务端)
     */
    @Override void cgc$prone(boolean isProne);

    // --------枪械操作--------

    /**
     * 切枪逻辑 (服务端)
     */
    void cgc$draw(Supplier<ItemStack> itemStackSupplier);

    /**
     * 切换开火模式 (服务端)
     */
    @Override void cgc$switchFireMode();

    /**
     * 应用瞄准 (服务端)
     */
    @Override void cgc$aim(boolean isAiming);
    /**
     * 倍镜缩放 (服务端)
     * @param fromScopeViewIndex 客户端本地数据，可能是垃圾信息或非法数据
     * @param toScopeViewIndex 客户端本地期望的合法数据，目前服务端暂无校验方式 ({@link PlannedRefactor#MOVE_SCOPE_VIEW_INDEX_TO_CORE})
     */
    void cgc$zoom(int fromScopeViewIndex, int toScopeViewIndex);
    /**
     * 瞄具归零 (服务端)
     * @param fromScopeZeroingIndex 客户端本地数据，可能是垃圾信息或非法数据
     * @param toScopeZeroingIndex 客户端本地期望的合法数据，目前服务端暂无校验方式 ({@link PlannedRefactor#SCOPE_ZEROING_DATA)
     */
    void cgc$zeroing(int fromScopeZeroingIndex, int toScopeZeroingIndex);

    /**
     * 刺刀/近战 (服务端)
     */
    @Override void cgc$melee();
    @ApiStatus.Internal long cgc$_getMeleeCooldownMs(long currentTimeMillis);

    /**
     * 从实体的位置，向指定的方向开枪
     * @param pitch 开火方向的俯仰角 (xRot)
     * @param yaw   开火方向的偏航角 (yRot)
     * @param clientFromBaseToCurrentTimeMs 计算冷却的时候使用的时间戳，为偏移时间戳（相对于 base timestamp 的时间戳）
     * @return 本次射击的结果
     */
    ShootResult cgc$shoot(Supplier<Float> pitch, Supplier<Float> yaw, long clientFromBaseToCurrentTimeMs, float chargeProgress);

    /**
     * 拉栓 (服务端)
     */
    @Override void cgc$bolt();

    /**
     * 换弹 (服务端)
     */
    @Override void cgc$reload();
    /**
     * 取消换弹 (服务端)
     */
    void cgc$cancelReload();

    /**
     * @return 是否能装配 (服务端)
     */
    @Override boolean cgc$canRefit();

    // --------Deprecated--------

    @Deprecated default ShootResult cgc$shoot(Supplier<Float> pitch, Supplier<Float> yaw, long fromBaseToCurrentTimeMs) {
        return this.cgc$shoot(pitch, yaw, fromBaseToCurrentTimeMs, 0.0f);
    }
    @Deprecated ShootResult cgc$shoot(Supplier<Float> pitch, Supplier<Float> yaw);
}
