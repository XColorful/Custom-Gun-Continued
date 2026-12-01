package dev.xcolorful.customgun.core.network.message.shooter;

import dev.xcolorful.customgun.core.api.entity.shooter.ILivingShooterGetter;
import dev.xcolorful.customgun.core.api.network.MessageDirection;
import dev.xcolorful.customgun.core.api.network.message.IMessage;
import dev.xcolorful.customgun.core.developer.PlannedRefactor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Consumer;

/**
 * 可能会改成在服务端算归零矫正
 * 目前只是用于写NBT，防止客户端写入被服务端更新给覆盖掉
 * @param fromScopeZeroingIndex 客户端本地数据，可能是垃圾信息或非法数据
 * @param toScopeZeroingIndex 客户端本地期望的合法数据，目前服务端暂无校验方式 ({@link PlannedRefactor#SCOPE_ZEROING_DATA)
 */
public record C2SMessageShooterZeroing(int fromScopeZeroingIndex, int toScopeZeroingIndex)
        implements IMessage<C2SMessageShooterZeroing> {

    @Override
    public void encode(FriendlyByteBuf buffer) {
        var message = this;
        buffer.writeInt(fromScopeZeroingIndex);
        buffer.writeInt(toScopeZeroingIndex);
    }

    public static C2SMessageShooterZeroing decode(FriendlyByteBuf buffer) {
        return new C2SMessageShooterZeroing(buffer.readInt(), buffer.readInt());
    }

    @Override
    public void handle(Consumer<Runnable> handler, NetworkContext context) {
        var message = this;
        if (context.direction() == MessageDirection.CLIENT_TO_SERVER) {
            handler.accept(() -> {
                if (!(context.sender() instanceof ServerPlayer player)) {
                    return;
                }

                ILivingShooterGetter.cgc$fromLivingEntity(player).cgc$zeroing(message.fromScopeZeroingIndex, message.toScopeZeroingIndex);
            });
        }
    }
}
