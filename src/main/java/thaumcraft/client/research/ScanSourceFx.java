package thaumcraft.client.research;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.utils.Utils;

import java.awt.Color;
import java.util.ArrayList;

/**
 * Client-only ore/resource scan visuals for {@code PacketFXScanSource}.
 */
@OnlyIn(Dist.CLIENT)
public final class ScanSourceFx {

    private static final int C_QUARTZ = 15064789;
    private static final int C_IRON = 14200723;
    private static final int C_LAPIS = 1328572;
    private static final int C_GOLD = 16576075;
    private static final int C_DIAMOND = 6155509;
    private static final int C_EMERALD = 1564002;
    private static final int C_REDSTONE = 16711680;
    private static final int C_COAL = 1052688;
    private static final int C_SILVER = 14342653;
    private static final int C_TIN = 15724539;
    private static final int C_COPPER = 16620629;
    private static final int C_AMBER = 16626469;
    private static final int C_CINNABAR = 10159368;
    private static final int C_DEFAULT = 12632256;

    private ScanSourceFx() {
    }

    public static void startScan(BlockPos pos, int r) {
        Level level = Minecraft.getInstance().level;
        if (level == null || pos == null) {
            return;
        }

        int range = 4 + r * 4;
        ArrayList<BlockPos> positions = new ArrayList<>();

        for (int xx = -range; xx <= range; xx++) {
            for (int yy = -range; yy <= range; yy++) {
                for (int zz = -range; zz <= range; zz++) {
                    BlockPos p = pos.offset(xx, yy, zz);
                    if (Utils.isOreBlock(level, p) || isThaumcraftOre(level, p)) {
                        positions.add(p);
                    }
                }
            }
        }

        while (!positions.isEmpty()) {
            BlockPos start = positions.get(0);
            ArrayList<BlockPos> group = new ArrayList<>();
            group.add(start);
            positions.remove(0);
            calcGroup(level, start, group, positions);

            if (group.isEmpty()) {
                continue;
            }

            int color = getOreColor(level, start);
            double x = 0.0;
            double y = 0.0;
            double z = 0.0;
            for (BlockPos p : group) {
                x += p.getX() + 0.5;
                y += p.getY() + 0.5;
                z += p.getZ() + 0.5;
            }
            x /= group.size();
            y /= group.size();
            z /= group.size();

            double dis = Math.sqrt(pos.distToCenterSqr(x, y, z));
            Color c = new Color(color);
            FXDispatcher.INSTANCE.drawGenericParticles(
                    x, y, z, 0, 0, 0,
                    c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f,
                    1.0f, true, 240, 15, 1,
                    44, (int) (dis * 3), 9.0f, 0f,
                    (c.getRed() / 255f + c.getGreen() / 255f + c.getBlue() / 255f) / 3f < 0.25f ? 3 : 2
            );
        }
    }

    private static boolean isThaumcraftOre(Level level, BlockPos pos) {
        String id = level.getBlockState(pos).getBlock().getDescriptionId().toLowerCase();
        return id.contains("cinnabar") || id.contains("amber") || id.contains("crystal");
    }

    private static void calcGroup(Level level, BlockPos start, ArrayList<BlockPos> group, ArrayList<BlockPos> positions) {
        BlockState startState = level.getBlockState(start);

        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos neighbor = start.offset(x, y, z);
                    BlockState neighborState = level.getBlockState(neighbor);

                    if (neighborState.equals(startState) && positions.contains(neighbor)) {
                        positions.remove(neighbor);
                        group.add(neighbor);

                        if (positions.isEmpty()) {
                            return;
                        }

                        calcGroup(level, neighbor, group, positions);
                    }
                }
            }
        }
    }

    private static int getOreColor(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);

        if (state.isAir() || state.is(Blocks.BEDROCK)) {
            return C_DEFAULT;
        }
        if (state.is(BlockTags.IRON_ORES)) {
            return C_IRON;
        }
        if (state.is(BlockTags.COAL_ORES)) {
            return C_COAL;
        }
        if (state.is(BlockTags.REDSTONE_ORES)) {
            return C_REDSTONE;
        }
        if (state.is(BlockTags.GOLD_ORES)) {
            return C_GOLD;
        }
        if (state.is(BlockTags.LAPIS_ORES)) {
            return C_LAPIS;
        }
        if (state.is(BlockTags.DIAMOND_ORES)) {
            return C_DIAMOND;
        }
        if (state.is(BlockTags.EMERALD_ORES)) {
            return C_EMERALD;
        }
        if (state.is(BlockTags.COPPER_ORES)) {
            return C_COPPER;
        }
        if (state.is(Blocks.NETHER_QUARTZ_ORE)) {
            return C_QUARTZ;
        }

        String regName = state.getBlock().getDescriptionId().toLowerCase();
        if (regName.contains("silver")) return C_SILVER;
        if (regName.contains("tin")) return C_TIN;
        if (regName.contains("amber")) return C_AMBER;
        if (regName.contains("cinnabar")) return C_CINNABAR;
        if (regName.contains("quartz")) return C_QUARTZ;

        return C_DEFAULT;
    }
}
