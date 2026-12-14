package com.example.repair;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * /repair hand : fully repairs the item in your main hand.
 * /repair all  : fully repairs every damaged item in your inventory (hotbar, armor, offhand too).
 * SINGLEPLAYER ONLY, and needs cheats enabled.
 */
public class RepairMod implements ModInitializer {

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
            dispatcher.register(Commands.literal("repair")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("hand").executes(ctx -> repairHand(ctx.getSource())))
                .then(Commands.literal("all").executes(ctx -> repairAll(ctx.getSource())))));
    }

    private static boolean blocked(CommandSourceStack source) {
        if (source.getServer().isDedicatedServer()) {
            source.sendFailure(Component.literal("/repair only works in singleplayer."));
            return true;
        }
        return false;
    }

    private static int repairHand(CommandSourceStack source) throws CommandSyntaxException {
        if (blocked(source)) return 0;
        ServerPlayer player = source.getPlayerOrException();
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            source.sendFailure(Component.literal("You aren't holding anything."));
            return 0;
        }
        if (!held.isDamaged()) {
            source.sendFailure(Component.literal("That item doesn't need repairing."));
            return 0;
        }
        held.setDamageValue(0);
        source.sendSystemMessage(Component.literal("Repaired ").append(held.getHoverName()).append(Component.literal(".")));
        return Command.SINGLE_SUCCESS;
    }

    private static int repairAll(CommandSourceStack source) throws CommandSyntaxException {
        if (blocked(source)) return 0;
        ServerPlayer player = source.getPlayerOrException();
        Inventory inv = player.getInventory();
        int repaired = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.isDamaged()) {
                stack.setDamageValue(0);
                repaired++;
            }
        }
        if (repaired == 0) {
            source.sendFailure(Component.literal("Nothing in your inventory needs repairing."));
            return 0;
        }
        source.sendSystemMessage(Component.literal("Repaired " + repaired + (repaired == 1 ? " item." : " items.")));
        return Command.SINGLE_SUCCESS;
    }
}
