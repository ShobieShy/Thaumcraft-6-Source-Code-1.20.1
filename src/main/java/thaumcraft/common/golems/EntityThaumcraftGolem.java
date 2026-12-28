package thaumcraft.common.golems;

import thaumcraft.common.lib.utils.ItemStackData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.parts.GolemAddon;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.api.golems.parts.GolemHead;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;
import thaumcraft.common.golems.ai.GolemAirPathNavigation;
import thaumcraft.common.golems.ai.GolemFollowOwnerGoal;
import thaumcraft.common.golems.ai.GolemGotoBlockGoal;
import thaumcraft.common.golems.ai.GolemGotoEntityGoal;
import thaumcraft.common.golems.ai.GolemGotoHomeGoal;
import thaumcraft.common.golems.ai.GolemGroundPathNavigation;
import thaumcraft.common.golems.ai.GolemOwnerHurtByTargetGoal;
import thaumcraft.common.golems.ai.GolemOwnerHurtTargetGoal;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.capabilities.ThaumcraftCapabilities;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

import javax.annotation.Nullable;
import java.nio.ByteBuffer;

/**
 * Modular Thaumcraft golem assembled from material, head, arms, legs, and addon.
 */
public class EntityThaumcraftGolem extends EntityOwnedConstruct implements IGolemAPI, RangedAttackMob {

