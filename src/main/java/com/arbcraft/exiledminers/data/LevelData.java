package com.arbcraft.exiledminers.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Per-world leveling data. Stored in <world>/data/arbcraft_levels.dat,
 * so it survives restarts and belongs to the world, not the client.
 */
public class LevelData extends SavedData {
    private static final String NAME = "arbcraft_levels";
    private static final int BLOCKS_PER_EXPLORATION_XP = 16;
    private static final int[] XP_REQUIREMENTS = IntStream
            .iterate(100, xp -> xp < Integer.MAX_VALUE, LevelData::nextXpRequirement)
            .toArray();

    public record Entry(int level, int xp, boolean talentUnlocked) {
        public static final Entry INITIAL = new Entry(0, 0, false);
    }

    private static final class PlayerProgress {
        private final Map<Skill, Entry> skills = new EnumMap<>(Skill.class);
        private int explorationMilestones;
    }

    private final Map<UUID, PlayerProgress> players = new HashMap<>();

    // ---- access -------------------------------------------------------

    public static LevelData get(ServerLevel anyLevel) {
        // Always use the overworld's storage so every dimension shares one file.
        return anyLevel.getServer().overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(LevelData::new, LevelData::load, null), NAME);
    }

    public Entry getEntry(UUID id, Skill skill) {
        PlayerProgress player = players.get(id);
        return player == null ? Entry.INITIAL : player.skills.getOrDefault(skill, Entry.INITIAL);
    }

    /** XP required to go from `level` to `level + 1`. */
    public static int xpForNext(int level) {
        return level < XP_REQUIREMENTS.length ? XP_REQUIREMENTS[Math.max(0, level)] : Integer.MAX_VALUE;
    }

    private static int nextXpRequirement(int previous) {
        // Round the one-percent increase up because XP is earned in whole points.
        long percentageIncrease = Math.ceilDiv((long) previous, 100L);
        return (int) Math.min(Integer.MAX_VALUE, previous + 10L + percentageIncrease);
    }

    /** Adds xp, handles multiple level-ups, marks data dirty. Returns levels gained. */
    public int addXp(UUID id, Skill skill, int amount) {
        if (amount <= 0) {
            return 0;
        }
        PlayerProgress player = players.computeIfAbsent(id, key -> new PlayerProgress());
        Entry entry = player.skills.getOrDefault(skill, Entry.INITIAL);
        int level = entry.level();
        long xp = (long) entry.xp() + amount;
        while (level < Integer.MAX_VALUE && xp >= xpForNext(level)) {
            xp -= xpForNext(level);
            level++;
        }
        int progress = (int) Math.min(xp, xpForNext(level) - 1L);
        player.skills.put(skill, new Entry(level, progress, entry.talentUnlocked()));
        setDirty();
        return level - entry.level();
    }

    public boolean unlockTalent(UUID id, Skill skill, int requiredLevel) {
        Entry entry = getEntry(id, skill);
        if (entry.talentUnlocked() || entry.level() < requiredLevel) {
            return false;
        }
        PlayerProgress player = players.computeIfAbsent(id, key -> new PlayerProgress());
        player.skills.put(skill, new Entry(entry.level(), entry.xp(), true));
        setDirty();
        return true;
    }

    public int claimExplorationXp(UUID id, double distanceFromSpawn) {
        int milestones = (int) (distanceFromSpawn / BLOCKS_PER_EXPLORATION_XP);
        if (milestones <= 0) {
            return 0;
        }
        PlayerProgress player = players.computeIfAbsent(id, key -> new PlayerProgress());
        if (milestones <= player.explorationMilestones) {
            return 0;
        }
        int xp = milestones - player.explorationMilestones;
        player.explorationMilestones = milestones;
        setDirty();
        return xp;
    }

    // ---- persistence --------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, PlayerProgress> savedPlayer : players.entrySet()) {
            PlayerProgress player = savedPlayer.getValue();
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("id", savedPlayer.getKey());
            playerTag.putInt("explorationMilestones", player.explorationMilestones);
            CompoundTag skills = new CompoundTag();
            player.skills.forEach((skill, progress) -> {
                CompoundTag entry = new CompoundTag();
                entry.putInt("level", progress.level());
                entry.putInt("xp", progress.xp());
                entry.putBoolean("talentUnlocked", progress.talentUnlocked());
                skills.put(skill.id(), entry);
            });
            playerTag.put("skills", skills);
            list.add(playerTag);
        }
        tag.put("players", list);
        return tag;
    }

    public static LevelData load(CompoundTag tag, HolderLookup.Provider registries) {
        LevelData data = new LevelData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            if (!t.hasUUID("id")) {
                continue;
            }
            PlayerProgress player = new PlayerProgress();
            player.explorationMilestones = Math.max(0, t.getInt("explorationMilestones"));
            CompoundTag skills = t.getCompound("skills");
            for (Skill skill : Skill.values()) {
                if (skills.contains(skill.id(), Tag.TAG_COMPOUND)) {
                    player.skills.put(skill, loadEntry(skills.getCompound(skill.id())));
                }
            }
            // Older saves stored Mining directly on the player record.
            if (t.contains("level", Tag.TAG_ANY_NUMERIC)) {
                player.skills.putIfAbsent(Skill.MINING, loadEntry(t));
            }
            data.players.put(t.getUUID("id"), player);
        }
        return data;
    }

    private static Entry loadEntry(CompoundTag tag) {
        int level = Math.max(0, tag.getInt("level"));
        int xp = Math.clamp(tag.getInt("xp"), 0, xpForNext(level) - 1);
        return new Entry(level, xp, tag.getBoolean("talentUnlocked"));
    }
}
