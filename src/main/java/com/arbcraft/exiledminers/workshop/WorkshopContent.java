package com.arbcraft.exiledminers.workshop;

import com.arbcraft.exiledminers.ArbCraftExiledMiners;
import com.arbcraft.exiledminers.data.LevelData;
import com.arbcraft.exiledminers.data.LevelProgress;
import net.minecraft.core.registries.Registries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public final class WorkshopContent {
    private static final String MOD_ID = ArbCraftExiledMiners.MODID;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);

    public static final DeferredBlock<UpgradeBenchBlock> STONE_BENCH = bench("stone", 1);
    public static final DeferredBlock<UpgradeBenchBlock> COPPER_BENCH = bench("copper", 2);
    public static final DeferredBlock<UpgradeBenchBlock> IRON_BENCH = bench("iron", 3);
    public static final DeferredBlock<UpgradeBenchBlock> DIAMOND_BENCH = bench("diamond", 4);
    public static final DeferredBlock<UpgradeBenchBlock> TUNGSTEN_BENCH = bench("tungsten", 5);
    public static final DeferredBlock<Block> TUNGSTEN_ORE = ore("tungsten_ore", Blocks.IRON_ORE);
    public static final DeferredBlock<Block> DEEPSLATE_TUNGSTEN_ORE = ore("deepslate_tungsten_ore", Blocks.DEEPSLATE_IRON_ORE);
    public static final DeferredItem<Item> RAW_TUNGSTEN = ITEMS.registerSimpleItem("raw_tungsten");
    public static final DeferredItem<Item> TUNGSTEN_INGOT = ITEMS.registerSimpleItem("tungsten_ingot");
    public static final DeferredItem<Item> WARDEN_SHARD = ITEMS.registerSimpleItem("warden_shard", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> BOLIN = ITEMS.registerSimpleItem("bolin_gemstone");
    public static final DeferredItem<Item> KILAN = ITEMS.registerSimpleItem("kilan_gemstone");
    public static final DeferredItem<Item> MURATIAN = ITEMS.registerSimpleItem("muratian_gemstone");
    public static final DeferredItem<Item> ENKELEJD = ITEMS.registerSimpleItem("enkelejd_gemstone");
    public static final DeferredItem<Item> NOLIRIX = ITEMS.registerItem("nolirix_gemstone", NolirixGemstone::new,
            new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredHolder<MenuType<?>, MenuType<UpgradeBenchMenu>> MENU = MENUS.register(
            "upgrading_bench", () -> new MenuType<>(UpgradeBenchMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static DeferredBlock<UpgradeBenchBlock> bench(String material, int tier) {
        String id = material + "_upgrading_bench";
        var block = BLOCKS.registerBlock(id, properties -> new UpgradeBenchBlock(tier, properties),
                BlockBehaviour.Properties.ofFullCopy(Blocks.SMITHING_TABLE).noOcclusion());
        ITEMS.registerSimpleBlockItem(id, block);
        return block;
    }

    private static DeferredBlock<Block> ore(String id, Block base) {
        var block = BLOCKS.registerSimpleBlock(id, BlockBehaviour.Properties.ofFullCopy(base));
        ITEMS.registerSimpleBlockItem(id, block);
        return block;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        ITEMS.getEntries().forEach(item -> output.accept(item.get()));
    }

    private static final class NolirixGemstone extends Item {
        private NolirixGemstone(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.arbcraftexiledminers.nolirix_gemstone.use").withStyle(ChatFormatting.GRAY));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer serverPlayer) {
                LevelData data = LevelData.get(serverPlayer.serverLevel());
                if (!data.addSkillPoint(player.getUUID())) {
                    return InteractionResultHolder.fail(stack);
                }
                stack.consume(1, player);
                LevelProgress.syncAll(serverPlayer, data);
                player.displayClientMessage(Component.translatable("arbcraftexiledminers.skill_point.gained",
                        data.skillPoints(player.getUUID())), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    private WorkshopContent() {
    }
}
