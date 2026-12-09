package dev.xcolorful.customgun.neoforgeclient.event;

import dev.xcolorful.customgun.client.api.event.IMouseScrollingEvent;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.neoforge.event.NeoEvent;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.client.event.InputEvent;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLMouse;

public class NeoMouseScrollingEvent extends NeoEvent implements IMouseScrollingEvent {

    protected InputEvent.MouseScrollingEvent scrollingEvent;

    public NeoMouseScrollingEvent(Event event) {
        super(event);
        if (event instanceof InputEvent.MouseScrollingEvent eventIn) {
            this.scrollingEvent = eventIn;
        } else {
            throw new RuntimeException("Expected MouseScrollingEvent but received: " + event.getClass().getName());
        }
    }
    @Override public EventType getType() {
        return EventType.MOUSE_SCROLLING_EVENT;
    }

    @Override public double getScrollDeltaX() {
        return scrollingEvent.getScrollDeltaX();
    }
    @Override public double getScrollDeltaY() {
        return scrollingEvent.getScrollDeltaY();
    }

    /**
     * [26.4, ) 输入改走 SDL，{@code MouseScrollingEvent} 不再带按键状态，改为直接查询 SDL 的实时按键掩码
     */
    private static boolean isMouseButtonDown(int mask) {
        return (SDLMouse.SDL_GetMouseState(null, null) & mask) != 0;
    }

    @Override public boolean isLeftDown() {
        return isMouseButtonDown(SDLMouse.SDL_BUTTON_LMASK);
    }
    @Override public boolean isMiddleDown() {
        return isMouseButtonDown(SDLMouse.SDL_BUTTON_MMASK);
    }
    @Override public boolean isRightDown() {
        return isMouseButtonDown(SDLMouse.SDL_BUTTON_RMASK);
    }

    @Override public double getMouseX() {
        return scrollingEvent.getMouseX();
    }
    @Override public double getMouseY() {
        return scrollingEvent.getMouseY();
    }

    @Override
    public @Nullable CommandSourceStack createCommandSourceStack(@Nullable CommandSource source) {
        return null;
    }

    @Override public String getTextName() {
        return "NeoMouseScrollingEvent";
    }
    @Override public Component getDisplayName() {
        return Component.literal(getTextName());
    }
}
