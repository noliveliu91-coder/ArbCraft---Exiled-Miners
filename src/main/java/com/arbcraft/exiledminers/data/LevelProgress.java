package com.arbcraft.exiledminers.data;

import com.arbcraft.exiledminers.ArbCraftExiledMiners;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class LevelProgress {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ArbCraftExiledMiners.MODID);

    private static final StreamCodec<RegistryFriendlyByteBuf, LevelData.Entry> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LevelData.Entry::level,
            ByteBufCodecs.VAR_INT, LevelData.Entry::xp,
            LevelData.Entry::new);

    // This attachment mirrors the save data for the player's HUD.
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LevelData.Entry>> PROGRESS =
            ATTACHMENTS.register("level_progress", () -> AttachmentType.builder(() -> LevelData.Entry.INITIAL)
                    .sync((holder, recipient) -> holder == recipient, CODEC)
                    .build());

    private LevelProgress() {
    }
}
