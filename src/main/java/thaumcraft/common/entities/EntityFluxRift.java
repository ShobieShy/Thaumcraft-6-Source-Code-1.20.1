package thaumcraft.common.entities;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.capabilities.IPlayerWarp;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusMediumRoot;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.entities.monster.EntityWisp;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeedPrime;
import thaumcraft.common.entities.projectile.EntityCausalityCollapser;
import thaumcraft.common.items.casters.foci.FocusEffectFlux;
import thaumcraft.common.items.casters.foci.FocusMediumCloud;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.fx.PacketFXBlockBamf;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModEffects;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Flux rift: a tear caused by excess aura flux.
 *
 * Server owns growth, collapse, flux absorption, and event spawning.
 * Client rebuilds the jagged shape from synched seed/size and plays local particles.
 */
public class EntityFluxRift extends Entity {

    private static final EntityDataAccessor<Integer> DATA_SEED =
            SynchedEntityData.defineId(EntityFluxRift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SIZE =
            SynchedEntityData.defineId(EntityFluxRift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_STABILITY =
            SynchedEntityData.defineId(EntityFluxRift.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_COLLAPSE =
            SynchedEntityData.defineId(EntityFluxRift.class, EntityDataSerializers.BOOLEAN);

    private static final List<FluxEvent> EVENTS = List.of(
            new FluxEvent(0, 50, 5, true),
            new FluxEvent(1, 10, 0, false),
            new FluxEvent(2, 20, 10, true),
            new FluxEvent(3, 20, 10, true),
            new FluxEvent(4, 1, 0, true)
    );

    private int maxSize = 0;
    private int lastSize = -1;
    private int lastSeed = Integer.MIN_VALUE;

    public ArrayList<Vec3> points = new ArrayList<>();
    public ArrayList<Float> pointsWidth = new ArrayList<>();

    public List<Vec3> getPoints() {
        return points;
    }

    public List<Float> getPointWidths() {
        return pointsWidth;
    }

    public EntityFluxRift(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public EntityFluxRift(Level level) {
        this(ModEntities.FLUX_RIFT.get(), level);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(DATA_SEED, 0);
        builder.define(DATA_SIZE, 5);
        builder.define(DATA_STABILITY, 0.0f);
        builder.define(DATA_COLLAPSE, false);
    }

    public int getRiftSeed() {
        return this.entityData.get(DATA_SEED);
    }

    public void setRiftSeed(int seed) {
        this.entityData.set(DATA_SEED, seed);
        recalculateShape();
    }

    public int getRiftSize() {
        return this.entityData.get(DATA_SIZE);
    }

    public void setRiftSize(int size) {
        this.entityData.set(DATA_SIZE, size);
        recalculateShape();
    }

    public float getRiftStability() {
        return this.entityData.get(DATA_STABILITY);
    }

    public void setRiftStability(float stability) {
        this.entityData.set(DATA_STABILITY, Mth.clamp(stability, -100.0f, 100.0f));
    }

    public boolean getCollapse() {
        return isCollapsing();
    }

    public boolean isCollapsing() {
        return this.entityData.get(DATA_COLLAPSE);
    }

    public void setCollapse(boolean collapse) {
        setCollapsing(collapse);
    }

    public void setCollapsing(boolean collapse) {
        if (collapse) {
            this.maxSize = getRiftSize();
        }
        this.entityData.set(DATA_COLLAPSE, collapse);
    }

    /** Stabilizer pulse from 1.12: +0.125 stability. */
    public void addStability() {
        addStability(0.125f);
    }

    public void addStability(float amount) {
        setRiftStability(getRiftStability() + amount);
    }

    public EnumStability getStability() {
        float stability = getRiftStability();
        if (stability > 50.0f) {
            return EnumStability.VERY_STABLE;
        }
        if (stability >= 0.0f) {
            return EnumStability.STABLE;
        }
        if (stability > -25.0f) {
            return EnumStability.UNSTABLE;
        }
        return EnumStability.VERY_UNSTABLE;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SIZE.equals(key) || DATA_SEED.equals(key)) {
            recalculateShape();
        }
    }

    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        if (this.entityData != null && getRiftSeed() != 0) {
            recalculateShape();
        }
    }

    private void recalculateShape() {
        calcSteps(points, pointsWidth, new Random(getRiftSeed()));
        lastSize = getRiftSize();
        lastSeed = getRiftSeed();

        if (points.isEmpty()) {
            setBoundingBox(new AABB(getX() - 1, getY() - 1, getZ() - 1, getX() + 1, getY() + 1, getZ() + 1));
            return;
        }

        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;

        for (Vec3 v : points) {
            minX = Math.min(minX, v.x);
            maxX = Math.max(maxX, v.x);
            minY = Math.min(minY, v.y);
            maxY = Math.max(maxY, v.y);
            minZ = Math.min(minZ, v.z);
            maxZ = Math.max(maxZ, v.z);
        }

        setBoundingBox(new AABB(
                getX() + minX, getY() + minY, getZ() + minZ,
                getX() + maxX, getY() + maxY, getZ() + maxZ));
    }

    private void calcSteps(ArrayList<Vec3> pp, ArrayList<Float> ww, Random rr) {
        pp.clear();
        ww.clear();

        Vec3 right = new Vec3(rr.nextGaussian(), rr.nextGaussian(), rr.nextGaussian()).normalize();
        Vec3 left = right.scale(-1.0);
        Vec3 lr = Vec3.ZERO;
        Vec3 ll = Vec3.ZERO;

        int steps = Mth.ceil(getRiftSize() / 3.0f);
        float girth = getRiftSize() / 300.0f;
        double angle = 0.33;
        float dec = steps == 0 ? 0.0f : girth / steps;

        for (int a = 0; a < steps; ++a) {
            girth -= dec;

            right = right.xRot((float) (rr.nextGaussian() * angle)).yRot((float) (rr.nextGaussian() * angle));
            lr = lr.add(right.scale(0.2));
            pp.add(lr);
            ww.add(girth);

            left = left.xRot((float) (rr.nextGaussian() * angle)).yRot((float) (rr.nextGaussian() * angle));
            ll = ll.add(left.scale(0.2));
            pp.add(0, ll);
            ww.add(0, girth);
        }

        lr = lr.add(right.scale(0.1));
        pp.add(lr);
        ww.add(0.0f);

        ll = ll.add(left.scale(0.1));
        pp.add(0, ll);
        ww.add(0, 0.0f);
    }

    @Override
    public void tick() {
        super.tick();

        if (lastSize != getRiftSize() || lastSeed != getRiftSeed()) {
            recalculateShape();
        }

        if (!level().isClientSide) {
            serverTick();
        } else {
            clientTick();
        }
    }

    private void serverTick() {
        if (getRiftSeed() == 0) {
            setRiftSeed(random.nextInt());
        }

        collapseIfCausalityCollapserNearby();

        if (!points.isEmpty() && points.size() > 1) {
            int pi = random.nextInt(points.size() - 1);
            Vec3 v1 = points.get(pi).add(getX(), getY(), getZ());
            Vec3 v2 = points.get(pi + 1).add(getX(), getY(), getZ());

            BlockHitResult hit = level().clip(new ClipContext(v1, v2,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = hit.getBlockPos();
                BlockState state = level().getBlockState(pos);
                if (!state.isAir() && state.getDestroySpeed(level(), pos) >= 0.0f) {
                    level().levelEvent(2001, pos, Block.getId(state));
                    level().removeBlock(pos, false);
                }
            }

            AABB hitBox = new AABB(v1.x - 0.5, v1.y - 0.5, v1.z - 0.5, v1.x + 0.5, v1.y + 0.5, v1.z + 0.5);
            for (Entity e : level().getEntities(this, hitBox)) {
                if (!e.isAlive()) {
                    continue;
                }
                if (e instanceof Player player && player.isCreative()) {
                    continue;
                }
                e.hurt(damageSources().fellOutOfWorld(), 2.0f);
                if (e instanceof ItemEntity) {
                    e.discard();
                }
            }
        }

        if (points.size() < 3 && !isCollapsing()) {
            setCollapsing(true);
        }

        if (isCollapsing()) {
            setRiftSize(getRiftSize() - 1);

            if (random.nextBoolean()) {
                AuraHelper.addVis(level(), blockPosition(), 1.0f);
            } else {
                AuraHelper.polluteAura(level(), blockPosition(), 1.0f, false);
            }

            if (random.nextInt(10) == 0) {
                level().explode(this,
                        getX() + random.nextGaussian() * 2.0,
                        getY() + random.nextGaussian() * 2.0,
                        getZ() + random.nextGaussian() * 2.0,
                        random.nextFloat() / 2.0f, Level.ExplosionInteraction.NONE);
            }

            if (getRiftSize() <= 1) {
                completeCollapse();
                return;
            }
        }

        if (tickCount % 120 == 0) {
            setRiftStability(getRiftStability() - 0.2f);
        }

        if (tickCount % 600 == getId() % 600) {
            float flux = AuraHandler.getFlux(level(), blockPosition());
            double sizeThreshold = Math.sqrt(getRiftSize() * 2.0);
            if (flux >= sizeThreshold && getRiftSize() < 100 && getStability() != EnumStability.VERY_STABLE) {
                AuraHandler.drainFlux(level(), blockPosition(), (float) sizeThreshold, false);
                setRiftSize(getRiftSize() + 1);
            }

            if (getRiftStability() < 0.0f && random.nextInt(1000) < Math.abs(getRiftStability()) + getRiftSize()) {
                executeRiftEvent();
            }
        }

        if (!isRemoved() && tickCount % 300 == 0) {
            playSound(ModSounds.EVIL_PORTAL.get(),
                    (float) (0.15 + random.nextGaussian() * 0.066),
                    (float) (0.75 + random.nextGaussian() * 0.1));
        }
    }

    private void collapseIfCausalityCollapserNearby() {
        if (isCollapsing()) {
            return;
        }
        List<EntityCausalityCollapser> collapsers = level().getEntitiesOfClass(
                EntityCausalityCollapser.class, getBoundingBox().inflate(3.0));
        if (!collapsers.isEmpty()) {
            setCollapsing(true);
        }
    }

    private void clientTick() {
        if (points.isEmpty() || points.size() <= 2) {
            return;
        }

        if (!isCollapsing() && getRiftStability() < 0.0f && random.nextInt(150) < Math.abs(getRiftStability())) {
            int pi = 1 + random.nextInt(points.size() - 2);
            Vec3 v = points.get(pi).add(getX(), getY(), getZ());
            level().addParticle(ParticleTypes.WITCH, v.x, v.y, v.z, 0.0, 0.0, 0.0);
        }

        if (isCollapsing()) {
            int pi = 1 + random.nextInt(points.size() - 2);
            Vec3 v = points.get(pi).add(getX(), getY(), getZ());
            level().addParticle(ParticleTypes.SMOKE, v.x, v.y, v.z,
                    random.nextGaussian() * 0.1, random.nextGaussian() * 0.1, random.nextGaussian() * 0.1);
        }
    }

    private void executeRiftEvent() {
        FluxEvent chosen = chooseEvent();
        if (chosen == null) {
            return;
        }
        if (!chosen.nearTaintAllowed && TaintHelper.isNearTaintSeed(level(), blockPosition())) {
            return;
        }

        boolean didit = false;
        switch (chosen.event) {
            case 0 -> {
                EntityWisp wisp = new EntityWisp(ModEntities.WISP.get(), level());
                wisp.moveTo(getX() + random.nextGaussian() * 5.0,
                        getY() + random.nextGaussian() * 5.0,
                        getZ() + random.nextGaussian() * 5.0, 0.0f, 0.0f);
                if (random.nextInt(5) == 0) {
                    wisp.setWispType(Aspect.FLUX.getTag());
                }
                if (wisp.checkSpawnRules(level(), MobSpawnType.MOB_SUMMONED) && level().addFreshEntity(wisp)) {
                    didit = true;
                }
            }
            case 1 -> {
                EntityTaintSeedPrime seed = new EntityTaintSeedPrime(ModEntities.TAINT_SEED_PRIME.get(), level());
                seed.moveTo((int) (getX() + random.nextGaussian() * 5.0) + 0.5,
                        (int) (getY() + random.nextGaussian() * 5.0),
                        (int) (getZ() + random.nextGaussian() * 5.0) + 0.5,
                        random.nextInt(360), 0.0f);
                if (seed.checkSpawnRules(level(), MobSpawnType.MOB_SUMMONED) && level().addFreshEntity(seed)) {
                    didit = true;
                    seed.boost = getRiftSize();
                    AuraHelper.polluteAura(level(), blockPosition(), getRiftSize() / 2.0f, true);
                    discard();
                }
            }
            case 2 -> {
                List<LivingEntity> targets = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16.0));
                if (!targets.isEmpty()) {
                    didit = true;
                    for (LivingEntity target : targets) {
                        if (target instanceof Player player) {
                            player.displayClientMessage(Component.translatable("tc.fluxevent.2")
                                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
                        }
                        MobEffectInstance effect = new MobEffectInstance(ModEffects.INFECTIOUS_VIS_EXHAUST.get(), 3000, 2);
                        effect.setCurativeItems(List.<ItemStack>of());
                        target.addEffect(effect);
                    }
                }
            }
            case 3 -> {
                // FocusEngine is present and can cast; 1.12 did not award stability for this event.
                Player target = level().getNearestPlayer(this, 16.0);
                if (target != null) {
                    FocusPackage pack = new FocusPackage(target);
                    FocusMediumRoot root = new FocusMediumRoot();
                    root.setupFromCasterToTarget(target, target, 0.5);
                    pack.addNode(root);
                    FocusMediumCloud cloud = new FocusMediumCloud();
                    cloud.initialize();
                    if (cloud.getSetting("radius") != null) {
                        cloud.getSetting("radius").setValue(Mth.nextInt(random, 1, 3));
                    }
                    if (cloud.getSetting("duration") != null) {
                        int minDuration = Math.max(5, Math.min(getRiftSize() / 2, 30));
                        int maxDuration = Math.max(minDuration, Math.min(getRiftSize(), 30));
                        cloud.getSetting("duration").setValue(Mth.nextInt(random, minDuration, maxDuration));
                    }
                    pack.addNode(cloud);
                    FocusEffectFlux flux = new FocusEffectFlux();
                    flux.initialize();
                    pack.addNode(flux);
                    FocusEngine.castFocusPackage(target, pack, true);
                }
            }
            default -> setCollapsing(true);
        }

        if (didit) {
            setRiftStability(getRiftStability() + chosen.cost);
        }
    }

    private FluxEvent chooseEvent() {
        int total = 0;
        for (FluxEvent event : EVENTS) {
            total += event.weight;
        }
        int roll = random.nextInt(total);
        int cursor = 0;
        for (FluxEvent event : EVENTS) {
            cursor += event.weight;
            if (roll < cursor) {
                return event;
            }
        }
        return EVENTS.get(EVENTS.size() - 1);
    }

    private void completeCollapse() {
        int dropAmount = (int) Math.sqrt(maxSize);

        if (random.nextInt(100) < dropAmount) {
            spawnAtLocation(new ItemStack(ModItems.PRIMORDIAL_PEARL.get()));
        }

        for (int i = 0; i < dropAmount; i++) {
            spawnAtLocation(new ItemStack(ModItems.VOID_SEED.get()));
        }

        if (level() instanceof ServerLevel serverLevel) {
            PacketHandler.sendToNear(
                    new PacketFXBlockBamf(getX(), getY(), getZ(), 0, true, true, null),
                    new PacketHandler.TargetPoint(getX(), getY(), getZ(), 64.0, serverLevel.dimension()));
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        }

        List<LivingEntity> nearby = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(32.0));
        switch (getStability()) {
            case VERY_UNSTABLE:
                for (LivingEntity entity : nearby) {
                    int duration = collapseDuration(entity, 120.0);
                    if (duration > 0) {
                        entity.addEffect(new MobEffectInstance(ModEffects.FLUX_TAINT.get(), duration * 20, 0));
                    }
                }
                // fall through
            case UNSTABLE:
                for (LivingEntity entity : nearby) {
                    int duration = collapseDuration(entity, 300.0);
                    if (duration > 0) {
                        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration * 20, 0));
                    }
                }
                // fall through
            case STABLE:
                for (LivingEntity entity : nearby) {
                    if (entity instanceof Player player) {
                        int warp = collapseDuration(player, 25.0);
                        if (warp > 0) {
                            ThaumcraftApi.internalMethods.addWarpToPlayer(player, warp, IPlayerWarp.EnumWarpType.NORMAL);
                            ThaumcraftApi.internalMethods.addWarpToPlayer(player, warp, IPlayerWarp.EnumWarpType.TEMPORARY);
                        }
                    }
                }
                break;
            case VERY_STABLE:
                break;
        }

