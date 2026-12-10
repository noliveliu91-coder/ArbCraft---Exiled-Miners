package com.arbcraft.exiledminers.pyramid;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public final class PyramidGuardian extends Husk {
    private static final ResourceLocation RAGE_SPEED = PyramidContent.id("guardian_rage_speed");
    private static final ResourceLocation RAGE_DAMAGE = PyramidContent.id("guardian_rage_damage");
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS);
    private BlockPos arena;
    private boolean enraged;

    public PyramidGuardian(EntityType<? extends Husk> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 40;
    }

    static AttributeSupplier.Builder attributes() {
        return createAttributes().add(Attributes.MAX_HEALTH, 160)
                .add(Attributes.ARMOR, 6).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0);
    }

    void prepareEncounter(BlockPos center) {
        setArena(center);
        setHealth(getMaxHealth());
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_AXE));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    private void setArena(BlockPos center) {
        arena = center;
        restrictTo(center, 9);
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (arena != null && getTarget() != null && !isWithinRestriction(getTarget().blockPosition())) {
            setTarget(null);
        }
        bossBar.setProgress(getHealth() / getMaxHealth());
        boolean lowHealth = getHealth() <= getMaxHealth() / 2;
        if (lowHealth != enraged) {
            enraged = lowHealth;
            bossBar.setColor(enraged ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
            bossBar.setName(enraged ? Component.translatable("entity.arbcraftexiledminers.pyramid_guardian.enraged") : getDisplayName());
            if (enraged) {
                getAttribute(Attributes.MOVEMENT_SPEED).addOrUpdateTransientModifier(new AttributeModifier(
                        RAGE_SPEED, 0.22, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                getAttribute(Attributes.ATTACK_DAMAGE).addOrUpdateTransientModifier(new AttributeModifier(
                        RAGE_DAMAGE, 3, AttributeModifier.Operation.ADD_VALUE));
            } else {
                getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(RAGE_SPEED);
                getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(RAGE_DAMAGE);
            }
        }

        if (tickCount % 10 == 0) {
            Vec3 center = arena == null ? position() : Vec3.atCenterOf(arena);
            AABB room = AABB.ofSize(center, 19, 10, 15);
            var nearby = level().getEntitiesOfClass(ServerPlayer.class, room,
                    player -> player.isAlive() && !player.isSpectator());
            for (ServerPlayer player : Set.copyOf(bossBar.getPlayers())) {
                if (!nearby.contains(player)) {
                    bossBar.removePlayer(player);
                }
            }
            nearby.forEach(bossBar::addPlayer);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        bossBar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (arena != null) {
            tag.putLong("Arena", arena.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Arena")) {
            setArena(BlockPos.of(tag.getLong("Arena")));
        }
    }
}
