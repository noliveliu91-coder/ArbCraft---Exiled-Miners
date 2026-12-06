package com.arbcraft.exiledminers.data;

import com.arbcraft.exiledminers.ArbCraftExiledMiners;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.EnumMap;
import java.util.Map;

public final class LevelProgress {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ArbCraftExiledMiners.MODID);

    private static final StreamCodec<RegistryFriendlyByteBuf, LevelData.Entry> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LevelData.Entry::level,
            ByteBufCodecs.VAR_INT, LevelData.Entry::xp,
            LevelData.Entry::new);

    private static final Map<Skill, DeferredHolder<AttachmentType<?>, AttachmentType<LevelData.Entry>>> PROGRESS =
            new EnumMap<>(Skill.class);

    static {
        for (Skill skill : Skill.values()) {
            String id = skill == Skill.MINING ? "level_progress" : skill.id() + "_progress";
            PROGRESS.put(skill, ATTACHMENTS.register(id, () -> AttachmentType.builder(() -> LevelData.Entry.INITIAL)
                    .sync((holder, recipient) -> holder == recipient, CODEC)
                    .build()));
        }
    }

    public static AttachmentType<LevelData.Entry> attachment(Skill skill) {
        return PROGRESS.get(skill).get();
    }

    private LevelProgress() {
    }
}
