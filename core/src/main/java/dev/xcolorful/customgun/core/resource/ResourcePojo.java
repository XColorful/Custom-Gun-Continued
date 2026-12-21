package dev.xcolorful.customgun.core.resource;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dev.xcolorful.customgun.core.developer.PlannedRefactor;
import dev.xcolorful.customgun.core.resource.instance.PojoInstance;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * 只读 Pojo，允许多个目标共享
 * <ul>
 *     <li>{@link PojoInstance}需要对允许修改的值单独复制一份cache</li>
 *     <li>在 {@link #validate()} 前全接口无任何保证</li>
 *     <li>字段 getter 无 {@link Nullable} 则表示在 {@link #isValid()} 时非空</li>
 *     <li>字段 setter 参数不加 {@link Nullable}</li>
 * </ul>
 */
public abstract class ResourcePojo<T extends ResourcePojo<T>> {

    private transient boolean validated = false;
    private transient boolean valid = false;

    public ResourcePojo() {
    }

    public final void validate() {
        this.validatePojo();
        this.validated = true;
    }

    /**
     * 流式反序列化
     * <ul>
     *     <li>解析错误则抛异常（在资源包读取阶段），日志可见行数列数</li>
     *     <li>除非个别 pojo 开头允许多种解析方式，否则统一写法（{@link dev.xcolorful.customgun.core.resource.data.data.GunData} 包含了大多数情况的示例）</li>
     *     <li>如包含缓存值，则缓存计算函数需紧跟在此函数后，以防找不到</li>
     * </ul>
     */
    protected abstract T fromJsonReader(JsonReader reader) throws IOException;

    /**
     * @return 是否已消费 next value
     */
    protected boolean readCustomKey(JsonReader reader, String key) throws IOException {
        reader.skipValue();
        return true;
    }

    /**
     * 流式序列化
     */
    public abstract void toJson(JsonWriter writer) throws IOException;

    /**
     * 写入扩展 value
     */
    protected void writeCustomValue(JsonWriter writer) {
    }

    /**
     * 子类需满足 {@link ResourcePojo#isValid} 的要求
     * <ul>
     *     <li>优化规范：Null检查用{@code |}每4-5个分一组，压缩分支预测开销并吃满单核ALU宽度</li>
     *     <li>递归valid需连续调用以引导JIT内联，状态聚合用{@code &}每3-4个分一组以消除数据依赖</li>
     * </ul>
     * 预期是面对全数据合法的情况，否则短路{@code ||}可能更快
     * <ul>
     *     <li>所有子类实现均按照相同模板复制，仅对于各组 {@code boolean} 变量改用新的换行写法，参考 {@link dev.xcolorful.customgun.client.api.minecraft.model._ItemTransforms}</li>
     * </ul>
     */
    protected abstract void validatePojo();

    /**
     * 将{@code this}复制到{@code pojo}
     * @param pojo new {@link T}
     * @return 输入的 pojo
     */
    protected abstract T copyTo(final T pojo);

    /**
     * (由最终{@link T}类型实现该方法) 对 {@code this} 深拷贝
     * @return 不影响 {@code this} pojo 的拷贝
     */
    public abstract T copy();

    // --------Getter & Setter--------

    public final boolean isValidated() {
        return validated;
    }

    /**
     * 若为 true, 则可能返回 null 的 getter/setter 都需要加装饰器显式声明
     * 不覆盖 validatePojo 后被手动设置为 null 的场景, 应由修改方重新 validatePojo
     */
    public final boolean isValid() {
        return valid;
    }
    protected final void setValid(boolean valid) {
        this.valid = valid;
    }

    // --------Special--------

    // --------Back compatibility--------

    public static boolean ENABLE_BACK_COMPATIBILITY = PlannedRefactor.ENABLE_BACK_COMPATIBILITY;

    /**
     * 尝试填补非 @Nullable 字段，不包含完全的矫正
     * <p>
     * 全部new而不复用单例
     * @return Pojo自身，方便使用 this.foo == null ? new Foo().applyBackCompatibility() : this.foo
     */
    @SuppressWarnings("unchecked")
    public T applyBackCompatibility() {
        return (T) this;
    }
}
