package com.arbcraft.exiledminers.events;

import com.arbcraft.exiledminers.ArbCraftExiledMiners;
import com.arbcraft.exiledminers.data.LevelData;
import com.arbcraft.exiledminers.data.LevelProgress;
import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = ArbCraftExiledMiners.MODID)
public class LevelEvents {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (player.isCreative() || player.isSpectator()) return;

        BlockState state = event.getState();
        if (state.getBlock() instanceof GameMasterBlock && !player.canUseGameMasterBlocks()) return;
        if (player.blockActionRestricted(level, event.getPos(), player.gameMode.getGameModeForPlayer())) return;
        float hardness = state.getDestroySpeed(level, event.getPos());

        // 0 durability blocks (grass, flowers, torches...) and unbreakables (-1) give nothing.
        if (hardness <= 0f) return;

        // XP scales with block hardness, minimum 1. (stone = 2, obsidian = 50, dirt = 1)
        int xp = Math.max(1, Math.round(hardness));

        LevelData data = LevelData.get(level);
        int gained = data.addXp(player.getUUID(), xp);
        LevelData.Entry progress = data.getEntry(player.getUUID());
        player.setData(LevelProgress.PROGRESS.get(), progress);

        if (gained > 0) {
            player.sendSystemMessage(Component.translatable("arbcraftexiledminers.level.up", progress.level()));
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        syncProgress(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        syncProgress(event.getEntity());
    }

    private static void syncProgress(Player playerEntity) {
        if (playerEntity instanceof ServerPlayer player) {
            LevelData.Entry progress = LevelData.get(player.serverLevel()).getEntry(player.getUUID());
            player.setData(LevelProgress.PROGRESS.get(), progress);
        }
    }

    /** /level  -> shows your level and progress. */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("level").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            LevelData data = LevelData.get(p.serverLevel());
            LevelData.Entry progress = data.getEntry(p.getUUID());
            ctx.getSource().sendSuccess(() -> Component.translatable("arbcraftexiledminers.level.status",
                    progress.level(), progress.xp(), LevelData.xpForNext(progress.level())), false);
            return Command.SINGLE_SUCCESS;
        }));
    }
}
