package dev.xcolorful.customgun.core.network.message.handshake;

import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.network.message.IMessage;
import dev.xcolorful.customgun.core.network.ConnectionDiag;
import dev.xcolorful.customgun.core.network.LoginIndexHolder;
import net.minecraft.network.FriendlyByteBuf;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

import java.util.function.Consumer;

public class C2SMessageAcknowledge extends LoginIndexHolder implements IMessage<C2SMessageAcknowledge> {
    public static final Marker ACKNOWLEDGE = MarkerFactory.getMarker("HANDSHAKE_ACKNOWLEDGE");

    public C2SMessageAcknowledge() {
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
    }

    public static C2SMessageAcknowledge decode(FriendlyByteBuf buffer) {
        return new C2SMessageAcknowledge();
    }

    @Override
    public void handle(Consumer<Runnable> handler, NetworkContext context) {
        ConnectionDiag.info(context.connection(), "SERVER_HANDSHAKE_C2S_ACK_RECEIVED", "loginIndex=" + getLoginIndex());
        CustomGun.LOGGER.debug(ACKNOWLEDGE, "Received acknowledgement from client");
        context.setHandled();
    }
}