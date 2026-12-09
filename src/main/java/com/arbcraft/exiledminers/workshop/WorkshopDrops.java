package com.arbcraft.exiledminers.workshop;

import com.arbcraft.exiledminers.ArbCraftExiledMiners;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

@EventBusSubscriber(modid = ArbCraftExiledMiners.MODID)
public final class WorkshopDrops {
    @SubscribeEvent
    public static void onWardenDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Warden warden && warden.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)
                && warden.getRandom().nextFloat() < 0.25F) {
            ItemEntity shard = new ItemEntity(warden.level(), warden.getX(), warden.getY(), warden.getZ(),
                    new ItemStack(WorkshopContent.WARDEN_SHARD.get()));
            shard.setDefaultPickUpDelay();
            event.getDrops().add(shard);
        }
    }

    @SubscribeEvent
    public static void onDragonRemoved(EntityLeaveLevelEvent event) {
        // The dragon completes its death animation before its final removal.
        if (event.getEntity() instanceof EnderDragon dragon && event.getLevel() instanceof ServerLevel level
                && dragon.getRemovalReason() == Entity.RemovalReason.KILLED
                && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            dragon.spawnAtLocation(WorkshopContent.NOLIRIX.get());
        }
    }

    private WorkshopDrops() {
    }
}
