package dev.xcolorful.customgun.core.command.sub;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.xcolorful.customgun.core.api.item.IGun;
import dev.xcolorful.customgun.core.api.item.gun.IGunGetter;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import static dev.xcolorful.customgun.core.command.CommandArg.*;

public class HideTooltipPartCommand {

    public static LiteralArgumentBuilder<CommandSourceStack> get() {
        return Commands.literal(HIDE_TOOLTIP_PART)
                .then(Commands.argument(ENTITY, EntityArgument.entities())
                        .then(Commands.argument(MASK, IntegerArgument.integer(0))
                                .executes(HideTooltipPartCommand::setHide)));
    }

    private static int setHide(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var entities = EntityArgument.getEntities(context, ENTITY);
        int cnt = 0;
        int mask = IntegerArgument.getInteger(context, MASK);
        for (Entity entity : entities) {
            if (entity instanceof LivingEntity living) {
                ItemStack gunItem = living.getMainHandItem();
                @Nullable IGun iGun = IGunGetter.fromItemStack(gunItem);
                if (iGun != null) {
                    iGun.setTooltipMask(gunItem, mask);
                    cnt++;
                }
            }
        }
        return cnt;
    }
}