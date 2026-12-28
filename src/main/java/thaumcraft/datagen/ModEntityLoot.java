package thaumcraft.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModItems;

/**
 * Entity loot tables for Thaumcraft mobs and constructs.
 * Aspect-dependent wisp and size-dependent slime drops stay in entity code.
 */
public class ModEntityLoot extends net.minecraft.data.loot.EntityLootSubProvider {

    public ModEntityLoot(HolderLookup.Provider registries) {
        super(FeatureFlags.REGISTRY.allFlags(), registries);
        this.registries = registries;
    }

    private final HolderLookup.Provider registries;

    @Override
    public void generate() {
        add(ModEntities.BRAINY_ZOMBIE.get(), zombieLoot()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.ZOMBIE_BRAIN.get()))
                        .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(this.registries, 0.5f, 0.1f))));

        add(ModEntities.INHABITED_ZOMBIE.get(), zombieLoot());

        add(ModEntities.GIANT_BRAINY_ZOMBIE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(UniformGenerator.between(6.0f, 12.0f))
                        .add(LootItem.lootTableItem(Items.ROTTEN_FLESH)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0f, 2.0f)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(this.registries, UniformGenerator.between(0.0f, 1.0f))))));

        add(ModEntities.FIRE_BAT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Items.GUNPOWDER)
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(this.registries, UniformGenerator.between(0.0f, 1.0f))))
                        .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(this.registries, 0.333f, 0.05f))));

        add(ModEntities.ELDRITCH_CRAB.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Items.ENDER_PEARL)
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(this.registries, UniformGenerator.between(0.0f, 1.0f))))
                        .when(LootItemKilledByPlayerCondition.killedByPlayer())
                        .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(this.registries, 0.333f, 0.1f))));

        add(ModEntities.CULTIST.get(), cultistLoot());
        add(ModEntities.CULTIST_KNIGHT.get(), cultistLoot());
        add(ModEntities.CULTIST_CLERIC.get(), cultistLoot());
        add(ModEntities.PECH.get(), pechLoot());

        add(ModEntities.CULTIST_LEADER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.LOOT_BAG_UNCOMMON.get()))));

        add(ModEntities.CULTIST_PORTAL_GREATER.get(), pearlLoot());
        add(ModEntities.TAINTACLE_GIANT.get(), pearlLoot());
        add(ModEntities.ELDRITCH_GOLEM.get(), bossLoot());
        add(ModEntities.ELDRITCH_WARDEN.get(), bossLoot());

        add(ModEntities.TAINT_CRAWLER.get(), chanceDrop(ModItems.FLUX_CRYSTAL.get(), 0.125f));
        add(ModEntities.TAINT_SWARM.get(), chanceDrop(ModItems.FLUX_CRYSTAL.get(), 0.5f));
        add(ModEntities.TAINTACLE.get(), singleDrop(ModItems.FLUX_CRYSTAL.get()));
        add(ModEntities.TAINT_SEED.get(), singleDrop(ModItems.FLUX_CRYSTAL.get()));
        add(ModEntities.TAINT_SEED_PRIME.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.FLUX_CRYSTAL.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0f, 3.0f))))));

        add(ModEntities.TURRET_CROSSBOW.get(), turretLoot(false));
        add(ModEntities.TURRET_CROSSBOW_ADVANCED.get(), turretLoot(true));
        add(ModEntities.ARCANE_BORE.get(), boreLoot());

        add(ModEntities.WISP.get(), LootTable.lootTable());
        add(ModEntities.THAUMIC_SLIME.get(), LootTable.lootTable());
        add(ModEntities.MIND_SPIDER.get(), LootTable.lootTable());
        add(ModEntities.SPELL_BAT.get(), LootTable.lootTable());
        add(ModEntities.ELDRITCH_GUARDIAN.get(), LootTable.lootTable());
        add(ModEntities.CULTIST_PORTAL_LESSER.get(), LootTable.lootTable());
        add(ModEntities.TAINTACLE_SMALL.get(), LootTable.lootTable());
        add(ModEntities.THAUMCRAFT_GOLEM.get(), LootTable.lootTable());

        // Projectiles and non-living entities still need an entity loot table entry.
        add(ModEntities.FOCUS_PROJECTILE.get(), LootTable.lootTable());
        add(ModEntities.FOCUS_CLOUD.get(), LootTable.lootTable());
        add(ModEntities.FOCUS_MINE.get(), LootTable.lootTable());
        add(ModEntities.ALUMENTUM.get(), LootTable.lootTable());
        add(ModEntities.GRAPPLE.get(), LootTable.lootTable());
        add(ModEntities.BOTTLE_TAINT.get(), LootTable.lootTable());
        add(ModEntities.HOMING_SHARD.get(), LootTable.lootTable());
        add(ModEntities.GOLEM_DART.get(), LootTable.lootTable());
        add(ModEntities.GOLEM_ORB.get(), LootTable.lootTable());
        add(ModEntities.ELDRITCH_ORB.get(), LootTable.lootTable());
        add(ModEntities.CAUSALITY_COLLAPSER.get(), LootTable.lootTable());
        add(ModEntities.RIFT_BLAST.get(), LootTable.lootTable());
        add(ModEntities.SPECIAL_ITEM.get(), LootTable.lootTable());
        add(ModEntities.FOLLOWING_ITEM.get(), LootTable.lootTable());
        add(ModEntities.FLUX_RIFT.get(), LootTable.lootTable());
        add(ModEntities.FALLING_TAINT.get(), LootTable.lootTable());
    }

    private LootTable.Builder zombieLoot() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Items.ROTTEN_FLESH)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0f, 2.0f)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(this.registries, UniformGenerator.between(0.0f, 1.0f)))));
    }

    private LootTable.Builder cultistLoot() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Items.GOLD_NUGGET)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0f, 2.0f)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(this.registries, UniformGenerator.between(0.0f, 1.0f)))))
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.CRIMSON_RITES.get()))
                        .when(LootItemKilledByPlayerCondition.killedByPlayer())
                        .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(this.registries, 0.0125f, 0.01f)));
    }

    private LootTable.Builder pechLoot() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Items.GOLD_NUGGET)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0f, 2.0f)))
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(this.registries, UniformGenerator.between(0.0f, 1.0f)))))
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.CURIOSITY.get()))
                        .when(LootItemKilledByPlayerCondition.killedByPlayer())
                        .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(this.registries, 0.0125f, 0.01f)));
    }

    private LootTable.Builder pearlLoot() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.PRIMORDIAL_PEARL.get())));
    }

    private LootTable.Builder bossLoot() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.PRIMORDIAL_PEARL.get())))
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.LOOT_BAG_RARE.get())));
    }

    private LootTable.Builder chanceDrop(net.minecraft.world.item.Item item, float chance) {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(item))
                        .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(this.registries, chance, 0.01f)));
    }

    private LootTable.Builder singleDrop(net.minecraft.world.item.Item item) {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(item)));
    }

    private LootTable.Builder turretLoot(boolean advanced) {
        LootTable.Builder table = LootTable.lootTable()
                .withPool(chancePool(advanced ? ModItems.BRAIN_CLOCKWORK.get() : ModItems.MIND.get(), 0.2f))
                .withPool(chancePool(ModItems.MECHANISM_SIMPLE.get(), 0.5f))
                .withPool(chancePool(thaumcraft.init.ModBlocks.GREATWOOD_PLANKS.get(), 0.5f))
                .withPool(chancePool(thaumcraft.init.ModBlocks.GREATWOOD_PLANKS.get(), 0.5f));
        if (advanced) {
            table.withPool(chancePool(ModItems.PLATE_IRON.get(), 0.3f))
                    .withPool(chancePool(ModItems.PLATE_BRASS.get(), 0.4f))
                    .withPool(chancePool(ModItems.PLATE_BRASS.get(), 0.4f));
        }
        return table;
    }

    private LootTable.Builder boreLoot() {
        return LootTable.lootTable()
                .withPool(chancePool(ModItems.MIND.get(), 0.2f))
                .withPool(chancePool(ModItems.MORPHIC_RESONATOR.get(), 0.2f))
                .withPool(chancePool(thaumcraft.init.ModBlocks.CRYSTAL_AIR.get(), 0.2f))
                .withPool(chancePool(thaumcraft.init.ModBlocks.CRYSTAL_EARTH.get(), 0.2f))
                .withPool(chancePool(ModItems.MECHANISM_SIMPLE.get(), 0.5f))
                .withPool(chancePool(ModItems.PLATE_IRON.get(), 0.5f))
                .withPool(chancePool(thaumcraft.init.ModBlocks.GREATWOOD_PLANKS.get(), 0.5f));
    }

    private static LootPool.Builder chancePool(net.minecraft.world.level.ItemLike item, float chance) {
        return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(item))
                .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(this.registries, chance, 0.15f));
    }

    @Override
    protected boolean canHaveLootTable(EntityType<?> entityType) {
        return EntityType.getKey(entityType).getNamespace().equals(thaumcraft.Thaumcraft.MODID);
    }
}
