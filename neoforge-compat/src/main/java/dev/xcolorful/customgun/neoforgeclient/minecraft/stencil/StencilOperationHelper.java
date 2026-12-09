package dev.xcolorful.customgun.neoforgeclient.minecraft.stencil;

import com.mojang.renderpearl.api.pipeline.StencilTest;
import dev.xcolorful.customgun.client.api.minecraft.stencil.StencilOperation;

public class StencilOperationHelper {

    public static StencilOperation convert(StencilTest.Op stencilOperation) {
        return switch (stencilOperation) {
            case KEEP -> StencilOperation.KEEP;
            case ZERO -> StencilOperation.ZERO;
            case REPLACE -> StencilOperation.REPLACE;
            case INCREMENT_CLAMP, INCREMENT_WRAP -> StencilOperation.INCR;
            case DECREEMENT_CLAMP, DECREMENT_WRAP -> StencilOperation.DECR;
            case INVERT -> StencilOperation.INVERT;
        };
    }

    public static StencilTest.Op convert(StencilOperation stencilOperation) {
        return switch (stencilOperation) {
            case ZERO -> StencilTest.Op.ZERO;
            case INVERT -> StencilTest.Op.INVERT;
            case KEEP -> StencilTest.Op.KEEP;
            case REPLACE -> StencilTest.Op.REPLACE;
            case INCR -> StencilTest.Op.INCREMENT_CLAMP;
            case DECR -> StencilTest.Op.DECREEMENT_CLAMP;
        };
    }
}
