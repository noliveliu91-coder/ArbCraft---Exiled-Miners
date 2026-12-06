package com.arbcraft.exiledminers.data;

import net.minecraft.network.chat.Component;

public enum Skill {
    MINING("mining"),
    FIGHTING("fighting"),
    ADVENTURING("adventuring"),
    ARCHERY("archery");

    private final String id;

    Skill(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable("arbcraftexiledminers.skill." + id);
    }
}
