package com.arbcraft.exiledminers.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-world leveling data. Stored in <world>/data/arbcraft_levels.dat,
 * so it survives restarts and belongs to the world, not the client.
 */
public class LevelData extends SavedData {
    private static final String NAME = "arbcraft_levels";

    public static class Entry {
        public int level = 1;
        public int xp = 0; // xp inside the current level
    }

    private final Map<UUID, Entry> players = new HashMap<>();

    // ---- access -------------------------------------------------------

    public static LevelData get(ServerLevel anyLevel) {
        // Always use the overworld's storage so every dimension shares one file.
        return anyLevel.getServer().overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(LevelData::new, LevelData::load, null), NAME);
    }

    public Entry getEntry(UUID id) {
        return players.computeIfAbsent(id, k -> new Entry());
    }

    /** XP required to go from `level` to `level + 1`. Tweak to taste. */
    public static int xpForNext(int level) {
        return 25 + 15 * level;
    }

    /** Adds xp, handles multiple level-ups, marks data dirty. Returns levels gained. */
    public int addXp(UUID id, int amount) {
        Entry e = getEntry(id);
        e.xp += amount;
        int gained = 0;
        while (e.xp >= xpForNext(e.level)) {
            e.xp -= xpForNext(e.level);
            e.level++;
            gained++;
        }
        setDirty();
        return gained;
    }

    // ---- persistence --------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Entry> me : players.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", me.getKey());
            t.putInt("level", me.getValue().level);
            t.putInt("xp", me.getValue().xp);
            list.add(t);
        }
        tag.put("players", list);
        return tag;
    }

    public static LevelData load(CompoundTag tag, HolderLookup.Provider registries) {
        LevelData data = new LevelData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            Entry e = new Entry();
            e.level = Math.max(1, t.getInt("level"));
            e.xp = t.getInt("xp");
            data.players.put(t.getUUID("id"), e);
        }
        return data;
    }
}