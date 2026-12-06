package com.arbcraft.exiledminers;

import com.arbcraft.exiledminers.data.LevelData;
import com.arbcraft.exiledminers.data.LevelProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = ArbCraftExiledMiners.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = ArbCraftExiledMiners.MODID, value = Dist.CLIENT)
public class ArbCraftExiledMinersClient {
    private static final ModConfigSpec.Builder CLIENT_CONFIG = new ModConfigSpec.Builder();
    private static final ModConfigSpec.BooleanValue SHOW_MINING_HUD = CLIENT_CONFIG
            .comment("Show the mining level and XP progress on the HUD.")
            .define("showMiningHud", true);
    private static final ModConfigSpec CLIENT_SPEC = CLIENT_CONFIG.build();

    public ArbCraftExiledMinersClient(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        // Some client setup code
        ArbCraftExiledMiners.LOGGER.info("HELLO FROM CLIENT SETUP");
        ArbCraftExiledMiners.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }

    @SubscribeEvent
    static void registerHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(ArbCraftExiledMiners.MODID, "mining_level"),
                (graphics, deltaTracker) -> renderMiningHud(graphics));
    }

    private static void renderMiningHud(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || minecraft.options.hideGui
                || minecraft.getDebugOverlay().showDebugScreen() || !SHOW_MINING_HUD.getAsBoolean()) {
            return;
        }

        LevelData.Entry progress = minecraft.player.getExistingDataOrNull(LevelProgress.PROGRESS.get());
        if (progress == null) {
            return;
        }

        int target = LevelData.xpForNext(progress.level());
        Component title = Component.translatable("arbcraftexiledminers.level.title", progress.level());
        Component xpText = Component.translatable("arbcraftexiledminers.level.xp", progress.xp(), target);
        int x = 8;
        int y = 8;
        int width = Math.max(100, Math.max(minecraft.font.width(title), minecraft.font.width(xpText)));
        int filled = (int) ((long) width * progress.xp() / target);

        graphics.fill(x, y, x + width + 10, y + 32, 0xD91A2026);
        graphics.drawString(minecraft.font, title, x + 5, y + 4, 0xFFFFD780);
        graphics.drawString(minecraft.font, xpText, x + 5, y + 14, 0xFFF2F2F2);
        graphics.fill(x + 5, y + 25, x + 5 + width, y + 28, 0xFF414D55);
        graphics.fill(x + 5, y + 25, x + 5 + filled, y + 28, 0xFFFFC45B);
    }
}
