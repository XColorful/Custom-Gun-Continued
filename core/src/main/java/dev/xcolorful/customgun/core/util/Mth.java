package dev.xcolorful.customgun.core.util;

/**
 * 可用于兼容旧代码
 * <ul>
 *     <li>26.4 起删掉了 {@code net.minecraft.util.Mth} 部分函数</li>
 *     <li>这个类用于保持原代码写法不变，只修改 {@code import}</li>
 *     <li>Agent 如果全局搜 {@code Mth} 就能搜到这个位置</li>
 *     <li>该接口不会移除，但推荐直接写接口里的调用</li>
 * </ul>
 */
public class Mth {

    public static final float HALF_PI = net.minecraft.util.Mth.HALF_PI;
    public static final float DEG_TO_RAD = net.minecraft.util.Mth.DEG_TO_RAD;

    /**
     * <ul>
     *     <li>26.4 源码已不再提供 {@code net.minecraft.util.Mth#clamp}</li>
     *     <li>对应写法是 {@code Math.clamp}（JDK 21）</li>
     *     <li>[1.20.1, 1.21.1) 按相同语义实现以兼容 Java 17</li>
     * </ul>
     */
    public static int clamp(int value, int min, int max) {
        // [1.20.1, 26.4)
        return net.minecraft.util.Mth.clamp(value, min, max);

        // [26.4, )
//        return Math.clamp(value, min, max);
    }

    /**
     * <ul>
     *     <li>26.4 源码已不再提供 {@code net.minecraft.util.Mth#clamp}</li>
     *     <li>对应写法是 {@code Math.clamp}（JDK 21）</li>
     *     <li>[1.20.1, 1.21.1) 按相同语义实现以兼容 Java 17</li>
     * </ul>
     */
    public static float clamp(float value, float min, float max) {
        // [1.20.1, 26.4)
        return net.minecraft.util.Mth.clamp(value, min, max);

        // [26.4, )
//        return Math.clamp(value, min, max);
    }

    /**
     * <ul>
     *     <li>26.4 源码已不再提供 {@code net.minecraft.util.Mth#clamp}</li>
     *     <li>对应写法是 {@code Math.clamp}（JDK 21）</li>
     *     <li>[1.20.1, 1.21.1) 按相同语义实现以兼容 Java 17</li>
     * </ul>
     */
    public static double clamp(double value, double min, double max) {
        // [1.20.1, 26.4)
        return net.minecraft.util.Mth.clamp(value, min, max);

        // [26.4, )
//        return Math.clamp(value, min, max);
    }

    public static float sin(float i) {
        return net.minecraft.util.Mth.sin(i);
    }
    public static float sin(double i) {
        // [1.20.1, 1.21.11)
//        return net.minecraft.util.Mth.sin((float) i);

        // [1.21.11, )
        return net.minecraft.util.Mth.sin(i);
    }

    public static float cos(float i) {
        return net.minecraft.util.Mth.cos(i);
    }
    public static float cos(double i) {
        // [1.20.1, 1.21.11)
//        return net.minecraft.util.Mth.cos((float) i);

        // [1.21.11, )
        return net.minecraft.util.Mth.cos(i);
    }

    public static float sqrt(float x) {
        return net.minecraft.util.Mth.sqrt(x);
    }

    public static int floor(float v) {
        return net.minecraft.util.Mth.floor(v);
    }
    public static int floor(double v) {
        return net.minecraft.util.Mth.floor(v);
    }

    public static double frac(double num) {
        return net.minecraft.util.Mth.frac(num);
    }

    public static float lerp(float alpha1, float p0, float p1) {
        return net.minecraft.util.Mth.lerp(alpha1, p0, p1);
    }
    public static double lerp(double alpha1, double p0, double p1) {
        return net.minecraft.util.Mth.lerp(alpha1, p0, p1);
    }

    public static int sign(double number) {
        return net.minecraft.util.Mth.sign(number);
    }

    public static float wrapDegrees(float angle) {
        return net.minecraft.util.Mth.wrapDegrees(angle);
    }

    public static double atan2(double y, double x) {
        return net.minecraft.util.Mth.atan2(y, x);
    }

    public static double fastInvSqrt(double x) {
        return net.minecraft.util.Mth.fastInvSqrt(x);
    }
}
