package thaumcraft.common.golems.seals;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import thaumcraft.api.golems.IGolemAPI;

import java.util.UUID;

/**
 * Shared FakePlayer used by seals that harvest, chop, or break blocks.
 */
public final class SealFakePlayers {

    private static final GameProfile GOLEM_PROFILE = new GameProfile(
            UUID.fromString("41C82C87-7F55-4A23-8F37-4B2B6F2E3A5E"),
            "FakeThaumcraftGolem");

    private SealFakePlayers() {
    }

    public static FakePlayer get(Level level, IGolemAPI golem) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        FakePlayer fakePlayer = FakePlayerFactory.get(serverLevel, GOLEM_PROFILE);
        if (golem != null && golem.getGolemEntity() != null) {
            fakePlayer.setPos(
                    golem.getGolemEntity().getX(),
                    golem.getGolemEntity().getY(),
                    golem.getGolemEntity().getZ());
            fakePlayer.setYRot(golem.getGolemEntity().getYRot());
            fakePlayer.setXRot(golem.getGolemEntity().getXRot());
        }
        return fakePlayer;
    }
}
