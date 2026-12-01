package dev.xcolorful.customgun.client.api.entity.shooter;

import dev.xcolorful.customgun.client.resource.assets.display.AttachmentDisplay;
import dev.xcolorful.customgun.core.api.entity.ShootResult;
import dev.xcolorful.customgun.core.api.entity.shooter.ICommonGunOperator;
import net.minecraft.world.item.ItemStack;

public interface IClientGunOperator extends ICommonGunOperator {

    // --------行为动作--------

    /**
     * 客户端爬行
     */
    @Override void cgc$prone(boolean isProne);


    // --------枪械操作--------

    /**
     * 执行客户端切枪逻辑
     */
    void cgc$clientDraw(ItemStack lastItem);
    void cgc$resetDraw();

    /**
     * 客户端切换开火模式
     */
    @Override void cgc$switchFireMode();

    /**
     * 客户端瞄准
     */
    @Override void cgc$aim(boolean isAiming);
    /**
     * 客户端倍镜缩放
     * @param offset {@link AttachmentDisplay#getScopeViewIndex()}偏移量，{@code +1}则切换到下一个
     * @param cycle 是否循环切换
     */
    void cgc$zoom(int offset, boolean cycle);
    /**
     * 客户端瞄具归零
     * @param offset 偏移量，{@code +1}则切换到下一个
     */
    void cgc$zeroing(int offset);

    /**
     * 客户端近战（刺刀）
     */
    @Override void cgc$melee();

    /**
     * 检查玩家能否开火，并执行客户端开火逻辑
     * @return 返回开火的结果
     */
    ShootResult cgc$localShoot();
    /**
     * 执行充能，并判断充能是否足够，不代表能开火
     * <br>
     * 调用频率需严格满足 1 次 / tick
     * @return 是否满足射击所需的充能 (充能进度满/不需要充能)
     */
    boolean cgc$doCharge_isChargeEnough(boolean doShoot);

    /**
     * 客户端手动拉栓(换弹)
     */
    @Override void cgc$bolt();

    /**
     * 客户端换弹
     */
    @Override void cgc$reload();

    /**
     * 客户端装配检查
     * @return 是否能装配 (客户端)
     */
    @Override boolean cgc$canRefit();

    /**
     * 客户端检视
     */
    void cgc$inspect();

    // --------Deprecated--------

    @Deprecated default boolean cgc$chargeShoot(boolean isCharging) {
        return this.cgc$doCharge_isChargeEnough(isCharging);
    }
}