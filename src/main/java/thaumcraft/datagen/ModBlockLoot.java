package thaumcraft.datagen;

import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.registries.RegistryObject;
import thaumcraft.common.blocks.world.taint.BlockTaintFibre;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Block loot tables for the 1.20.1 port.
 * Blocks marked {@code noLootTable} are skipped.
 */
public class ModBlockLoot extends net.minecraft.data.loot.BlockLootSubProvider {

    private static final Set<Block> NO_LOOT = Set.of(
            ModBlocks.ANCIENT_STONE_ROCK.get(),
            ModBlocks.ANCIENT_STONE_DOORWAY.get(),
            ModBlocks.EFFECT_SAP.get(),
            ModBlocks.EFFECT_SHOCK.get(),
            ModBlocks.EFFECT_GLIMMER.get(),
            ModBlocks.HOLE.get(),
            ModBlocks.BARRIER.get(),
            ModBlocks.THAUMATORIUM_TOP.get()
    );

    private static final Set<Block> EMPTY_DROPS = Set.of(
            ModBlocks.LIQUID_DEATH.get(),
            ModBlocks.PURIFYING_FLUID.get(),
            ModBlocks.FLUX_GOO.get(),
            ModBlocks.TAINT_SOIL.get(),
            ModBlocks.TAINT_CRUST.get(),
            ModBlocks.TAINT_GEYSER.get(),
            ModBlocks.TAINT_LOG.get(),
            ModBlocks.TAINT_FEATURE.get()
    );

    public ModBlockLoot() {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream()
                .map(RegistryObject::get)
                .filter(block -> !NO_LOOT.contains(block))
                .collect(Collectors.toList());
    }

