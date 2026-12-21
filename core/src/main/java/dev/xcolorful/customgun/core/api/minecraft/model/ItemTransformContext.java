package dev.xcolorful.customgun.core.api.minecraft.model;

import dev.xcolorful.customgun.client.api.minecraft.model._ItemTransform;
import dev.xcolorful.customgun.client.api.minecraft.model._ItemTransforms;
import dev.xcolorful.customgun.core.api.resource.ResourceTag;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * 对应 {@link ItemDisplayContext} 8 个标准显示上下文
 * <ul>
 *     <li>不含 Forge/NeoForge 扩展的模组上下文</li>
 * </ul>
 */
public enum ItemTransformContext implements ResourceTag.ConstantTag {
    THIRD_PERSON_LEFT_HAND(ItemDisplayContext.THIRD_PERSON_LEFT_HAND),
    THIRD_PERSON_RIGHT_HAND(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND),
    FIRST_PERSON_LEFT_HAND(ItemDisplayContext.FIRST_PERSON_LEFT_HAND),
    FIRST_PERSON_RIGHT_HAND(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND),
    HEAD(ItemDisplayContext.HEAD),
    GUI(ItemDisplayContext.GUI),
    GROUND(ItemDisplayContext.GROUND),
    FIXED(ItemDisplayContext.FIXED);

    public final ItemDisplayContext displayContext;
    ItemTransformContext(ItemDisplayContext displayContext) {
        this.displayContext = displayContext;
    }
    @Override public String getTagName() {
        return this.displayContext.getSerializedName();
    }
    @Override public String getConstantName() {
        return this.displayContext.getSerializedName();
    }

    private static final Map<String, ItemTransformContext> TRANSFORM_CONTEXTS = new HashMap<>();

    static {
        for (ItemTransformContext context : values()) {
            TRANSFORM_CONTEXTS.put(context.getTagName(), context);
        }
    }

    public static @Nullable ItemTransformContext fromString(String name) {
        return name != null ? TRANSFORM_CONTEXTS.get(name) : null;
    }

    @Override
    public String toString() {
        return this.getTagName();
    }

    public @Nullable _ItemTransform getTransform(_ItemTransforms pojo) {
        return switch (this) {
            case THIRD_PERSON_LEFT_HAND -> pojo.getThirdPersonLeftHand();
            case THIRD_PERSON_RIGHT_HAND -> pojo.getThirdPersonRightHand();
            case FIRST_PERSON_LEFT_HAND -> pojo.getFirstPersonLeftHand();
            case FIRST_PERSON_RIGHT_HAND -> pojo.getFirstPersonRightHand();
            case HEAD -> pojo.getHead();
            case GUI -> pojo.getGui();
            case GROUND -> pojo.getGround();
            case FIXED -> pojo.getFixed();
        };
    }

    public void setTransform(_ItemTransforms pojo, _ItemTransform transform) {
        switch (this) {
            case THIRD_PERSON_LEFT_HAND -> pojo.setThirdPersonLeftHand(transform);
            case THIRD_PERSON_RIGHT_HAND -> pojo.setThirdPersonRightHand(transform);
            case FIRST_PERSON_LEFT_HAND -> pojo.setFirstPersonLeftHand(transform);
            case FIRST_PERSON_RIGHT_HAND -> pojo.setFirstPersonRightHand(transform);
            case HEAD -> pojo.setHead(transform);
            case GUI -> pojo.setGui(transform);
            case GROUND -> pojo.setGround(transform);
            case FIXED -> pojo.setFixed(transform);
        }
    }
}
