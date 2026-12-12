package dev.xcolorful.customgun.client.compat.emf;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.compat.ClientModCompat;

import java.lang.reflect.Field;
import java.util.List;
import java.util.function.Function;

/**
 * (黑魔法)
 * <ul>
 *     <li>反射访问第三方内部实现，避免引入编译期依赖</li>
 *     <li>利用泛型擦除绕过编译期泛型约束</li>
 *     <li>利用 Lambda 的参数无关性适配第三方函数接口</li>
 *     <li>通过运行时动态注册监听器注入行为</li>
 * </ul>
 */
public class EntityModelFeaturesCompat {

    public static final String MOD_ID = "entity_model_features";

    private static final String PAUSE_HANDLER_CLASS = "traben.entity_model_features.utils.EMFAnimationPauseHandler";
    private static final String PAUSE_LISTENERS_FIELD = "pauseListeners";

    private static boolean available = false;
    private static boolean renderingFirstPersonArm = false;

    public static void init() {
        if (available) return;
        if (!CustomGun.getMcRegistry().isModLoaded(MOD_ID)) return;

        try {
            Class<?> pauseHandler = Class.forName(PAUSE_HANDLER_CLASS);
            Field pauseListeners = pauseHandler.getField(PAUSE_LISTENERS_FIELD);
            @SuppressWarnings("unchecked") // 泛型擦除：List<Function<EMFEntity, Boolean>> 与 Function<Object, Boolean> 运行时具有相同的原始类型
            List<Function<Object, Boolean>> listeners = (List<Function<Object, Boolean>>) pauseListeners.get(null);
            listeners.add(entity -> renderingFirstPersonArm);
            available = true;
            ClientModCompat.onBuiltinCompatLoaded(EntityModelFeaturesCompat.MOD_ID);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to initialize Entity Model Features compatibility", e);
        }
    }

    /**
     * EMF 已加载且暂停监听注册成功；未加载时调用方零开销
     */
    public static boolean isAvailable() {
        return available;
    }

    /**
     * 必须在第一人称手臂 render 之前调用，与 {@link #endFirstPersonArmRender()} 成对使用
     * <ul>
     *     <li>EMF 的 {@code EMFModelPartWithState#render} 在每次绘制部件前都会执行 {@code EMFModelPartRoot#animate()}</li>
     *     <li>这会把 CGC 在第一人称手臂上{@code resetPose()} 清零的姿态按 CEM 动画重新写回</li>
     *     <li>这里借用 EMF 的暂停监听表：只在 CGC 渲染第一人称手臂期间让动画暂停，使清零后的姿态真正生效</li>
     *     <li>非枪物品仍走原版 {@code renderHand}，不受影响</li>
     *     <li>不引入 EMF 的编译期依赖：反射只发生在 {@link #init()}</li>
     *     <li>运行时是 EMF 对普通 {@link Function} 的接口调用 + 一次布尔读取</li>
     * </ul>
     */
    public static void beginFirstPersonArmRender() {
        if (available) renderingFirstPersonArm = true;
    }

    public static void endFirstPersonArmRender() {
        if (available) renderingFirstPersonArm = false;
    }
}