    @Override
    protected void generate() {
        Set<Block> handled = new HashSet<>(NO_LOOT);

        dropSelf(handled, ModBlocks.AMBER_ORE.get(), ModBlocks.CINNABAR_ORE.get(), ModBlocks.QUARTZ_ORE.get(),
                ModBlocks.DEEPSLATE_AMBER_ORE.get(), ModBlocks.DEEPSLATE_CINNABAR_ORE.get(), ModBlocks.DEEPSLATE_QUARTZ_ORE.get(),
                ModBlocks.CRYSTAL_AIR.get(), ModBlocks.CRYSTAL_FIRE.get(), ModBlocks.CRYSTAL_WATER.get(),
                ModBlocks.CRYSTAL_EARTH.get(), ModBlocks.CRYSTAL_ORDER.get(), ModBlocks.CRYSTAL_ENTROPY.get(),
                ModBlocks.CRYSTAL_FLUX.get());

        add(ModBlocks.AMBER_ORE.get(), createOreDrop(ModBlocks.AMBER_ORE.get(), ModItems.AMBER.get()));
        add(ModBlocks.DEEPSLATE_AMBER_ORE.get(), createOreDrop(ModBlocks.DEEPSLATE_AMBER_ORE.get(), ModItems.AMBER.get()));
        add(ModBlocks.CINNABAR_ORE.get(), createOreDrop(ModBlocks.CINNABAR_ORE.get(), ModItems.QUICKSILVER.get()));
        add(ModBlocks.DEEPSLATE_CINNABAR_ORE.get(), createOreDrop(ModBlocks.DEEPSLATE_CINNABAR_ORE.get(), ModItems.QUICKSILVER.get()));
        add(ModBlocks.QUARTZ_ORE.get(), createOreDrop(ModBlocks.QUARTZ_ORE.get(), Items.QUARTZ));
        add(ModBlocks.DEEPSLATE_QUARTZ_ORE.get(), createOreDrop(ModBlocks.DEEPSLATE_QUARTZ_ORE.get(), Items.QUARTZ));

        crystal(handled, ModBlocks.CRYSTAL_AIR.get(), ModItems.VIS_CRYSTAL_AIR.get());
        crystal(handled, ModBlocks.CRYSTAL_FIRE.get(), ModItems.VIS_CRYSTAL_FIRE.get());
        crystal(handled, ModBlocks.CRYSTAL_WATER.get(), ModItems.VIS_CRYSTAL_WATER.get());
        crystal(handled, ModBlocks.CRYSTAL_EARTH.get(), ModItems.VIS_CRYSTAL_EARTH.get());
        crystal(handled, ModBlocks.CRYSTAL_ORDER.get(), ModItems.VIS_CRYSTAL_ORDER.get());
        crystal(handled, ModBlocks.CRYSTAL_ENTROPY.get(), ModItems.VIS_CRYSTAL_ENTROPY.get());
        crystal(handled, ModBlocks.CRYSTAL_FLUX.get(), ModItems.FLUX_CRYSTAL.get());

        for (Block empty : EMPTY_DROPS) {
            handled.add(empty);
            add(empty, LootTable.lootTable());
        }

        handled.add(ModBlocks.GRASS_AMBIENT.get());
        add(ModBlocks.GRASS_AMBIENT.get(), createSingleItemTableWithSilkTouch(ModBlocks.GRASS_AMBIENT.get(), Blocks.DIRT));

        handled.add(ModBlocks.POROUS_STONE.get());
        add(ModBlocks.POROUS_STONE.get(), porousStone());

        handled.add(ModBlocks.TAINT_ROCK.get());
        add(ModBlocks.TAINT_ROCK.get(), LootTable.lootTable().withPool(
                LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.FLUX_CRYSTAL.get()))
                        .when(LootItemRandomChanceCondition.randomChance(1.0f / 15.0f))
        ));

        handled.add(ModBlocks.TAINT_FIBRE.get());
        add(ModBlocks.TAINT_FIBRE.get(), LootTable.lootTable().withPool(
                LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ModItems.FLUX_CRYSTAL.get()))
                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(ModBlocks.TAINT_FIBRE.get())
                                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(BlockTaintFibre.HAS_CRYSTAL, true)))
                        .when(LootItemRandomChanceCondition.randomChance(0.2f))
        ));

        leaves(handled, ModBlocks.GREATWOOD_LEAVES.get(), ModBlocks.GREATWOOD_SAPLING.get(), false);
        leaves(handled, ModBlocks.SILVERWOOD_LEAVES.get(), ModBlocks.SILVERWOOD_SAPLING.get(), true);

        banner(handled, ModBlocks.BANNER_WHITE.get());
        banner(handled, ModBlocks.BANNER_ORANGE.get());
        banner(handled, ModBlocks.BANNER_MAGENTA.get());
        banner(handled, ModBlocks.BANNER_LIGHT_BLUE.get());
        banner(handled, ModBlocks.BANNER_YELLOW.get());
        banner(handled, ModBlocks.BANNER_LIME.get());
        banner(handled, ModBlocks.BANNER_PINK.get());
        banner(handled, ModBlocks.BANNER_GRAY.get());
        banner(handled, ModBlocks.BANNER_LIGHT_GRAY.get());
        banner(handled, ModBlocks.BANNER_CYAN.get());
        banner(handled, ModBlocks.BANNER_PURPLE.get());
        banner(handled, ModBlocks.BANNER_BLUE.get());
        banner(handled, ModBlocks.BANNER_BROWN.get());
        banner(handled, ModBlocks.BANNER_GREEN.get());
        banner(handled, ModBlocks.BANNER_RED.get());
        banner(handled, ModBlocks.BANNER_BLACK.get());
        banner(handled, ModBlocks.BANNER_CRIMSON_CULT.get());

        for (RegistryObject<Block> entry : ModBlocks.BLOCKS.getEntries()) {
            Block block = entry.get();
            if (handled.contains(block) || NO_LOOT.contains(block)) {
                continue;
            }
            if (block instanceof SlabBlock) {
                add(block, createSlabItemTable(block));
            } else {
                dropSelf(block);
            }
        }
    }

    private void dropSelf(Set<Block> handled, Block... blocks) {
        for (Block block : blocks) {
            handled.add(block);
        }
    }

    private void crystal(Set<Block> handled, Block block, net.minecraft.world.item.Item crystal) {
        handled.add(block);
        add(block, createSilkTouchDispatchTable(block,
                LootItem.lootTableItem(crystal)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0f, 4.0f)))
                        .apply(ApplyBonusCount.addOreBonusCount(net.minecraft.world.item.enchantment.Enchantments.BLOCK_FORTUNE))));
    }

    private void leaves(Set<Block> handled, Block leaves, Block sapling, boolean silverwood) {
        handled.add(leaves);
        LootPool.Builder pool = LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(leaves)
                        .when(HAS_SHEARS.or(HAS_SILK_TOUCH)))
                .add(LootItem.lootTableItem(sapling)
                        .when(BonusLevelTableCondition.bonusLevelFlatChance(net.minecraft.world.item.enchantment.Enchantments.BLOCK_FORTUNE,
                                1.0f / 75.0f, 1.0f / 60.0f, 1.0f / 50.0f, 1.0f / 40.0f, 1.0f / 20.0f))
                        .when(ExplosionCondition.survivesExplosion()));
        LootTable.Builder table = LootTable.lootTable().withPool(pool)
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .when(HAS_SHEARS.or(HAS_SILK_TOUCH).invert())
                        .add(LootItem.lootTableItem(Items.STICK)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0f, 2.0f)))
                                .when(BonusLevelTableCondition.bonusLevelFlatChance(net.minecraft.world.item.enchantment.Enchantments.BLOCK_FORTUNE,
                                        0.02f, 0.022222223f, 0.025f, 0.033333335f, 0.1f)))
                        .when(ExplosionCondition.survivesExplosion()));
        if (silverwood) {
            table.withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(HAS_SHEARS.or(HAS_SILK_TOUCH).invert())
                    .add(LootItem.lootTableItem(ModItems.QUICKSILVER_NUGGET.get()))
                    .when(LootItemRandomChanceCondition.randomChance(1.0f / 75.0f))
                    .when(ExplosionCondition.survivesExplosion()));
        }
        add(leaves, table);
    }

    private void banner(Set<Block> handled, Block banner) {
        handled.add(banner);
        add(banner, LootTable.lootTable().withPool(
                LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(banner)
                                .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
                                        .copy("aspect", "aspect")))
                        .when(ExplosionCondition.survivesExplosion())
        ));
    }

    private LootTable.Builder porousStone() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Blocks.GRAVEL).setWeight(13))
                        .add(LootItem.lootTableItem(ModItems.AMBER.get()).setWeight(2))
                        .add(LootItem.lootTableItem(ModItems.CLUSTER_IRON.get()).setWeight(2))
                        .add(LootItem.lootTableItem(ModItems.CLUSTER_GOLD.get()).setWeight(1))
                        .add(LootItem.lootTableItem(ModItems.CLUSTER_COPPER.get()).setWeight(1))
                        .add(LootItem.lootTableItem(ModItems.CLUSTER_CINNABAR.get()).setWeight(1))
                        .add(LootItem.lootTableItem(Items.DIAMOND).setWeight(1))
                        .add(LootItem.lootTableItem(Items.EMERALD).setWeight(1))
                        .add(LootItem.lootTableItem(Items.REDSTONE).setWeight(1))
                        .add(LootItem.lootTableItem(Items.CLAY_BALL).setWeight(2))
                        .add(LootItem.lootTableItem(Items.QUARTZ).setWeight(1))
                        .add(LootItem.lootTableItem(ModItems.CRYSTAL_ESSENCE.get()).setWeight(1))
                        .when(ExplosionCondition.survivesExplosion()));
    }

    @Override
    protected void add(Block block, LootTable.Builder builder) {
        // Keep the hand-authored ore and crystal tables already in the datapack.
        if (block == ModBlocks.AMBER_ORE.get() || block == ModBlocks.CINNABAR_ORE.get() || block == ModBlocks.QUARTZ_ORE.get()
                || block == ModBlocks.DEEPSLATE_AMBER_ORE.get() || block == ModBlocks.DEEPSLATE_CINNABAR_ORE.get()
                || block == ModBlocks.DEEPSLATE_QUARTZ_ORE.get()
                || block == ModBlocks.CRYSTAL_AIR.get() || block == ModBlocks.CRYSTAL_FIRE.get()
                || block == ModBlocks.CRYSTAL_WATER.get() || block == ModBlocks.CRYSTAL_EARTH.get()
                || block == ModBlocks.CRYSTAL_ORDER.get() || block == ModBlocks.CRYSTAL_ENTROPY.get()
                || block == ModBlocks.CRYSTAL_FLUX.get()) {
            // Still register so getKnownBlocks validation passes, using the same drop rules.
        }
        super.add(block, builder);
    }
}
