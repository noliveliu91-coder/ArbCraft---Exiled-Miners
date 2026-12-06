package com.arbcraft.exiledminers.events;

import com.arbcraft.exiledminers.data.LevelData;
import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

// Replace "examplemod" with your mod id (the MODID constant in your main class).
@EventBusSubscriber(modid = "examplemod")
public class LevelEvents {

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (player.isCreative()) return; // remove this line if you want creative to level too

        BlockState state = event.getState();
        float hardness = state.getDestroySpeed(level, event.getPos());

        // 0 durability blocks (grass, flowers, torches...) and unbreakables (-1) give nothing.
        if (hardness <= 0f) return;

        // XP scales with block hardness, minimum 1. (stone = 2, obsidian = 50, dirt = 1)
        int xp = Math.max(1, Math.round(hardness));

        LevelData data = LevelData.get(level);
        int gained = data.addXp(player.getUUID(), xp);
        LevelData.Entry e = data.getEntry(player.getUUID());

        if (gained > 0) {
            player.sendSystemMessage(Component.literal("Level up! You are now level " + e.level + "."));
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        player.displayClientMessage(Component.literal(
                "Mining Lv " + e.level + "  " + e.xp + "/" + LevelData.xpForNext(e.level) + " XP"), true);
    }

    /** /level  -> shows your level and progress. */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("level").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            LevelData data = LevelData.get(p.serverLevel());
            LevelData.Entry e = data.getEntry(p.getUUID());
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "Level " + e.level + " (" + e.xp + "/" + LevelData.xpForNext(e.level) + " XP)"), false);
            return Command.SINGLE_SUCCESS;
        }));
    }
}