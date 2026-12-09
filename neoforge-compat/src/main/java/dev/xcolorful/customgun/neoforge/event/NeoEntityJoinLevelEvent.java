package dev.xcolorful.customgun.neoforge.event;

import dev.xcolorful.customgun.core.api.common.McLogicalSide;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEntityJoinLevelEvent;
import dev.xcolorful.customgun.core.api.minecraft.command.CommandLevel;
import dev.xcolorful.customgun.core.util.CommandUtils;
import dev.xcolorful.customgun.neoforge.CustomGunNeoforge;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class NeoEntityJoinLevelEvent extends NeoEvent implements IEntityJoinLevelEvent {

    protected EntityJoinLevelEvent entityJoinLevelEvent;

    public NeoEntityJoinLevelEvent(Event event) {
        super(event);
        if (event instanceof EntityJoinLevelEvent eventIn) {
            this.entityJoinLevelEvent = eventIn;
        } else {
            throw new RuntimeException("Expected EntityJoinLevelEvent but received: " + event.getClass().getName());
        }
    }
    @Override public EventType getType() {
        return EventType.ENTITY_JOIN_LEVEL_EVENT;
    }

    @Override
    public McLogicalSide getLogicalSide() {
        return CustomGunNeoforge.sideExecutor.getLogicalSide();
    }

    @Override
    public Entity getEntity() {
        return entityJoinLevelEvent.getEntity();
    }

    @Override
    public Level getLevel() {
        return entityJoinLevelEvent.getLevel();
    }

    @Override
    public boolean isLoadedFromDisk() {
        return entityJoinLevelEvent.loadedFromDisk();
    }

    @Override
    public @Nullable CommandSourceStack createCommandSourceStack(@Nullable CommandSource source) {
        @NotNull Entity entity = this.getEntity();
        Level level = this.getLevel();
        if (level != null && level.isClientSide()) return null;
        return CommandUtils.sourceStack(
                source != null ? source : CommandSource.NULL,
                entity.position(),
                entity.getRotationVector(),
                (ServerLevel) level,
                CommandLevel.permission(4),
                this.getTextName(),
                this.getDisplayName(),
                level.getServer(),
                entity
        );
    }

    @Override public String getTextName() {
        return this.getEntity().getName().getString();
    }
    @Override public Component getDisplayName() {
        return this.getEntity().getDisplayName();
    }
}