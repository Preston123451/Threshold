package com.backroomsmod.world;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;

/** /backrooms enter | leave — testing shortcuts (needs cheats / op). */
public final class BackroomsCommand {
    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("backrooms")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(CommandManager.literal("enter").executes(ctx -> {
                            Noclip.sendToLevel0(ctx.getSource().getPlayerOrThrow());
                            return 1;
                        }))
                        .then(CommandManager.literal("leave").executes(ctx -> {
                            Noclip.sendHome(ctx.getSource().getPlayerOrThrow());
                            ctx.getSource().sendFeedback(() -> Text.translatable("message.backrooms.leave"), false);
                            return 1;
                        }))));
    }

    private BackroomsCommand() {}
}