    private static final EntityDataAccessor<Integer> DATA_PROPS1 =
            SynchedEntityData.defineId(EntityThaumcraftGolem.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PROPS2 =
            SynchedEntityData.defineId(EntityThaumcraftGolem.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PROPS3 =
            SynchedEntityData.defineId(EntityThaumcraftGolem.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_CLIMBING =
            SynchedEntityData.defineId(EntityThaumcraftGolem.class, EntityDataSerializers.BYTE);

    private static final byte FLAG_FOLLOWING = 0x02;
    private static final byte FLAG_COMBAT = 0x08;

    public static final int XP_MULTIPLIER = 1000;
    public static final int XPM = XP_MULTIPLIER;

    private int rankXp = 0;
    public boolean redrawParts = false;
    private boolean firstRun = true;
    private boolean attributesReady = false;
    protected Task task = null;
    protected int taskID = Integer.MAX_VALUE;

    public EntityThaumcraftGolem(EntityType<? extends EntityThaumcraftGolem> type, Level level) {
        super(type, level);
        this.xpReward = 5;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PROPS1, 0);
        builder.define(DATA_PROPS2, 0);
        builder.define(DATA_PROPS3, 0);
        builder.define(DATA_CLIMBING, (byte) 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityOwnedConstruct.createAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 0.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        rebuildAI();
    }

    @Override
    public IGolemProperties getProperties() {
        ByteBuffer bb = ByteBuffer.allocate(8);
        bb.putInt(this.entityData.get(DATA_PROPS1));
        bb.putInt(this.entityData.get(DATA_PROPS2));
        return GolemProperties.fromLong(bb.getLong(0));
    }

    @Override
    public void setProperties(IGolemProperties prop) {
        ByteBuffer bb = ByteBuffer.allocate(8);
        bb.putLong(prop.toLong());
        bb.rewind();
        this.entityData.set(DATA_PROPS1, bb.getInt());
        this.entityData.set(DATA_PROPS2, bb.getInt());
        this.redrawParts = true;
    }

    @Override
    public byte getGolemColor() {
        int props3 = this.entityData.get(DATA_PROPS3);
        return (byte) (props3 & 0xFF);
    }

    public void setGolemColor(byte color) {
        int props3 = this.entityData.get(DATA_PROPS3);
        props3 = (props3 & 0xFFFFFF00) | (color & 0xFF);
        this.entityData.set(DATA_PROPS3, props3);
    }

    public byte getFlags() {
        int props3 = this.entityData.get(DATA_PROPS3);
        return (byte) ((props3 >> 8) & 0xFF);
    }

    public void setFlags(byte flags) {
        int props3 = this.entityData.get(DATA_PROPS3);
        props3 = (props3 & 0xFFFF00FF) | ((flags & 0xFF) << 8);
        this.entityData.set(DATA_PROPS3, props3);
    }

    public void updateEntityAttributes() {
        IGolemProperties props = getProperties();
        if (props.getMaterial() == null) {
            return;
        }

        int maxHealth = 10 + props.getMaterial().healthMod;
        if (props.hasTrait(EnumGolemTrait.FRAGILE)) {
            maxHealth = (int) (maxHealth * 0.75f);
        }
        maxHealth += props.getRank();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHealth);
        if (getHealth() > getMaxHealth()) {
            setHealth(getMaxHealth());
        }

        this.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue(props.hasTrait(EnumGolemTrait.WHEELED) ? 0.5 : 0.6);

        int homeRange = props.hasTrait(EnumGolemTrait.SCOUT) ? 48 : 32;
        BlockPos home = getRestrictCenter().equals(BlockPos.ZERO) ? blockPosition() : getRestrictCenter();
        restrictTo(home, homeRange);

        double followRange = props.hasTrait(EnumGolemTrait.SCOUT) ? 56.0 : 40.0;
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(followRange);

        this.navigation = createGolemNavigation();

        if (props.hasTrait(EnumGolemTrait.FLYER)) {
            this.moveControl = new GolemFlyingMoveControl(this);
            this.setNoGravity(true);
        } else {
            this.moveControl = new MoveControl(this);
            this.setNoGravity(false);
        }

        if (props.hasTrait(EnumGolemTrait.FIGHTER)) {
            double damage = props.getMaterial().damage;
            if (props.hasTrait(EnumGolemTrait.BRUTAL)) {
                damage = Math.max(damage * 1.5, damage + 1.0);
            }
            damage += props.getRank() * 0.25;
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
        } else {
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0.0);
        }

        rebuildAI();
        attributesReady = true;
    }

    private void rebuildAI() {
        this.goalSelector.removeAllGoals(g -> true);
        this.targetSelector.removeAllGoals(g -> true);

        IGolemProperties props = getProperties();

        if (!(this.navigation instanceof GolemAirPathNavigation)) {
            this.goalSelector.addGoal(0, new FloatGoal(this));
        }

        if (isFollowingOwner()) {
            this.goalSelector.addGoal(4, new GolemFollowOwnerGoal(this, 1.0, 10.0f, 2.0f));
        } else {
            this.goalSelector.addGoal(3, new GolemGotoEntityGoal(this));
            this.goalSelector.addGoal(4, new GolemGotoBlockGoal(this));
            this.goalSelector.addGoal(5, new GolemGotoHomeGoal(this));
        }

        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        if (props.hasTrait(EnumGolemTrait.FIGHTER)) {
            if (props.hasTrait(EnumGolemTrait.RANGED) && props.getArms() != null && props.getArms().function != null) {
                RangedAttackGoal rangedAI = props.getArms().function.getRangedAttackAI(this);
                if (rangedAI != null) {
                    this.goalSelector.addGoal(1, rangedAI);
                }
            }

            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));

            if (isFollowingOwner()) {
                this.targetSelector.addGoal(1, new GolemOwnerHurtByTargetGoal(this));
                this.targetSelector.addGoal(2, new GolemOwnerHurtTargetGoal(this));
            }

            this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
        }
    }

    private PathNavigation createGolemNavigation() {
        IGolemProperties props = getProperties();
        if (props.hasTrait(EnumGolemTrait.FLYER)) {
            return new GolemAirPathNavigation(this, level());
        } else if (props.hasTrait(EnumGolemTrait.CLIMBER)) {
            WallClimberNavigation navigation = new WallClimberNavigation(this, level());
            navigation.setCanOpenDoors(true);
            return navigation;
        } else {
            return new GolemGroundPathNavigation(this, level());
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
        restrictTo(blockPosition(), 32);
        updateEntityAttributes();
        setHealth(getMaxHealth());
        setValidSpawn();
        return super.finalizeSpawn(level, difficulty, reason, spawnData);
    }

    @Override
    public void tick() {
        super.tick();

        if (getProperties().hasTrait(EnumGolemTrait.FLYER)) {
            setNoGravity(true);
        }

        if (!level().isClientSide) {
            if (!attributesReady) {
                updateEntityAttributes();
            }

            if (firstRun) {
                firstRun = false;
                if (hasRestriction() && !blockPosition().equals(getRestrictCenter())) {
                    teleportToHome();
                }
            }

            if (task != null && task.isSuspended()) {
                task = null;
            }

            if (getTarget() != null && getTarget().isDeadOrDying()) {
                setTarget(null);
            }

            if (getTarget() != null && getProperties().hasTrait(EnumGolemTrait.RANGED) && distanceToSqr(getTarget()) > 1024.0) {
                setTarget(null);
            }

            if (getTarget() instanceof Player && level().getServer() != null && !level().getServer().isPvpAllowed()) {
                setTarget(null);
            }

            int healInterval = getProperties().hasTrait(EnumGolemTrait.REPAIR) ? 40 : 100;
            if (tickCount % healInterval == 0) {
                heal(1.0f);
            }

            if (getProperties().hasTrait(EnumGolemTrait.CLIMBER)) {
                setBesideClimbableBlock(horizontalCollision);
            }
        } else if (tickCount < 20 || tickCount % 20 == 0) {
            redrawParts = true;
        }

        tickPartFunctions();
    }

    private void tickPartFunctions() {
        IGolemProperties props = getProperties();
        GolemHead head = props.getHead();
        if (head != null && head.function != null) {
            head.function.onUpdateTick(this);
        }
        GolemArm arms = props.getArms();
        if (arms != null && arms.function != null) {
            arms.function.onUpdateTick(this);
        }
        GolemLeg legs = props.getLegs();
        if (legs != null && legs.function != null) {
            legs.function.onUpdateTick(this);
        }
        GolemAddon addon = props.getAddon();
        if (addon != null && addon.function != null) {
            addon.function.onUpdateTick(this);
        }
    }

    public float getGolemMoveSpeed() {
        IGolemProperties props = getProperties();
        float speed = 1.0f + props.getRank() * 0.025f;
        if (props.hasTrait(EnumGolemTrait.LIGHT)) speed += 0.2f;
        if (props.hasTrait(EnumGolemTrait.HEAVY)) speed -= 0.175f;
        if (props.hasTrait(EnumGolemTrait.FLYER)) speed -= 0.33f;
        if (props.hasTrait(EnumGolemTrait.WHEELED)) speed += 0.25f;
        return speed;
    }

    @Override
    public boolean onClimbable() {
        return isBesideClimbableBlock();
    }

    public boolean isBesideClimbableBlock() {
        return (this.entityData.get(DATA_CLIMBING) & 0x01) != 0;
    }

    public void setBesideClimbableBlock(boolean climbing) {
        byte b = this.entityData.get(DATA_CLIMBING);
        if (climbing) {
            b |= 0x01;
        } else {
            b &= 0xFE;
        }
        this.entityData.set(DATA_CLIMBING, b);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (getProperties().hasTrait(EnumGolemTrait.HEAVY) && !getProperties().hasTrait(EnumGolemTrait.FLYER)) {
            super.playStepSound(pos, state);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        if (getProperties().hasTrait(EnumGolemTrait.FLYER) || getProperties().hasTrait(EnumGolemTrait.CLIMBER)) {
            return false;
        }
        return super.causeFallDamage(distance, multiplier, source);
    }

    private void teleportToHome() {
        if (!hasRestriction()) {
            return;
        }

        BlockPos home = getRestrictCenter();
        double oldX = getX();
        double oldY = getY();
        double oldZ = getZ();

        setPos(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);

        BlockPos checkPos = blockPosition();
        boolean foundCeiling = false;
        while (checkPos.getY() < level().getMaxBuildHeight()) {
            if (level().getBlockState(checkPos.above()).blocksMotion()) {
                foundCeiling = true;
                break;
            }
            setPos(getX(), getY() + 1, getZ());
            checkPos = checkPos.above();
        }

        if (foundCeiling && level().noCollision(this)) {
            getNavigation().stop();
        } else {
            setPos(oldX, oldY, oldZ);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FIRE) && getProperties().hasTrait(EnumGolemTrait.FIREPROOF)) {
            return false;
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION) && getProperties().hasTrait(EnumGolemTrait.BLASTPROOF)) {
            amount = Math.min(getMaxHealth() / 2.0f, amount * 0.3f);
        }
        if (source.is(DamageTypeTags.IS_FALL) && (getProperties().hasTrait(EnumGolemTrait.FLYER)
                || getProperties().hasTrait(EnumGolemTrait.CLIMBER))) {
            return false;
        }
        if (source == damageSources().cactus()) {
            return false;
        }
        if (hasRestriction() && (source == damageSources().inWall() || source == damageSources().fellOutOfWorld())) {
            teleportToHome();
        }
        return super.hurt(source, amount);
    }

    @Override
    public int getArmorValue() {
        if (getProperties().getMaterial() == null) {
            return 0;
        }
        int armor = getProperties().getMaterial().armor;
        if (getProperties().hasTrait(EnumGolemTrait.ARMORED)) {
            armor = (int) Math.max(armor * 1.5, armor + 1);
        }
        if (getProperties().hasTrait(EnumGolemTrait.FRAGILE)) {
            armor = (int) (armor * 0.75f);
        }
        return armor;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        setInCombat(getTarget() != null);
    }

    @Override
    public boolean isInCombat() {
        return (getFlags() & FLAG_COMBAT) != 0;
    }

    public void setInCombat(boolean combat) {
        byte flags = getFlags();
        if (combat) {
            flags |= FLAG_COMBAT;
        } else {
            flags &= ~FLAG_COMBAT;
        }
        setFlags(flags);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);

        boolean hit = target.hurt(damageSources().mobAttack(this), damage);
        if (hit) {
            if (target instanceof LivingEntity living && getProperties().hasTrait(EnumGolemTrait.DEFT)) {
                living.setLastHurtByMob(this);
            }

            if (this.level() instanceof net.minecraft.server.level.ServerLevel sl) { net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffects(sl, target, this.damageSources().mobAttack(this)); }

            if (getProperties().getArms() != null && getProperties().getArms().function != null) {
                getProperties().getArms().function.onMeleeAttack(this, target);
            }

            if (target instanceof Mob && !target.isAlive()) {
                addRankXp(8);
            }
        }
        return hit;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        if (getProperties().getArms() != null && getProperties().getArms().function != null) {
            getProperties().getArms().function.onRangedAttack(this, target, distanceFactor);
        }
    }

    public boolean isFollowingOwner() {
        return (getFlags() & FLAG_FOLLOWING) != 0;
    }

    public void setFollowingOwner(boolean following) {
        byte flags = getFlags();
        boolean wasFollowing = (flags & FLAG_FOLLOWING) != 0;
        if (following) {
            flags |= FLAG_FOLLOWING;
        } else {
            flags &= ~FLAG_FOLLOWING;
        }
        setFlags(flags);

        if (!level().isClientSide && wasFollowing != following) {
            if (task != null) {
                task.setReserved(false);
                task = null;
            }
            rebuildAI();
        }
    }

    public Task getTask() {
        if (task == null && taskID != Integer.MAX_VALUE) {
            task = TaskHandler.getTask(level().dimension(), taskID);
            taskID = Integer.MAX_VALUE;
        }
        return task;
    }

    public void setTask(Task task) {
        this.task = task;
    }

    public int getRankXp() {
        return rankXp;
    }

    public void setRankXp(int xp) {
        this.rankXp = xp;
    }

    @Override
    public void addRankXp(int xp) {
        if (!getProperties().hasTrait(EnumGolemTrait.SMART) || level().isClientSide) {
            return;
        }

        int rank = getProperties().getRank();
        if (rank < 10) {
            rankXp += xp;
            int xpNeeded = (rank + 1) * (rank + 1) * XP_MULTIPLIER;
            if (rankXp >= xpNeeded) {
                rankXp -= xpNeeded;
                IGolemProperties props = getProperties();
                props.setRank(rank + 1);
                setProperties(props);
                updateEntityAttributes();
                playSound(SoundEvents.PLAYER_LEVELUP, 0.25f, 1.0f);
                level().broadcastEntityEvent(this, (byte) 9);
            }
        }
    }

    private int carrySlots() {
        return getProperties().hasTrait(EnumGolemTrait.HAULER) ? 2 : 1;
    }

    private EquipmentSlot carrySlot(int index) {
        return index == 0 ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
    }

    @Override
    public ItemStack holdItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return stack == null ? ItemStack.EMPTY : stack;
        }

        ItemStack remaining = stack.copy();
        for (int i = 0; i < carrySlots(); i++) {
            EquipmentSlot slot = carrySlot(i);
            ItemStack current = getItemBySlot(slot);

            if (current.isEmpty()) {
                int toAdd = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                ItemStack held = remaining.copy();
                held.setCount(toAdd);
                setItemSlot(slot, held);
                remaining.shrink(toAdd);
                if (remaining.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                continue;
            }

            if (ItemStack.isSameItemSameComponents(current, remaining) && current.getCount() < current.getMaxStackSize()) {
                int space = current.getMaxStackSize() - current.getCount();
                int toAdd = Math.min(remaining.getCount(), space);
                current.grow(toAdd);
                remaining.shrink(toAdd);
                if (remaining.isEmpty()) {
                    return ItemStack.EMPTY;
                }
            }
        }
        return remaining;
    }

    @Override
    public ItemStack dropItem(ItemStack stack) {
        ItemStack result = ItemStack.EMPTY;

        for (int i = 0; i < carrySlots(); i++) {
            EquipmentSlot slot = carrySlot(i);
            ItemStack current = getItemBySlot(slot);

            if (!current.isEmpty()) {
                if (stack == null || stack.isEmpty()) {
                    result = current.copy();
                    setItemSlot(slot, ItemStack.EMPTY);
                    break;
                } else if (ItemStack.isSameItemSameComponents(current, stack)) {
                    int toDrop = Math.min(stack.getCount(), current.getCount());
                    result = current.copy();
                    result.setCount(toDrop);
                    current.shrink(toDrop);
                    if (current.isEmpty()) {
                        setItemSlot(slot, ItemStack.EMPTY);
                    }
                    break;
                }
            }
        }

        if (getProperties().hasTrait(EnumGolemTrait.HAULER)) {
            ItemStack first = getItemBySlot(EquipmentSlot.MAINHAND);
            ItemStack second = getItemBySlot(EquipmentSlot.OFFHAND);
            if (first.isEmpty() && !second.isEmpty()) {
                setItemSlot(EquipmentSlot.MAINHAND, second.copy());
                setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
        }

        return result;
    }

    @Override
    public int canCarryAmount(ItemStack stack) {
        if (stack == null) {
            stack = ItemStack.EMPTY;
        }
        int total = 0;
        for (int i = 0; i < carrySlots(); i++) {
            ItemStack current = getItemBySlot(carrySlot(i));
            if (current.isEmpty()) {
                total += stack.isEmpty() ? 64 : stack.getMaxStackSize();
            } else if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(current, stack)) {
                total += current.getMaxStackSize() - current.getCount();
            }
        }
        return total;
    }

    @Override
    public boolean canCarry(ItemStack stack, boolean partial) {
        int amount = canCarryAmount(stack);
        if (amount > 0) {
            return partial || stack == null || amount >= stack.getCount();
        }
        return false;
    }

    @Override
    public boolean isCarrying(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }

        for (int i = 0; i < carrySlots(); i++) {
            ItemStack current = getItemBySlot(carrySlot(i));
            if (!current.isEmpty() && ItemStack.isSameItemSameComponents(current, stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public NonNullList<ItemStack> getCarrying() {
        int slots = carrySlots();
        NonNullList<ItemStack> list = NonNullList.withSize(slots, ItemStack.EMPTY);
        for (int i = 0; i < slots; i++) {
            list.set(i, getItemBySlot(carrySlot(i)));
        }
        return list;
    }

    @Override
    public LivingEntity getGolemEntity() {
        return this;
    }

    @Override
    public Level getGolemWorld() {
        return level();
    }

    @Override
    public void swingArm() {
        if (!swinging || swingTime >= 3 || swingTime < 0) {
            swingTime = -1;
            swinging = true;
            if (level() instanceof ServerLevel serverLevel) {
                serverLevel.broadcastEntityEvent(this, (byte) 4);
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 5) {
            spawnEmoteParticles(ParticleTypes.HAPPY_VILLAGER, 4);
        } else if (id == 6) {
            spawnEmoteParticles(ParticleTypes.SMOKE, 4);
        } else if (id == 7) {
            spawnEmoteParticles(ParticleTypes.ENCHANT, 6);
        } else if (id == 8) {
            spawnEmoteParticles(ParticleTypes.ANGRY_VILLAGER, 3);
        } else if (id == 9) {
            spawnEmoteParticles(ParticleTypes.CRIT, 8);
        } else {
            super.handleEntityEvent(id);
        }
    }

    private void spawnEmoteParticles(net.minecraft.core.particles.SimpleParticleType particle, int count) {
        if (!level().isClientSide) {
            return;
        }
        for (int i = 0; i < count; i++) {
            level().addParticle(particle,
                    getX() + (random.nextDouble() - 0.5) * 0.4,
                    getY() + getBbHeight() + 0.1,
                    getZ() + (random.nextDouble() - 0.5) * 0.4,
                    0.0, 0.02, 0.0);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isRemoved()) {
            return InteractionResult.PASS;
        }
        if (player.getItemInHand(hand).getItem() == Items.NAME_TAG) {
            return InteractionResult.PASS;
        }

        if (!level().isClientSide && isOwner(player)) {
            ItemStack heldItem = player.getItemInHand(hand);

            if (player.isShiftKeyDown()) {
                playSound(ModSounds.ZAP.get(), 1.0f, 1.0f);
                if (task != null) {
                    task.setReserved(false);
                }
                dropCarried();

                ItemStack placer = new ItemStack(ModItems.GOLEM_PLACER.get());
                ItemStackData.getOrCreateTag(placer).putLong("props", getProperties().toLong());
                ItemStackData.getTag(placer).putInt("xp", rankXp);
                spawnAtLocation(placer, 0.5f);

                discard();
                player.swing(hand);
                return InteractionResult.SUCCESS;
            }

            if (heldItem.getItem() == ModItems.GOLEM_BELL.get()
                    && ThaumcraftCapabilities.isResearchKnown(player, "GOLEMDIRECT")) {
                if (task != null) {
                    task.setReserved(false);
                    task = null;
                }
                playSound(ModSounds.SCAN.get(), 1.0f, 1.0f);
                setFollowingOwner(!isFollowingOwner());
                if (isFollowingOwner()) {
                    player.displayClientMessage(Component.translatable("golem.follow"), true);
                    level().broadcastEntityEvent(this, (byte) 5);
                    clearRestriction();
                } else {
                    player.displayClientMessage(Component.translatable("golem.stay"), true);
                    level().broadcastEntityEvent(this, (byte) 8);
                    restrictTo(blockPosition(), getProperties().hasTrait(EnumGolemTrait.SCOUT) ? 48 : 32);
                }
                updateEntityAttributes();
                player.swing(hand);
                return InteractionResult.SUCCESS;
            }

            if (heldItem.getItem() instanceof DyeItem dyeItem) {
                DyeColor color = dyeItem.getDyeColor();
                // Seal/golem color ids are 1-16 with 1 = white and 16 = black.
                setGolemColor((byte) (color.getId() + 1));
                heldItem.shrink(1);
                playSound(ModSounds.ZAP.get(), 1.0f, 1.5f);
                player.swing(hand);
                return InteractionResult.SUCCESS;
            }

            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    private void dropCarried() {
        for (ItemStack stack : getCarrying()) {
            if (!stack.isEmpty()) {
                spawnAtLocation(stack.copy(), 0.25f);
            }
        }
        for (int i = 0; i < carrySlots(); i++) {
            setItemSlot(carrySlot(i), ItemStack.EMPTY);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (task != null) {
            task.setReserved(false);
        }
        super.die(source);
        if (!level().isClientSide) {
            dropCarried();
        }
    }

    @Override
    protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, boolean recentlyHit) {
        int looting = 0;
        int lootingLevel = 0;
        super.dropCustomDeathLoot(level, source, recentlyHit);
        float bonus = looting * 0.15f;

        for (ItemStack stack : getProperties().generateComponents()) {
            ItemStack drop = stack.copy();
            if (random.nextFloat() < 0.3f + bonus) {
                if (drop.getCount() > 1) {
                    drop.shrink(random.nextInt(drop.getCount()));
                }
                spawnAtLocation(drop, 0.25f);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("props", getProperties().toLong());
        tag.putLong("homepos", getRestrictCenter().asLong());
        tag.putByte("gflags", getFlags());
        tag.putInt("rankXP", rankXp);
        tag.putByte("color", getGolemColor());
        tag.putInt("taskID", task != null ? task.getId() : taskID);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setProperties(GolemProperties.fromLong(tag.getLong("props")));
        restrictTo(BlockPos.of(tag.getLong("homepos")), 32);
        setFlags(tag.getByte("gflags"));
        rankXp = tag.getInt("rankXP");
        setGolemColor(tag.getByte("color"));
        if (tag.contains("taskID")) {
            taskID = tag.getInt("taskID");
        }
        updateEntityAttributes();
        setValidSpawn();
    }

        protected float getLegacyStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return 0.7f;
    }

    /**
     * Flying movement control matching original levitator golem motion.
     */
    private class GolemFlyingMoveControl extends MoveControl {
        public GolemFlyingMoveControl(Mob mob) {
            super(mob);
        }

        @Override
        public void tick() {
            if (operation == Operation.MOVE_TO) {
                double dx = wantedX - mob.getX();
                double dy = wantedY - mob.getY();
                double dz = wantedZ - mob.getZ();
                double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

                if (distance < mob.getBoundingBox().getSize()) {
                    operation = Operation.WAIT;
                    Vec3 motion = mob.getDeltaMovement();
                    mob.setDeltaMovement(motion.multiply(0.5, 0.5, 0.5));
                } else {
                    Vec3 motion = mob.getDeltaMovement();
                    mob.setDeltaMovement(
                            motion.x + dx / distance * 0.033 * speedModifier,
                            motion.y + dy / distance * 0.0125 * speedModifier,
                            motion.z + dz / distance * 0.033 * speedModifier
                    );

                    if (mob.getTarget() == null) {
                        Vec3 m = mob.getDeltaMovement();
                        mob.setYRot((float) (-Mth.atan2(m.x, m.z) * Mth.RAD_TO_DEG));
                        mob.yBodyRot = mob.getYRot();
                    } else {
                        double tx = mob.getTarget().getX() - mob.getX();
                        double tz = mob.getTarget().getZ() - mob.getZ();
                        mob.setYRot((float) (-Mth.atan2(tx, tz) * Mth.RAD_TO_DEG));
                        mob.yBodyRot = mob.getYRot();
                    }
                }
            }
        }
    }
}
