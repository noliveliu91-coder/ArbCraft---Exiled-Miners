package com.arbcraft.exiledminers.pyramid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public final class PyramidGuardian extends Husk {
    private static final float MAX_HEALTH = 360;
    private static final double BASE_DAMAGE = 8;
    private static final double ARMOR = 11;
    private static final ResourceLocation RAGE_SPEED = PyramidContent.id("guardian_rage_speed");
    private static final ResourceLocation RAGE_DAMAGE = PyramidContent.id("guardian_rage_damage");
    private static final BlockParticleOption SAND = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS);
    private BlockPos arena;
    private Phase phase;
    private int reinforcementWave;
    private Vec3 burstCenter;
    private int burstWindup;
    private int burstCooldown = 80;

    private enum Phase {
        GUARD("pyramid_guardian", BossEvent.BossBarColor.YELLOW, 0, 0, 28, 100, 2.7, 8),
        WRATH("pyramid_guardian.enraged", BossEvent.BossBarColor.RED, 0.18, 3, 24, 78, 3.1, 11),
        FURY("pyramid_guardian.fury", BossEvent.BossBarColor.PURPLE, 0.32, 5, 20, 58, 3.5, 14);

        private final String name;
        private final BossEvent.BossBarColor color;
        private final double speedBonus;
        private final double damageBonus;
        private final int windup;
        private final int cooldown;
        private final double radius;
        private final float burstDamage;

        Phase(String name, BossEvent.BossBarColor color, double speedBonus, double damageBonus,
              int windup, int cooldown, double radius, float burstDamage) {
            this.name = name;
            this.color = color;
            this.speedBonus = speedBonus;
            this.damageBonus = damageBonus;
            this.windup = windup;
            this.cooldown = cooldown;
            this.radius = radius;
            this.burstDamage = burstDamage;
        }
    }

    public PyramidGuardian(EntityType<? extends Husk> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 80;
    }

    static AttributeSupplier.Builder attributes() {
        return createAttributes().add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ARMOR, ARMOR).add(Attributes.ATTACK_DAMAGE, BASE_DAMAGE)
                .add(Attributes.FOLLOW_RANGE, 20).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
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
        restrictTo(center, 12);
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
        float healthFraction = getHealth() / getMaxHealth();
        Phase current = healthFraction <= 0.30F ? Phase.FURY : healthFraction <= 0.65F ? Phase.WRATH : Phase.GUARD;
        if (current != phase) {
            updatePhase(current);
        }

        ServerLevel level = (ServerLevel) level();
        if (getTarget() instanceof ServerPlayer player && phase.ordinal() > reinforcementWave) {
            reinforcementWave = phase.ordinal();
            summonReinforcements(level, player);
        }
        updateBurst(level);

        if (tickCount % 10 == 0) {
            Vec3 center = arena == null ? position() : Vec3.atCenterOf(arena);
            AABB room = AABB.ofSize(center, 25, 10, 17);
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

    private void updatePhase(Phase next) {
        phase = next;
        bossBar.setColor(next.color);
        bossBar.setName(next == Phase.GUARD ? getDisplayName()
                : Component.translatable("entity.arbcraftexiledminers." + next.name));
        if (next == Phase.GUARD) {
            getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(RAGE_SPEED);
            getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(RAGE_DAMAGE);
        } else {
            getAttribute(Attributes.MOVEMENT_SPEED).addOrUpdateTransientModifier(new AttributeModifier(
                    RAGE_SPEED, next.speedBonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            getAttribute(Attributes.ATTACK_DAMAGE).addOrUpdateTransientModifier(new AttributeModifier(
                    RAGE_DAMAGE, next.damageBonus, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private void updateBurst(ServerLevel level) {
        if (burstCenter == null) {
            if (getTarget() instanceof ServerPlayer player && --burstCooldown <= 0) {
                burstCenter = player.position();
                burstWindup = phase.windup;
                drawBurstRing(level);
                level.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1, 0.7F);
            }
            return;
        }
        burstWindup--;
        if (burstWindup > 0) {
            if (burstWindup % 4 == 0) {
                drawBurstRing(level);
            }
            return;
        }

        Vec3 center = burstCenter;
        double radius = phase.radius;
        AABB area = AABB.ofSize(center, radius * 2, 5, radius * 2);
        level.sendParticles(SAND, center.x, center.y + 0.7, center.z, 65, radius / 2, 0.6, radius / 2, 0.16);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.2F, 0.65F);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area,
                candidate -> candidate.isAlive() && !candidate.isSpectator() && !candidate.isCreative())) {
            double dx = player.getX() - center.x;
            double dz = player.getZ() - center.z;
            if (dx * dx + dz * dz <= radius * radius && player.hurt(damageSources().mobAttack(this), phase.burstDamage)) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0));
                player.knockback(0.55, -dx, -dz);
            }
        }
        burstCenter = null;
        burstCooldown = phase.cooldown;
    }

    private void drawBurstRing(ServerLevel level) {
        for (int point = 0; point < 18; point++) {
            double angle = 2 * Math.PI * point / 18;
            level.sendParticles(ParticleTypes.FLAME, burstCenter.x + Math.cos(angle) * phase.radius,
                    burstCenter.y + 0.15, burstCenter.z + Math.sin(angle) * phase.radius, 1, 0, 0, 0, 0);
        }
    }

    private void summonReinforcements(ServerLevel level, ServerPlayer player) {
        BlockPos center = arena == null ? blockPosition() : arena;
        for (int side : new int[]{-1, 1}) {
            BlockPos pos = center.offset(5 * side, 0, 1);
            Husk husk = EntityType.HUSK.create(level);
            if (husk != null) {
                husk.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
                if (level.noCollision(husk)) {
                    husk.setTarget(player);
                    husk.setPersistenceRequired();
                    level.addFreshEntity(husk);
                }
            }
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
        tag.putInt("ReinforcementWave", reinforcementWave);
        tag.putInt("EncounterVersion", 2);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Arena")) {
            setArena(BlockPos.of(tag.getLong("Arena")));
        }
        reinforcementWave = Math.clamp(tag.getInt("ReinforcementWave"), 0, Phase.FURY.ordinal());
        if (tag.getInt("EncounterVersion") < 2) {
            float healthFraction = getHealth() / getMaxHealth();
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(MAX_HEALTH);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BASE_DAMAGE);
            getAttribute(Attributes.ARMOR).setBaseValue(ARMOR);
            getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(20);
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.8);
            setHealth(healthFraction * getMaxHealth());
        }
    }
}