        discard();
    }

    /**
     * Falloff across the 32-block collapse radius. 1.12 divided distance-squared by 32,
     * which zeroed the effect past ~5.6 blocks; this uses 32^2 so the searched radius applies.
     */
    private int collapseDuration(LivingEntity entity, double scale) {
        return (int) ((1.0 - entity.distanceToSqr(this) / 1024.0) * scale);
    }

    public static void createRift(Level level, BlockPos pos) {
        if (level.isClientSide) {
            return;
        }

        pos = pos.offset(level.random.nextInt(16), 0, level.random.nextInt(16));
        BlockPos spawnPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);

        if (!level.dimensionType().hasSkyLight()) {
            spawnPos = new BlockPos(spawnPos.getX(), 10, spawnPos.getZ());
            while (!level.getBlockState(spawnPos).isAir()) {
                spawnPos = spawnPos.above(level.random.nextInt(5) + 1);
                if (spawnPos.getY() > level.getMaxBuildHeight() - 5) {
                    return;
                }
            }
        }

        if (spawnPos.getY() >= level.getMaxBuildHeight() - 4) {
            return;
        }

        List<EntityFluxRift> nearbyRifts = level.getEntitiesOfClass(EntityFluxRift.class, new AABB(spawnPos).inflate(32.0));
        if (!nearbyRifts.isEmpty()) {
            return;
        }

        float flux = AuraHandler.getFlux(level, spawnPos);
        double size = Math.sqrt(flux * 3.0);
        if (size <= 5.0) {
            return;
        }

        EntityFluxRift rift = new EntityFluxRift(level);
        rift.setRiftSeed(level.random.nextInt());
        rift.moveTo(spawnPos.getX() + 0.5, spawnPos.getY() + 0.5, spawnPos.getZ() + 0.5,
                level.random.nextFloat() * 360.0f, 0.0f);
        rift.setRiftSize((int) size);

        if (level.addFreshEntity(rift)) {
            AuraHandler.drainFlux(level, spawnPos, (float) size, false);
            AABB notice = new AABB(spawnPos).inflate(32.0);
            for (Player player : level.getEntitiesOfClass(Player.class, notice)) {
                if (!ThaumcraftCapabilities.isResearchKnown(player, "f_toomuchflux")) {
                    player.displayClientMessage(Component.translatable("tc.fluxevent.3")
                            .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
                    ThaumcraftApi.internalMethods.completeResearch(player, "f_toomuchflux");
                }
            }
        }
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        // Rifts stay where they spawned.
    }

    @Override
    public void push(double x, double y, double z) {
        // Rifts cannot be pushed.
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public void setSecondsOnFire(int seconds) {
        // Rifts cannot burn.
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        maxSize = tag.getInt("MaxSize");
        setRiftSize(tag.getInt("RiftSize"));
        setRiftSeed(tag.getInt("RiftSeed"));
        if (tag.contains("Stability", Tag.TAG_FLOAT) || tag.contains("Stability", Tag.TAG_DOUBLE)) {
            setRiftStability(tag.getFloat("Stability"));
        } else {
            // 1.12 wrote a float but read it back as an int.
            setRiftStability(tag.getInt("Stability"));
        }
        boolean collapse = tag.contains("collapse") ? tag.getBoolean("collapse") : tag.getBoolean("Collapse");
        // Keep saved MaxSize; setCollapsing(true) would overwrite it with the current size.
        this.entityData.set(DATA_COLLAPSE, collapse);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("MaxSize", maxSize);
        tag.putInt("RiftSize", getRiftSize());
        tag.putInt("RiftSeed", getRiftSeed());
        tag.putFloat("Stability", getRiftStability());
        tag.putBoolean("collapse", isCollapsing());
        tag.putBoolean("Collapse", isCollapsing());
    }

    public enum EnumStability {
        VERY_STABLE,
        STABLE,
        UNSTABLE,
        VERY_UNSTABLE
    }

    private record FluxEvent(int event, int weight, int cost, boolean nearTaintAllowed) {
    }
}
