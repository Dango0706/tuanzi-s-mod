package me.tuanzi.datagen;

import me.tuanzi.init.ModEntities;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;

import java.util.concurrent.CompletableFuture;

public class ModEntityTypeTagProvider extends FabricTagsProvider<EntityType<?>> {
    public ModEntityTypeTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, Registries.ENTITY_TYPE, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        var bossKey = ModEntities.CINDER_SOVEREIGN.builtInRegistryHolder().key();
        builder(EntityTypeTags.IMMUNE_TO_POISON).add(bossKey);
        builder(EntityTypeTags.IMMUNE_TO_REGENERATION).add(bossKey);
        builder(EntityTypeTags.IMMUNE_TO_WITHER).add(bossKey);
    }
}
