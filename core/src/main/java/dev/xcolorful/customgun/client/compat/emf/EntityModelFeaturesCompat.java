package dev.xcolorful.customgun.client.compat.emf;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.compat.ClientModCompat;

import java.lang.reflect.Method;
import java.util.function.Function;

/**
 * (黑魔法)
 * <ul>
 *     <li>反射访问第三方公开 API，避免引入编译期依赖</li>
 *     <li>利用泛型擦除绕过编译期泛型约束</li>
 *     <li>利用 Lambda 的参数无关性适配第三方函数接口</li>
 *     <li>通过运行时动态注册监听器注入行为</li>
 *     <li>走 {@code EMFAnimationApi#registerPauseCondition}：EMF 3.0.x（1.20.2）与 3.3.x（1.20.1）都有，
 *         而 3.3.x 内部的 {@code EMFAnimationPauseHandler} 3.0.x 并不存在</li>
 *     <li>注册失败只记录日志并停用兼容，不能让异常打断客户端初始化</li>
 * </ul>
 */
public class EntityModelFeaturesCompat {

    public static final String MOD_ID = "entity_model_features";

    private static final String API_CLASS = "traben.entity_model_features.EMFAnimationApi";
    private static final String REGISTER_PAUSE_CONDITION = "registerPauseCondition";

    private static boolean available = false;
    private static boolean renderingFirstPersonArm = false;

    public static void init() {
        if (available) return;
        if (!CustomGun.getMcRegistry().isModLoaded(MOD_ID)) return;

        try {
            Class<?> api = Class.forName(API_CLASS);
            Method registerPauseCondition = api.getMethod(REGISTER_PAUSE_CONDITION, Function.class);
            // 泛型擦除：EMF 声明的是 Function<EMFEntity, Boolean>，与 Function<Object, Boolean> 运行时原始类型相同
            Function<Object, Boolean> condition = entity -> renderingFirstPersonArm;
            registerPauseCondition.invoke(null, condition);
            available = true;
            ClientModCompat.onBuiltinCompatLoaded(EntityModelFeaturesCompat.MOD_ID);
        } catch (ReflectiveOperationException | LinkageError e) {
            CustomGun.LOGGER.error("Failed to initialize Entity Model Features compatibility, first-person arm animation pause disabled", e);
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
