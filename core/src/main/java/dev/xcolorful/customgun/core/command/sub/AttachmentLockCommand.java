package dev.xcolorful.customgun.core.command.sub;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import dev.xcolorful.customgun.core.api.minecraft.command.CommandArgument;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import static dev.xcolorful.customgun.core.command.CommandArg.*;

public class AttachmentLockCommand {

    public static LiteralArgumentBuilder<CommandSourceStack> get() {
        return Commands.literal(ATTACHMENT_LOCK)
                .then(Commands.argument(ENTITY, CommandArgument._entities())
                        .then(Commands.argument(GUN_ATTACHMENT_LOCK, CommandArgument._bool())
                                .executes(AttachmentLockCommand::setAttachmentLock)));
    }

    private static int setAttachmentLock(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var entities = CommandArgument.getEntities(context, ENTITY);
        int cnt = 0;
        boolean locked = CommandArgument.getBool(context, GUN_ATTACHMENT_LOCK);
        for (Entity entity : entities) {
            if (entity instanceof LivingEntity living) {
                ItemStack gunItem = living.getMainHandItem();
                @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
                if (iGun != null) {
                    iGun.setAttachmentLock(gunItem, locked);
                    cnt++;
                }
            }
        }
        return cnt;
    }
}