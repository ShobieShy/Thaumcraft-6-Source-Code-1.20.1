package thaumcraft.common.lib.research;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionUtils;
import thaumcraft.api.research.IScanThing;
import thaumcraft.api.research.ScanningManager;

/**
 * Scans living entities or potion items that contain a specific mob effect.
 */
public class ScanPotion implements IScanThing {

    private final MobEffect effect;

    public ScanPotion(MobEffect effect) {
        this.effect = effect;
    }

    @Override
    public boolean checkThing(Player player, Object object) {
        return findEffect(player, object);
    }

    @Override
    public String getResearchKey(Player player, Object object) {
        return "!" + effect.getDescriptionId();
    }

    private boolean findEffect(Player player, Object object) {
        if (object == null || effect == null) {
            return false;
        }
        if (object instanceof LivingEntity living) {
            for (MobEffectInstance instance : living.getActiveEffects()) {
                if (instance.getEffect() == effect) {
                    return true;
                }
            }
            return false;
        }
        ItemStack stack = ScanningManager.getItemFromParams(player, object);
        if (stack.isEmpty()) {
            return false;
        }
        for (MobEffectInstance instance : PotionUtils.getMobEffects(stack)) {
            if (instance.getEffect() == effect) {
                return true;
            }
        }
        return false;
    }
}
