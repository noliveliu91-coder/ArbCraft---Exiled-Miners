package com.arbcraft.exiledminers.workshop;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class UpgradeBenchMenu extends ItemCombinerMenu {
    private static final int TOOL = 0;
    private static final int CATALYST = 1;
    private static final int REAGENT = 2;
    private static final int RESULT = 3;
    private final DataSlot tier = DataSlot.standalone();

    UpgradeBenchMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, 0);
    }

    UpgradeBenchMenu(int id, Inventory inventory, ContainerLevelAccess access, int tier) {
        super(WorkshopContent.MENU.get(), id, inventory, access);
        this.tier.set(tier);
        addDataSlot(this.tier);
    }

    public int tier() {
        return tier.get();
    }

    @Override
    protected ItemCombinerMenuSlotDefinition createInputSlotDefinitions() {
        return ItemCombinerMenuSlotDefinition.create()
                .withSlot(TOOL, 18, 46, BenchUpgrade::acceptsTool)
                .withSlot(CATALYST, 53, 46, stack -> BenchUpgrade.RECIPES.stream().anyMatch(recipe -> stack.is(recipe.catalyst())))
                .withSlot(REAGENT, 88, 46, stack -> BenchUpgrade.RECIPES.stream().anyMatch(recipe -> stack.is(recipe.reagent())))
                .withResultSlot(RESULT, 140, 46)
                .build();
    }

    @Override
    protected boolean isValidBlock(BlockState state) {
        return state.getBlock() instanceof UpgradeBenchBlock bench && bench.tier() == tier();
    }

    @Override
    protected boolean mayPickup(Player player, boolean hasStack) {
        return hasStack && stillValid(player);
    }

    @Override
    public void createResult() {
        access.execute((level, pos) -> {
            ItemStack tool = inputSlots.getItem(TOOL);
            ItemStack catalyst = inputSlots.getItem(CATALYST);
            ItemStack reagent = inputSlots.getItem(REAGENT);
            ItemStack result = ItemStack.EMPTY;
            for (BenchUpgrade recipe : BenchUpgrade.RECIPES) {
                if (tier() >= recipe.tier() && catalyst.is(recipe.catalyst()) && reagent.is(recipe.reagent())) {
                    result = recipe.apply(tool, level.registryAccess());
                    break;
                }
            }
            resultSlots.setItem(0, result);
        });
    }

    @Override
    protected void onTake(Player player, ItemStack result) {
        access.execute((level, pos) -> {
            inputSlots.removeItem(TOOL, 1);
            consumeIngredient(player, CATALYST);
            consumeIngredient(player, REAGENT);
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.75F, 1.0F);
        });
    }

    private void consumeIngredient(Player player, int slot) {
        ItemStack consumed = inputSlots.removeItem(slot, 1);
        ItemStack remainder = consumed.getCraftingRemainingItem();
        if (!remainder.isEmpty()) {
            player.getInventory().placeItemBackInInventory(remainder);
        }
    }

    private int matchingInput(ItemStack stack) {
        for (int index = TOOL; index <= REAGENT; index++) {
            Slot slot = getSlot(index);
            if (slot.mayPlace(stack) && (!slot.hasItem() || (ItemStack.isSameItemSameComponents(slot.getItem(), stack)
                    && slot.getItem().getCount() < slot.getMaxStackSize(stack)))) {
                return index;
            }
        }
        return -1;
    }

    @Override
    protected boolean canMoveIntoInputSlots(ItemStack stack) {
        return matchingInput(stack) >= 0;
    }

    @Override
    public int getSlotToQuickMoveTo(ItemStack stack) {
        return matchingInput(stack);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != resultSlots && super.canTakeItemForPickAll(stack, slot);
    }
}
