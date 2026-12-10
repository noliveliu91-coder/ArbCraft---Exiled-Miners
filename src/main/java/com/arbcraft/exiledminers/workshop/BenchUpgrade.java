package com.arbcraft.exiledminers.workshop;

import com.arbcraft.exiledminers.ArbCraftExiledMiners;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public enum BenchUpgrade {
    SHARPEN(1, () -> Items.COPPER_INGOT, () -> Items.REDSTONE, Effect.DAMAGE, 0.1F),
    TEMPER(1, () -> Items.COPPER_INGOT, () -> Items.WATER_BUCKET, Effect.DURABILITY, 15.0F),
    HEAT_TREAT(2, () -> Items.IRON_INGOT, () -> Items.LAVA_BUCKET, Effect.DAMAGE, 0.2F),
    PROSPECT(2, () -> Items.GOLD_INGOT, () -> Items.LAPIS_LAZULI, Effect.FORTUNE, 1.0F),
    BOLIN_EDGE(3, WorkshopContent.BOLIN, () -> Items.DIAMOND, Effect.DAMAGE, 2.0F),
    KILAN_POLISH(3, WorkshopContent.KILAN, () -> Items.REDSTONE, Effect.MINING_SPEED, 20.0F),
    MURATIAN_BINDING(4, WorkshopContent.MURATIAN, () -> Items.WATER_BUCKET, Effect.DURABILITY, 30.0F),
    ENKELEJD_LUCK(4, WorkshopContent.ENKELEJD, () -> Items.LAPIS_LAZULI, Effect.FORTUNE, 1.0F),
    TUNGSTEN_CORE(5, WorkshopContent.TUNGSTEN_INGOT, WorkshopContent.ENKELEJD, Effect.UNBREAKING, 1.0F);

    public static final List<BenchUpgrade> RECIPES = List.of(values());
    private static final String APPLIED_UPGRADES = "arbcraft_upgrades";

    private enum Effect {
        DAMAGE, DURABILITY, MINING_SPEED, FORTUNE, UNBREAKING
    }

    private final int tier;
    private final Supplier<? extends Item> catalyst;
    private final Supplier<? extends Item> reagent;
    private final Effect effect;
    private final float amount;
    private final String id;

    BenchUpgrade(int tier, Supplier<? extends Item> catalyst, Supplier<? extends Item> reagent,
                 Effect effect, float amount) {
        this.tier = tier;
        this.catalyst = catalyst;
        this.reagent = reagent;
        this.effect = effect;
        this.amount = amount;
        this.id = name().toLowerCase(Locale.ROOT);
    }

    public int tier() { return tier; }
    public Item catalyst() { return catalyst.get(); }
    public Item reagent() { return reagent.get(); }
    public String translationKey() { return "arbcraftexiledminers.bench.upgrade." + id; }

    public Component effectDescription() {
        return effectDescription(amount);
    }

    private MutableComponent effectDescription(float bonus) {
        if (effect == Effect.FORTUNE || effect == Effect.UNBREAKING) {
            return Component.translatable(translationKey() + ".effect", Math.round(bonus));
        }
        String formattedBonus = Float.toString(bonus);
        if (formattedBonus.endsWith(".0")) {
            formattedBonus = formattedBonus.substring(0, formattedBonus.length() - 2);
        }
        return Component.translatable(translationKey() + ".effect", formattedBonus);
    }

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return;
        }
        var upgrades = customData.copyTag().getCompound(APPLIED_UPGRADES);
        for (BenchUpgrade upgrade : RECIPES) {
            if (upgrade.effect != Effect.FORTUNE && upgrade.effect != Effect.UNBREAKING
                    && upgrades.getFloat(upgrade.id) > 0) {
                float bonus = upgrades.contains(upgrade.id, Tag.TAG_FLOAT) ? upgrades.getFloat(upgrade.id) : upgrade.amount;
                tooltip.add(upgrade.effectDescription(bonus).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    static boolean acceptsTool(ItemStack stack) {
        return stack.isDamageableItem() && (stack.has(DataComponents.TOOL)
                || stack.getItem() instanceof ProjectileWeaponItem
                || stack.getItem() instanceof FishingRodItem
                || stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.SHEARS));
    }

    ItemStack apply(ItemStack input, RegistryAccess registries) {
        if (!Float.isFinite(amount) || amount <= 0 || !acceptsTool(input)
                || input.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                        .copyTag().getCompound(APPLIED_UPGRADES).getFloat(id) > 0) {
            return ItemStack.EMPTY;
        }

        ItemStack result = input.copyWithCount(1);
        boolean applied = switch (effect) {
            case DAMAGE -> improveDamage(result);
            case DURABILITY -> improveDurability(result);
            case MINING_SPEED -> improveMiningSpeed(result);
            case FORTUNE -> improveEnchantment(result, registries, Enchantments.FORTUNE);
            case UNBREAKING -> improveEnchantment(result, registries, Enchantments.UNBREAKING);
        };
        if (!applied) {
            return ItemStack.EMPTY;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, result, tag -> {
            var upgrades = tag.getCompound(APPLIED_UPGRADES);
            upgrades.putFloat(id, amount);
            tag.put(APPLIED_UPGRADES, upgrades);
        });
        return result;
    }

    private boolean improveDamage(ItemStack stack) {
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (modifiers.modifiers().stream().noneMatch(entry -> entry.attribute().equals(Attributes.ATTACK_DAMAGE))) {
            return false;
        }
        AttributeModifier bonus = new AttributeModifier(ResourceLocation.fromNamespaceAndPath(ArbCraftExiledMiners.MODID, id),
                amount, AttributeModifier.Operation.ADD_VALUE);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.withModifierAdded(Attributes.ATTACK_DAMAGE, bonus,
                EquipmentSlotGroup.MAINHAND));
        return true;
    }

    private boolean improveDurability(ItemStack stack) {
        int original = stack.getMaxDamage();
        int maximum = (int) Math.min(Integer.MAX_VALUE, original + Math.ceil(original * (double) amount / 100.0));
        if (maximum == original) {
            return false;
        }
        stack.set(DataComponents.MAX_DAMAGE, maximum);
        return true;
    }

    private boolean improveMiningSpeed(ItemStack stack) {
        Tool tool = stack.get(DataComponents.TOOL);
        if (tool == null) {
            return false;
        }
        float factor = 1.0F + amount / 100.0F;
        List<Tool.Rule> rules = tool.rules().stream().map(rule -> new Tool.Rule(rule.blocks(),
                rule.speed().map(speed -> speed * factor), rule.correctForDrops())).toList();
        stack.set(DataComponents.TOOL, new Tool(rules, tool.defaultMiningSpeed() * factor, tool.damagePerBlock()));
        return true;
    }

    private boolean improveEnchantment(ItemStack stack, RegistryAccess registries, ResourceKey<Enchantment> key) {
        var enchantments = registries.registryOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> enchantment = enchantments.getHolderOrThrow(key);
        int previous = stack.getEnchantmentLevel(enchantment);
        int increase = Math.min(Math.round(amount), enchantment.value().getMaxLevel() - previous);
        if (!stack.supportsEnchantment(enchantment) || increase <= 0
                || (key == Enchantments.FORTUNE
                && stack.getEnchantmentLevel(enchantments.getHolderOrThrow(Enchantments.SILK_TOUCH)) > 0)) {
            return false;
        }
        EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(enchantment, previous + increase));
        return true;
    }
}
