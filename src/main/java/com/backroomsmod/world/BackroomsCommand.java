package com.backroomsmod.world;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;

/** /backrooms enter | leave | goto <level> — testing shortcuts (needs cheats / op). */
public final class BackroomsCommand {
    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<ServerCommandSource> go = CommandManager.literal("goto");
            for (BackroomsLevel level : BackroomsLevel.values()) {
                go.then(CommandManager.literal(level.id).executes(ctx -> {
                    LevelTransitions.arrive(ctx.getSource().getPlayerOrThrow(), level);
                    return 1;
                }));
            }
            dispatcher.register(CommandManager.literal("backrooms")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("enter").executes(ctx -> {
                        Noclip.sendToLevel0(ctx.getSource().getPlayerOrThrow());
                        return 1;
                    }))
                    .then(CommandManager.literal("leave").executes(ctx -> {
                        LevelTransitions.escape(ctx.getSource().getPlayerOrThrow());
                        return 1;
                    }))
                    .then(go));
        });
    }

    private BackroomsCommand() {}
}
