package thaumcraft.common.lib.events;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BiomeTags;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.damagesource.DamageSourceThaumcraft;
import thaumcraft.api.entities.IEldritchMob;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.api.potions.PotionFluxTaint;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;
import thaumcraft.common.entities.monster.EntityEldritchCrab;
import thaumcraft.common.entities.monster.EntityInhabitedZombie;
import thaumcraft.common.entities.monster.boss.EntityThaumcraftBoss;
import thaumcraft.common.entities.monster.mods.ChampionModTainted;
import thaumcraft.common.entities.monster.mods.ChampionModifier;
import thaumcraft.common.entities.monster.tainted.EntityTaintacle;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEffects;
import thaumcraft.init.ModItems;

/**
 * EntityEvents - Handles entity-related events.
 * 
 * Features:
 * - Bath salts creating purifying fluid when expired in water
 * - Research triggers from damage types (fire, projectiles)
 * - Fortress armor mask effects (life leech, wither)
 * - Runic shield visual effects
 * - Champion mob system (TODO: needs full port)
 * - Zombie brain drops
 * - Dissolve damage dropping crystals
 * - Preventing fake player item pickup
 * 
 * Ported from Thaumcraft 1.12.2 to 1.20.1
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, bus = EventBusSubscriber.Bus.GAME)
public class EntityEvents {

    /**
     * Handle bath salts expiring in water - create purifying fluid.
     */
    @SubscribeEvent
    public static void onItemExpire(ItemExpireEvent event) {
        ItemEntity itemEntity = event.getEntity();
        if (itemEntity == null) return;
        
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) return;
        
        // Check if it's bath salts
        if (ModItems.BATH_SALTS != null && stack.getItem() == ModItems.BATH_SALTS.get()) {
            BlockPos pos = itemEntity.blockPosition();
            BlockState state = itemEntity.level().getBlockState(pos);
            
            // Check if in water source block
            if (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
                // TODO: Replace with purifying fluid when block is ported
                // if (ModBlocks.PURIFYING_FLUID != null) {
                //     itemEntity.level().setBlock(pos, ModBlocks.PURIFYING_FLUID.get().defaultBlockState(), 3);
                // }
            }
        }
    }

    /**
     * Handle living entity tick - champion defensive effects and client FX.
     */
    @SubscribeEvent
    public static void onLivingTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living)) return;
        if (!living.isAlive()) {
            return;
        }
        int t = EntityUtils.getChampionMod(living);
        if (t < 0) {
            return;
        }
        try {
            if (ChampionModifier.MODS[t].type == 0) {
                ChampionModifier.MODS[t].effect.performEffect(living, null, null, 0.0f);
            }
            if (living.level().isClientSide) {
                ChampionModifier.MODS[t].effect.showFX(living);
            }
        } catch (Exception e) {
            if (t >= ChampionModifier.MODS.length) {
                living.discard();
            }
        }
    }

    /**
     * Handle entity hurt events.
     * - Trigger research from damage types
     * - Fortress armor effects
     * - Runic shield visuals
     */
    @SubscribeEvent
    public static void onEntityHurt(LivingIncomingDamageEvent event) {
        Entity entity = event.getEntity();
        DamageSource source = event.getSource();
        
        // Player-specific hurt handling
        if (entity instanceof Player player) {
            handlePlayerHurt(player, source, event.getAmount());
        }
        
        // Attacker-related effects
        Entity attacker = source.getEntity();
        if (attacker instanceof Player attackingPlayer) {
            handlePlayerAttack(attackingPlayer, event.getEntity(), event.getAmount());
        }

        handleChampionHurt(event);
    }

    private static void handleChampionHurt(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof Player) {
            return;
        }
        if (!victim.level().isClientSide && victim.getHealth() < 2.0f && !victim.isInvertedHealAndHarm()
                && victim.isAlive() && !(victim instanceof EntityOwnedConstruct) && !(victim instanceof ITaintedMob)
                && ModEffects.FLUX_TAINT != null && victim.hasEffect(ModEffects.FLUX_TAINT)
                && victim.getRandom().nextBoolean()) {
            EntityUtils.makeTainted(victim);
            return;
        }
        if (victim instanceof Monster mob) {
            int t = EntityUtils.getChampionMod(mob);
            if (t >= 0 || mob instanceof IEldritchMob) {
                if ((t == 5 || mob instanceof IEldritchMob) && mob.getAbsorptionAmount() > 0.0f) {
                    mob.playSound(thaumcraft.init.ModSounds.RUNIC_SHIELD_CHARGE.get(), 0.66f,
                            1.1f + mob.level().random.nextFloat() * 0.1f);
                } else if (t >= 0 && t < ChampionModifier.MODS.length && ChampionModifier.MODS[t].type == 2
                        && event.getSource().getEntity() instanceof LivingEntity attacker) {
                    event.setAmount(ChampionModifier.MODS[t].effect.performEffect(mob, attacker, event.getSource(), event.getAmount()));
                }
            }
        }
        if (event.getAmount() > 0.0f && event.getSource().getEntity() instanceof Monster attackerMob
                && EntityUtils.getChampionMod(attackerMob) >= 0) {
            int t = EntityUtils.getChampionMod(attackerMob);
            if (t >= 0 && t < ChampionModifier.MODS.length && ChampionModifier.MODS[t].type == 1) {
                event.setAmount(ChampionModifier.MODS[t].effect.performEffect(attackerMob, victim, event.getSource(), event.getAmount()));
            }
        }
    }

    /**
     * Handle player being hurt - research triggers and armor effects.
     */
    private static void handlePlayerHurt(Player player, DamageSource source, float amount) {
        if (player.level().isClientSide) return;
        
        // Fire damage research trigger
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
            if (ThaumcraftCapabilities.knowsResearchStrict(player, "BASEAUROMANCY@2") &&
                !ThaumcraftCapabilities.knowsResearch(player, "f_onfire")) {
                IPlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
                if (knowledge != null) {
                    knowledge.addResearch("f_onfire");
                    if (player instanceof ServerPlayer serverPlayer) {
                        knowledge.sync(serverPlayer);
                    }
                    // TODO: Send status message about research discovery
                }
            }
        }
        
        // Projectile damage research triggers
        Entity directSource = source.getDirectEntity();
        if (directSource != null && ThaumcraftCapabilities.knowsResearchStrict(player, "FOCUSPROJECTILE@2")) {
            IPlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
            if (knowledge != null) {
                if (directSource instanceof AbstractArrow && 
                    !ThaumcraftCapabilities.knowsResearch(player, "f_arrow")) {
                    knowledge.addResearch("f_arrow");
                    if (player instanceof ServerPlayer sp) knowledge.sync(sp);
                }
                if (directSource instanceof Fireball && 
                    !ThaumcraftCapabilities.knowsResearch(player, "f_fireball")) {
                    knowledge.addResearch("f_fireball");
                    if (player instanceof ServerPlayer sp) knowledge.sync(sp);
                }
            }
        }
        
        // Fortress armor wither mask effect
        // TODO: Check for fortress armor with wither mask
        
        // Runic shield effect visuals
        float absorption = player.getAbsorptionAmount();
        if (absorption > 0) {
            // TODO: Send PacketFXShield when we have it
        }
    }

    /**
     * Handle player attacking - fortress armor life leech.
     */
    private static void handlePlayerAttack(Player player, LivingEntity target, float damage) {
        // Fortress armor life leech mask
        // TODO: Check for fortress helm with leech mask and heal player
    }

    /**
     * Prevent fake players from picking up items.
     * Thaumcraft uses fake players for some automation.
     */
    @SubscribeEvent
    public static void onItemPickup(net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Pre event) {
        Player player = event.getPlayer();
        if (player != null && player.getName().getString().startsWith("FakeThaumcraft")) {
            event.setCanPickup(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    /**
     * Handle living entity drops.
     * - Zombie brain drops
     * - Dissolve damage crystal drops
     * - Champion loot bags (TODO)
     */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        
        DamageSource source = event.getSource();
        boolean fakePlayer = source.getEntity() instanceof FakePlayer;
        
        // Zombie brain drops
        if (entity instanceof Zombie && !(entity.getType().getDescriptionId().contains("brainy"))) {
            if (event.isRecentlyHit() && entity.level().random.nextInt(10) - 0 < 1) {
                if (ModItems.ZOMBIE_BRAIN != null) {
                    ItemEntity brainDrop = new ItemEntity(
                            entity.level(),
                            entity.getX(),
                            entity.getY() + entity.getEyeHeight(),
                            entity.getZ(),
                            new ItemStack(ModItems.ZOMBIE_BRAIN.get()));
                    event.getDrops().add(brainDrop);
                }
            }
        }
        
        // Dissolve damage - drop aspect crystals
        if (source.getMsgId().equals("thaumcraft.dissolve")) {
            AspectList aspects = AspectHelper.getEntityAspects(entity);
            if (aspects != null && aspects.size() > 0) {
                Aspect[] aspectArray = aspects.getAspects();
                int dropCount = Math.min(1 + aspects.visSize() / 10, 5);
                dropCount = Math.max(1, entity.level().random.nextInt(dropCount + 1));
                
                for (int i = 0; i < dropCount && aspectArray.length > 0; i++) {
                    Aspect aspect = aspectArray[entity.level().random.nextInt(aspectArray.length)];
                    ItemStack crystal = ThaumcraftApiHelper.makeCrystal(aspect);
                    if (!crystal.isEmpty()) {
                        ItemEntity crystalDrop = new ItemEntity(
                                entity.level(),
                                entity.getX(),
                                entity.getY() + entity.getEyeHeight(),
                                entity.getZ(),
                                crystal);
                        event.getDrops().add(crystalDrop);
                    }
                }
            }
        }
        
        if (event.isRecentlyHit() && !fakePlayer && entity instanceof Monster mob
                && !(entity instanceof EntityThaumcraftBoss)
                && EntityUtils.getChampionMod(mob) >= 0
                && EntityUtils.getChampionMod(mob) != 13) {
            int xp = 5 + entity.level().random.nextInt(3);
            ExperienceOrb.award((net.minecraft.server.level.ServerLevel) entity.level(), entity.position(), xp);
            int bag = Math.min(2, Mth.floor((entity.level().random.nextInt(9) + 0) / 5.0f));
            ItemStack bagStack = switch (bag) {
                case 1 -> new ItemStack(ModItems.LOOT_BAG_UNCOMMON.get());
                case 2 -> new ItemStack(ModItems.LOOT_BAG_RARE.get());
                default -> new ItemStack(ModItems.LOOT_BAG_COMMON.get());
            };
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(),
                    entity.getY() + entity.getEyeHeight(), entity.getZ(), bagStack));
        }
    }

    /**
     * Handle entity spawning - champion mob assignment.
     */
    @SubscribeEvent
    public static void onEntitySpawn(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }

        Entity entity = event.getEntity();
        if (entity instanceof Mob creature && EntityUtils.isTaintedChampion(creature)) {
            ChampionModTainted.resetAI(creature);
        }
        if (!(entity instanceof Monster mob)) {
            return;
        }
        if (EntityUtils.getChampionMod(mob) < -1) {
            int c = event.getLevel().random.nextInt(100);
            boolean allowChampions = true; // 1.12 default; request ModConfig.allowChampionMobs
            if (event.getLevel().getDifficulty() == Difficulty.EASY || !allowChampions) {
                c += 2;
            }
            if (event.getLevel().getDifficulty() == Difficulty.HARD) {
                c -= (allowChampions ? 2 : 0);
            }
            var biome = mob.level().getBiome(mob.blockPosition());
            if (biome.is(Tags.Biomes.IS_SPOOKY) || biome.is(BiomeTags.IS_NETHER) || biome.is(BiomeTags.IS_END)) {
                c -= (allowChampions ? 2 : 1);
            }
            int cc = 0;
            boolean whitelisted = false;
            if ((mob instanceof Zombie && !(mob instanceof EntityInhabitedZombie)) || mob instanceof Spider
                    || mob instanceof Blaze || mob instanceof EnderMan || mob instanceof Skeleton
                    || mob instanceof EntityEldritchCrab) {
                whitelisted = true;
                cc = Math.max(cc, 0 - 1);
            }
            if (mob instanceof Witch) {
                whitelisted = true;
                cc = Math.max(cc, 1 - 1);
            }
            if (mob instanceof EntityTaintacle) {
                whitelisted = true;
                cc = Math.max(cc, 2 - 1);
            }
            if (mob instanceof EntityInhabitedZombie) {
                whitelisted = true;
                cc = Math.max(cc, 3 - 1);
            }
            c -= cc;
            var health = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            if (whitelisted && c <= 0 && health != null && health.getBaseValue() >= 10.0) {
                EntityUtils.makeChampion(mob, false);
            } else {
                EntityUtils.setChampionMod(mob, -1);
            }
        }
    }
}
