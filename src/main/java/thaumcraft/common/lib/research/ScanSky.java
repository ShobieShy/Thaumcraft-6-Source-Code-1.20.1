package thaumcraft.common.lib.research;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.items.IScribeTools;
import thaumcraft.api.research.IScanThing;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.init.ModItems;

/**
 * A scanner that checks for celestial observations.
 * Players can observe the sun, moon, and stars when looking at the sky.
 */
public class ScanSky implements IScanThing {
    
    @Override
    public boolean checkThing(Player player, Object obj) {
        // Only works when looking at nothing (sky)
        if (obj != null) return false;
        
        // Must be looking up
        if (player.getXRot() > 0.0f) return false;
        
        // Must be able to see sky
        if (!player.level().canSeeSky(player.blockPosition().above())) return false;
        
        // Must be in overworld
        if (!player.level().dimension().equals(Level.OVERWORLD)) return false;
        
        // Must know celestial scanning research
        if (!ThaumcraftCapabilities.knowsResearchStrict(player, "CELESTIALSCANNING")) return false;
        
        return true;
    }
    
    @Override
    public void onSuccess(Player player, Object object) {
        if (object != null || player.getXRot() > 0.0f) return;
        if (!player.level().canSeeSky(player.blockPosition().above())) return;
        if (!ThaumcraftCapabilities.knowsResearchStrict(player, "CELESTIALSCANNING")) return;
        
        Level level = player.level();
        
        // Calculate celestial positions
        int yaw = (int)(player.getYRot() + 90.0f) % 360;
        int pitch = (int) Math.abs(player.getXRot());
        int celestialAngle = (int)((level.getDayTime() / 24000.0 + 0.25) * 360.0) % 360;
        boolean isNight = celestialAngle > 180;
        
        if (isNight) {
            celestialAngle -= 180;
        }
        
        boolean inRangeYaw;
        boolean inRangePitch;
        
        if (celestialAngle > 90) {
            inRangeYaw = Math.abs(Math.abs(yaw) - 180) < 10;
            inRangePitch = Math.abs(180 - celestialAngle - pitch) < 7;
        } else {
            inRangeYaw = Math.abs(yaw) < 10;
            inRangePitch = Math.abs(celestialAngle - pitch) < 7;
        }
        
        long worldDay = level.getDayTime() / 24000L;
        String dayPrefix = "CEL_" + worldDay + "_";
        
        if (inRangeYaw && inRangePitch) {
            // Looking at sun or moon
            int moonPhase = (int)(level.getDayTime() / 24000L % 8L);
            String key = dayPrefix + (isNight ? ("Moon" + moonPhase) : "Sun");
            
            if (ThaumcraftCapabilities.isResearchKnown(player, key)) {
                player.displayClientMessage(Component.translatable("tc.celestial.fail.1"), true);
                return;
            }

            if (hasScribingTools(player) && InventoryUtils.consumePlayerItem(player, Items.PAPER, 1)) {
                ItemStack notes = new ItemStack(isNight ? moonNotes(moonPhase) : ModItems.CELESTIAL_NOTES_SUN.get());
                if (!player.getInventory().add(notes)) {
                    player.drop(notes, false);
                }
                ThaumcraftApi.internalMethods.progressResearch(player, key);
            } else {
                player.displayClientMessage(Component.translatable("tc.celestial.fail.2"), true);
            }
            cleanResearch(player, dayPrefix);
            
        } else if (isNight) {
            // Looking at stars at night
            int starDirection = getStarDirection(player);
            String key = dayPrefix + "Star" + starDirection;
            
            if (ThaumcraftCapabilities.isResearchKnown(player, key)) {
                player.displayClientMessage(Component.translatable("tc.celestial.fail.1"), true);
                return;
            }

            if (hasScribingTools(player) && InventoryUtils.consumePlayerItem(player, Items.PAPER, 1)) {
                ItemStack notes = new ItemStack(starNotes(starDirection));
                if (!player.getInventory().add(notes)) {
                    player.drop(notes, false);
                }
                ThaumcraftApi.internalMethods.progressResearch(player, key);
            } else {
                player.displayClientMessage(Component.translatable("tc.celestial.fail.2"), true);
            }
            cleanResearch(player, dayPrefix);
        }
    }

    private boolean hasScribingTools(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.getItem() instanceof IScribeTools) {
                return true;
            }
        }
        return false;
    }

    private Item moonNotes(int moonPhase) {
        return switch (moonPhase) {
            case 1 -> ModItems.CELESTIAL_NOTES_MOON_2.get();
            case 2 -> ModItems.CELESTIAL_NOTES_MOON_3.get();
            case 3 -> ModItems.CELESTIAL_NOTES_MOON_4.get();
            case 4 -> ModItems.CELESTIAL_NOTES_MOON_5.get();
            case 5 -> ModItems.CELESTIAL_NOTES_MOON_6.get();
            case 6 -> ModItems.CELESTIAL_NOTES_MOON_7.get();
            case 7 -> ModItems.CELESTIAL_NOTES_MOON_8.get();
            default -> ModItems.CELESTIAL_NOTES_MOON_1.get();
        };
    }

    private Item starNotes(int starDirection) {
        return switch (starDirection) {
            case 1 -> ModItems.CELESTIAL_NOTES_STARS_2.get();
            case 2 -> ModItems.CELESTIAL_NOTES_STARS_3.get();
            case 3 -> ModItems.CELESTIAL_NOTES_STARS_4.get();
            default -> ModItems.CELESTIAL_NOTES_STARS_1.get();
        };
    }
    
    private int getStarDirection(Player player) {
        float yaw = player.getYRot();
        // Normalize to 0-360
        while (yaw < 0) yaw += 360;
        while (yaw >= 360) yaw -= 360;
        
        // Map to 4 cardinal directions (0-3)
        if (yaw < 45 || yaw >= 315) return 0; // South
        if (yaw < 135) return 1; // West  
        if (yaw < 225) return 2; // North
        return 3; // East
    }
    
    private void cleanResearch(Player player, String dayPrefix) {
        // Remove old celestial research from previous days
        var knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (knowledge == null) return;
        
        var toRemove = new java.util.ArrayList<String>();
        for (String key : knowledge.getResearchList()) {
            if (key.startsWith("CEL_") && !key.startsWith(dayPrefix)) {
                toRemove.add(key);
            }
        }
        
        for (String key : toRemove) {
            knowledge.removeResearch(key);
        }
        
        ResearchManager.syncList.put(player.getName().getString(), true);
    }
    
    @Override
    public String getResearchKey(Player player, Object object) {
        return ""; // Key is determined dynamically in onSuccess
    }
}
