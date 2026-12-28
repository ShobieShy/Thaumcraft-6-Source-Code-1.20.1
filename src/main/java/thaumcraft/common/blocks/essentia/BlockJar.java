package thaumcraft.common.blocks.essentia;

import thaumcraft.common.lib.utils.ItemStackData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.blocks.ILabelable;
import thaumcraft.common.items.consumables.ItemLabel;
import thaumcraft.common.tiles.essentia.TileJar;
import thaumcraft.common.tiles.essentia.TileJarBrain;
import thaumcraft.common.tiles.essentia.TileJarVoid;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Warded jars for storing essentia, void overflow, or experience.
 */
public class BlockJar extends Block implements EntityBlock, ILabelable {

    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 12.0, 13.0);

    public enum JarType {
        NORMAL(250),
        VOID(250),
        BRAIN(0);

        private final int capacity;

        JarType(int capacity) {
            this.capacity = capacity;
        }

        public int getCapacity() {
            return capacity;
        }
    }

    private final JarType jarType;

    public BlockJar(JarType type) {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.NONE)
                .strength(0.3f)
                .sound(SoundType.GLASS)
                .noOcclusion());
        this.jarType = type;
    }

    public JarType getJarType() {
        return jarType;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof TileJar jar && placer != null) {
            jar.setFacing(placer.getDirection().getOpposite().ordinal());
        }
        if (ItemStackData.hasTag(stack) && ItemStackData.getTag(stack).contains("BlockEntityTag") && blockEntity != null) {
            CompoundTag beTag = ItemStackData.getTag(stack).getCompound("BlockEntityTag");
            blockEntity.loadWithComponents(beTag, level.registryAccess());
            blockEntity.setChanged();
        } else if (blockEntity instanceof TileJarBrain brain && ItemStackData.hasTag(stack) && ItemStackData.getTag(stack).contains("xp")) {
            brain.xp = ItemStackData.getTag(stack).getInt("xp");
            brain.setChanged();
        }
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                  InteractionHand hand, BlockHitResult hit) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        ItemStack held = player.getItemInHand(hand);
        Direction side = hit.getDirection();

        if (blockEntity instanceof TileJarBrain brain) {
            brain.eatDelay = 40;
            if (!level.isClientSide) {
                int amount = level.random.nextInt(Math.min(brain.xp + 1, 64));
                if (amount > 0) {
                    brain.xp -= amount;
                    int remaining = amount;
                    while (remaining > 0) {
                        int split = ExperienceOrb.getExperienceValue(remaining);
                        remaining -= split;
                        level.addFreshEntity(new ExperienceOrb(level,
                                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, split));
                    }
                    brain.markDirtyAndSync();
                }
            } else {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        ModSounds.JAR.get(), SoundSource.BLOCKS, 0.2f, 1.0f, false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (blockEntity instanceof TileJar jar) {
            if (!jar.isBlocked() && held.is(ModItems.JAR_BRACE.get())) {
                if (!level.isClientSide) {
                    jar.setBlocked(true);
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                } else {
                    level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            ModSounds.KEY.get(), SoundSource.BLOCKS, 1.0f, 1.0f, false);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }

            if (player.isShiftKeyDown() && jar.getAspectFilter() != null
                    && side.ordinal() == jar.getFacing()) {
                if (!level.isClientSide) {
                    jar.setAspectFilter(null);
                    Containers.dropItemStack(level,
                            pos.getX() + 0.5 + side.getStepX() / 3.0,
                            pos.getY() + 0.5,
                            pos.getZ() + 0.5 + side.getStepZ() / 3.0,
                            new ItemStack(ModItems.LABEL_BLANK.get()));
                } else {
                    level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            ModSounds.PAGE.get(), SoundSource.BLOCKS, 1.0f, 1.0f, false);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }

            if (player.isShiftKeyDown() && held.isEmpty()) {
                if (!level.isClientSide) {
                    if (jar.getAmount() > 0) {
                        AuraHelper.polluteAura(level, pos, jar.getAmount(), true);
                    }
                    jar.dumpEssentia();
                } else {
                    level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            ModSounds.JAR.get(), SoundSource.BLOCKS, 0.4f, 1.0f, false);
                    level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            net.minecraft.sounds.SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.5f,
                            1.0f + (level.random.nextFloat() - level.random.nextFloat()) * 0.3f, false);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        return InteractionResult.PASS;
    }

    @Override
    public boolean applyLabel(Player player, BlockPos pos, Direction side, ItemStack labelStack) {
        if (player.level().getBlockEntity(pos) instanceof TileJar jar) {
            if (jar.getAspectFilter() != null) {
                return false;
            }
            Aspect labelAspect = readLabelAspect(labelStack);
            if (jar.getAmount() == 0 && labelAspect == null) {
                return false;
            }
            if (jar.getAmount() == 0 && labelAspect != null) {
                jar.setAspects(new AspectList().add(labelAspect, 0));
            }
            Aspect filter = jar.getAmount() > 0 ? jar.getAspect() : labelAspect;
            if (filter == null) {
                filter = jar.getAspect();
            }
            if (filter == null) {
                return false;
            }
            jar.setAspectFilter(filter);
            jar.setFacing(side.ordinal());
            player.level().playSound(null, pos, ModSounds.JAR.get(), SoundSource.BLOCKS, 0.4f, 1.0f);
            return true;
        }
        return false;
    }

    static Aspect readLabelAspect(ItemStack labelStack) {
        if (labelStack.getItem() instanceof ItemLabel label) {
            Aspect aspect = label.getAspect(labelStack);
            if (aspect != null) {
                return aspect;
            }
        }
        if (labelStack.getItem() instanceof IEssentiaContainerItem container) {
            AspectList aspects = container.getAspects(labelStack);
            if (aspects != null && aspects.size() > 0) {
                return aspects.getAspects()[0];
            }
        }
        return null;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, builder));
        BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (drops.isEmpty()) {
            drops.add(new ItemStack(this));
        }
        ItemStack drop = drops.get(0);
        if (blockEntity instanceof TileJar jar) {
            CompoundTag beTag = jar.saveWithoutMetadata(builder.getLevel().registryAccess());
            if (jar.getAmount() > 0 || jar.getAspectFilter() != null || jar.isBlocked()) {
                ItemStackData.getOrCreateTag(drop).put("BlockEntityTag", beTag);
            }
            if (jar.isBlocked()) {
                drops.add(new ItemStack(ModItems.JAR_BRACE.get()));
            }
        } else if (blockEntity instanceof TileJarBrain brain && brain.xp > 0) {
            ItemStackData.getOrCreateTag(drop).putInt("xp", brain.xp);
            ItemStackData.getOrCreateTag(drop).put("BlockEntityTag", brain.saveWithoutMetadata(builder.getLevel().registryAccess()));
        }
        return drops;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof TileJarBrain brain) {
            float ratio = brain.xp / (float) brain.xpMax;
            return Mth.floor(ratio * 14.0f) + (brain.xp > 0 ? 1 : 0);
        }
        if (blockEntity instanceof TileJar jar) {
            float ratio = jar.getAmount() / (float) TileJar.CAPACITY;
            return Mth.floor(ratio * 14.0f) + (jar.getAmount() > 0 ? 1 : 0);
        }
        return 0;
    }

    @Override
    public float getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
        return jarType == JarType.BRAIN ? 5.0f : 0.0f;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (jarType) {
            case BRAIN -> new TileJarBrain(pos, state);
            case VOID -> new TileJarVoid(pos, state);
            default -> new TileJar(pos, state);
        };
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide && jarType != JarType.BRAIN) {
            return null;
        }

        return switch (jarType) {
            case BRAIN -> {
                if (type == ModBlockEntities.JAR_BRAIN.get()) {
                    if (level.isClientSide) {
                        yield (lvl, pos, st, te) -> TileJarBrain.clientTick(lvl, pos, st, (TileJarBrain) te);
                    } else {
                        yield (lvl, pos, st, te) -> TileJarBrain.serverTick(lvl, pos, st, (TileJarBrain) te);
                    }
                }
                yield null;
            }
            case VOID -> type == ModBlockEntities.JAR_VOID.get() ?
                    (lvl, pos, st, te) -> TileJarVoid.serverTick(lvl, pos, st, (TileJarVoid) te) : null;
            default -> type == ModBlockEntities.JAR.get() ?
                    (lvl, pos, st, te) -> TileJar.serverTick(lvl, pos, st, (TileJar) te) : null;
        };
    }

    public static BlockJar createNormal() {
        return new BlockJar(JarType.NORMAL);
    }

    public static BlockJar createVoid() {
        return new BlockJar(JarType.VOID);
    }

    public static BlockJar createBrain() {
        return new BlockJar(JarType.BRAIN);
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        return this.use(state, level, pos, player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        net.minecraft.world.InteractionResult result = this.use(state, level, pos, player, hand, hit);
        return result.consumesAction() ? net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide) : net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
