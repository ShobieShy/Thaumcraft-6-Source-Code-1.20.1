package thaumcraft.common.golems;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.parts.GolemAddon;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.api.golems.parts.GolemHead;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.api.golems.parts.GolemMaterial;
import thaumcraft.api.golems.parts.PartModel;
import thaumcraft.common.golems.parts.GolemArmDart;
import thaumcraft.common.golems.parts.GolemLegLevitator;
import thaumcraft.common.golems.parts.GolemLegWheels;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * Implementation of IGolemProperties.
 * Packs all golem component data into a long value for efficient storage.
 *
 * Byte layout in long:
 * - Byte 0: Material ID
 * - Byte 1: Head ID
 * - Byte 2: Arms ID
 * - Byte 3: Legs ID
 * - Byte 4: Addon ID
 * - Byte 5: Rank
 * - Bytes 6-7: Reserved
 *
 * Part IDs follow the current port registration order so existing saves stay valid:
 * Heads: BASIC=0, SMART=1, SCOUT=2, then appended SMART_ARMORED=3, SMART_SCOUT=4
 * Arms: BASIC=0, FINE=1, CLAWS=2, BREAKERS=3, then appended DARTS=4
 * Legs: WALKER=0, ROLLER=1, CLIMBER=2, FLYER=3
 * Original 1.12 head order was BASIC, SMART, SMART_ARMORED, SCOUT, SMART_SCOUT.
 * Inserting SMART_ARMORED at id 2 would shift SCOUT and break current port saves,
 * so the missing heads and dart arms are appended.
 */
public class GolemProperties implements IGolemProperties {

    private long data = 0L;
    private Set<EnumGolemTrait> traitCache = null;
    private static boolean registered = false;

    public GolemProperties() {
    }

    @Override
    public Set<EnumGolemTrait> getTraits() {
        if (traitCache == null) {
            traitCache = new HashSet<>();
            GolemMaterial material = getMaterial();
            GolemHead head = getHead();
            GolemArm arms = getArms();
            GolemLeg legs = getLegs();
            GolemAddon addon = getAddon();
            if (material != null) addTraits(material.traits);
            if (head != null) addTraits(head.traits);
            if (arms != null) addTraits(arms.traits);
            if (legs != null) addTraits(legs.traits);
            if (addon != null) addTraits(addon.traits);
        }
        return traitCache;
    }

    private void addTraits(EnumGolemTrait[] traits) {
        if (traits == null) {
            return;
        }
        for (EnumGolemTrait trait : traits) {
            addTraitSmart(trait);
        }
    }

    /**
     * Add a trait, handling opposing traits (they cancel each other out)
     */
    private void addTraitSmart(EnumGolemTrait trait) {
        if (trait.opposite != null && traitCache.contains(trait.opposite)) {
            traitCache.remove(trait.opposite);
        } else {
            traitCache.add(trait);
        }
    }

    @Override
    public boolean hasTrait(EnumGolemTrait trait) {
        return getTraits().contains(trait);
    }

    @Override
    public void setMaterial(GolemMaterial mat) {
        data = setByteInLong(data, mat.id, 0);
        traitCache = null;
    }

    @Override
    public GolemMaterial getMaterial() {
        return GolemMaterial.getById(getByteInLong(data, 0));
    }

    @Override
    public void setHead(GolemHead head) {
        data = setByteInLong(data, head.id, 1);
        traitCache = null;
    }

    @Override
    public GolemHead getHead() {
        return GolemHead.getById(getByteInLong(data, 1));
    }

    @Override
    public void setArms(GolemArm arms) {
        data = setByteInLong(data, arms.id, 2);
        traitCache = null;
    }

    @Override
    public GolemArm getArms() {
        return GolemArm.getById(getByteInLong(data, 2));
    }

    @Override
    public void setLegs(GolemLeg legs) {
        data = setByteInLong(data, legs.id, 3);
        traitCache = null;
    }

    @Override
    public GolemLeg getLegs() {
        return GolemLeg.getById(getByteInLong(data, 3));
    }

    @Override
    public void setAddon(GolemAddon addon) {
        data = setByteInLong(data, addon.id, 4);
        traitCache = null;
    }

    @Override
    public GolemAddon getAddon() {
        return GolemAddon.getById(getByteInLong(data, 4));
    }

    @Override
    public void setRank(int rank) {
        data = setByteInLong(data, (byte) rank, 5);
    }

    @Override
    public int getRank() {
        return getByteInLong(data, 5);
    }

    @Override
    public long toLong() {
        return data;
    }

    public static IGolemProperties fromLong(long d) {
        GolemProperties out = new GolemProperties();
        out.data = d;
        return out;
    }

    @Override
    public ItemStack[] generateComponents() {
        ArrayList<ItemStack> comps = new ArrayList<>();
        if (getMaterial() == null) {
            return new ItemStack[0];
        }
        ItemStack base = getMaterial().componentBase;
        ItemStack mech = getMaterial().componentMechanism;
        addToList(comps, base, 2);
        addToList(comps, mech, 1);
        if (getArms() != null) addToListFromComps(comps, getArms().components, getMaterial());
        if (getLegs() != null) addToListFromComps(comps, getLegs().components, getMaterial());
        if (getHead() != null) addToListFromComps(comps, getHead().components, getMaterial());
        if (getAddon() != null) addToListFromComps(comps, getAddon().components, getMaterial());
        return comps.toArray(new ItemStack[0]);
    }

    private static void addToListFromComps(ArrayList<ItemStack> comps, Object[] objs, GolemMaterial mat) {
        if (objs == null) {
            return;
        }
        for (Object o : objs) {
            if (o instanceof ItemStack stack) {
                addToList(comps, stack, 1);
            } else if (o instanceof String s) {
                if (s.equalsIgnoreCase("base")) {
                    addToList(comps, mat.componentBase, 1);
                } else if (s.equalsIgnoreCase("mech")) {
                    addToList(comps, mat.componentMechanism, 1);
                }
            }
        }
    }

    private static void addToList(ArrayList<ItemStack> comps, ItemStack newItem, int mult) {
        if (newItem == null || newItem.isEmpty()) {
            return;
        }
        for (ItemStack stack : comps) {
            if (ItemStack.isSameItemSameComponents(stack, newItem)) {
                stack.grow(newItem.getCount() * mult);
                return;
            }
        }
        ItemStack stack2 = newItem.copy();
        stack2.setCount(stack2.getCount() * mult);
        comps.add(stack2);
    }

    private static int getByteInLong(long value, int byteIndex) {
        return (int) ((value >> (byteIndex * 8)) & 0xFF);
    }

    private static long setByteInLong(long value, byte newByte, int byteIndex) {
        long mask = ~(0xFFL << (byteIndex * 8));
        return (value & mask) | ((long) (newByte & 0xFF) << (byteIndex * 8));
    }

    /**
     * Register all default golem parts. Called during mod initialization.
     */
    public static void registerDefaultParts() {
        if (registered) {
            return;
        }
        registered = true;

        GolemMaterial.register(new GolemMaterial("WOOD",
                new String[]{"MATSTUDWOOD"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/mat_wood.png"),
                0x4D3B1F, 6, 2, 1,
                new ItemStack(ModBlocks.GREATWOOD_PLANKS.get()),
                new ItemStack(ModItems.MECHANISM_SIMPLE.get()),
                new EnumGolemTrait[]{EnumGolemTrait.LIGHT}));

        GolemMaterial.register(new GolemMaterial("IRON",
                new String[]{"MATSTUDIRON"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/mat_iron.png"),
                0xFFFFFF, 20, 8, 3,
                new ItemStack(ModItems.PLATE_IRON.get()),
                new ItemStack(ModItems.MECHANISM_SIMPLE.get()),
                new EnumGolemTrait[]{EnumGolemTrait.HEAVY, EnumGolemTrait.FIREPROOF, EnumGolemTrait.BLASTPROOF}));

        GolemMaterial.register(new GolemMaterial("CLAY",
                new String[]{"MATSTUDCLAY"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/mat_clay.png"),
                0xC7A37A, 10, 4, 2,
                new ItemStack(Blocks.TERRACOTTA),
                new ItemStack(ModItems.MECHANISM_SIMPLE.get()),
                new EnumGolemTrait[]{EnumGolemTrait.FIREPROOF}));

        GolemMaterial.register(new GolemMaterial("BRASS",
                new String[]{"MATSTUDBRASS"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/mat_brass.png"),
                0xEEA04C, 16, 6, 3,
                new ItemStack(ModItems.PLATE_BRASS.get()),
                new ItemStack(ModItems.MECHANISM_SIMPLE.get()),
                new EnumGolemTrait[]{EnumGolemTrait.LIGHT}));

        GolemMaterial.register(new GolemMaterial("THAUMIUM",
                new String[]{"MATSTUDTHAUMIUM"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/mat_thaumium.png"),
                0x503A72, 24, 10, 4,
                new ItemStack(ModItems.PLATE_THAUMIUM.get()),
                new ItemStack(ModItems.MECHANISM_SIMPLE.get()),
                new EnumGolemTrait[]{EnumGolemTrait.HEAVY, EnumGolemTrait.FIREPROOF, EnumGolemTrait.BLASTPROOF}));

        GolemMaterial.register(new GolemMaterial("VOID",
                new String[]{"MATSTUDVOID"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/mat_void.png"),
                0x160929, 20, 6, 4,
                new ItemStack(ModItems.PLATE_VOID.get()),
                new ItemStack(ModItems.MECHANISM_SIMPLE.get()),
                new EnumGolemTrait[]{EnumGolemTrait.REPAIR}));

        GolemHead.register(new GolemHead("BASIC",
                new String[]{"MINDCLOCKWORK"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/head_basic.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_head_basic.obj"),
                        null, PartModel.EnumAttachPoint.HEAD),
                new Object[]{new ItemStack(ModItems.BRAIN_CLOCKWORK.get())},
                new EnumGolemTrait[]{}));

        GolemHead.register(new GolemHead("SMART",
                new String[]{"MINDBIOTHAUMIC"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/head_smart.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_head_smart.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/golem_head_other.png"),
                        PartModel.EnumAttachPoint.HEAD),
                new Object[]{new ItemStack(ModItems.BRAIN_CURIOUS.get())},
                new EnumGolemTrait[]{EnumGolemTrait.SMART, EnumGolemTrait.FRAGILE}));

        GolemHead.register(new GolemHead("SCOUT",
                new String[]{"GOLEMVISION"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/head_scout.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_head_scout.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/golem_head_other.png"),
                        PartModel.EnumAttachPoint.HEAD),
                new Object[]{new ItemStack(ModItems.BRAIN_CLOCKWORK.get()), new ItemStack(ModItems.GOLEM_MODULE_VISION.get())},
                new EnumGolemTrait[]{EnumGolemTrait.SCOUT, EnumGolemTrait.FRAGILE}));

        // Appended to preserve current port head IDs (SCOUT remains 2).
        GolemHead.register(new GolemHead("SMART_ARMORED",
                new String[]{"MINDBIOTHAUMIC", "GOLEMCOMBATADV"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/head_smartarmor.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_head_smart_armor.obj"),
                        null, PartModel.EnumAttachPoint.HEAD),
                new Object[]{new ItemStack(ModItems.BRAIN_CURIOUS.get()), new ItemStack(ModItems.PLATE_BRASS.get()), "base", new ItemStack(Blocks.WHITE_WOOL)},
                new EnumGolemTrait[]{EnumGolemTrait.SMART}));

        GolemHead.register(new GolemHead("SMART_SCOUT",
                new String[]{"GOLEMVISION", "MINDBIOTHAUMIC"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/head_smartscout.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_head_scout_smart.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/golem_head_other.png"),
                        PartModel.EnumAttachPoint.HEAD),
                new Object[]{new ItemStack(ModItems.BRAIN_CURIOUS.get()), new ItemStack(ModItems.GOLEM_MODULE_VISION.get())},
                new EnumGolemTrait[]{EnumGolemTrait.SCOUT, EnumGolemTrait.SMART, EnumGolemTrait.FRAGILE}));

        GolemArm.register(new GolemArm("BASIC",
                new String[]{"MINDCLOCKWORK"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/arms_basic.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_arms_basic.obj"),
                        null, PartModel.EnumAttachPoint.ARMS),
                new Object[]{},
                new EnumGolemTrait[]{}));

        GolemArm.register(new GolemArm("FINE",
                new String[]{"MATSTUDBRASS"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/arms_fine.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_arms_fine.obj"),
                        null, PartModel.EnumAttachPoint.ARMS),
                new Object[]{new ItemStack(ModItems.MECHANISM_SIMPLE.get()), "base"},
                new EnumGolemTrait[]{EnumGolemTrait.DEFT, EnumGolemTrait.FRAGILE}));

        GolemArm.register(new GolemArm("CLAWS",
                new String[]{"GOLEMCOMBATADV"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/arms_claws.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_arms_claws.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/golem_arms_claws.png"),
                        PartModel.EnumAttachPoint.ARMS),
                new Object[]{new ItemStack(ModItems.GOLEM_MODULE_AGGRESSION.get()), new ItemStack(Items.SHEARS, 2), "base"},
                new EnumGolemTrait[]{EnumGolemTrait.FIGHTER, EnumGolemTrait.CLUMSY, EnumGolemTrait.BRUTAL}));

        GolemArm.register(new GolemArm("BREAKERS",
                new String[]{"GOLEMBREAKER"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/arms_breakers.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_arms_breakers.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/golem_arms_breakers.png"),
                        PartModel.EnumAttachPoint.ARMS),
                new Object[]{new ItemStack(Items.DIAMOND, 2), "base", new ItemStack(Blocks.PISTON, 2)},
                new EnumGolemTrait[]{EnumGolemTrait.BREAKER, EnumGolemTrait.CLUMSY, EnumGolemTrait.BRUTAL}));

        GolemArm.register(new GolemArm("DARTS",
                new String[]{"GOLEMCOMBATADV"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/arms_darts.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_arms_darter.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/golem_arms_darter.png"),
                        PartModel.EnumAttachPoint.ARMS),
                new Object[]{new ItemStack(ModItems.GOLEM_MODULE_AGGRESSION.get()), new ItemStack(Blocks.DISPENSER, 2), new ItemStack(Items.ARROW, 32), "mech"},
                new GolemArmDart(),
                new EnumGolemTrait[]{EnumGolemTrait.FIGHTER, EnumGolemTrait.CLUMSY, EnumGolemTrait.RANGED, EnumGolemTrait.FRAGILE}));

        GolemLeg.register(new GolemLeg("WALKER",
                new String[]{"MINDCLOCKWORK"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/legs_walker.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_legs_walker.obj"),
                        null, PartModel.EnumAttachPoint.LEGS),
                new Object[]{"base", "mech"},
                new EnumGolemTrait[]{}));

        GolemLeg.register(new GolemLeg("ROLLER",
                new String[]{"MINDCLOCKWORK"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/legs_roller.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_legs_wheel.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/golem_legs_wheel.png"),
                        PartModel.EnumAttachPoint.BODY),
                new Object[]{new ItemStack(Items.BOWL, 2), new ItemStack(Items.LEATHER), "mech"},
                new GolemLegWheels(),
                new EnumGolemTrait[]{EnumGolemTrait.WHEELED}));

        GolemLeg.register(new GolemLeg("CLIMBER",
                new String[]{"GOLEMCLIMBER"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/legs_climber.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_legs_climber.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/block/base_metal.png"),
                        PartModel.EnumAttachPoint.LEGS),
                new Object[]{new ItemStack(Items.FLINT, 4), "base", "mech", "mech"},
                new EnumGolemTrait[]{EnumGolemTrait.CLIMBER}));

        GolemLeg.register(new GolemLeg("FLYER",
                new String[]{"GOLEMFLYER"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/legs_flyer.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_legs_floater.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/golem_legs_floater.png"),
                        PartModel.EnumAttachPoint.BODY),
                new Object[]{new ItemStack(ModBlocks.LEVITATOR.get()), new ItemStack(ModItems.PLATE_IRON.get(), 4), new ItemStack(Items.SLIME_BALL), "mech"},
                new GolemLegLevitator(),
                new EnumGolemTrait[]{EnumGolemTrait.FLYER, EnumGolemTrait.FRAGILE}));

        GolemAddon.register(new GolemAddon("NONE",
                new String[]{"MINDCLOCKWORK"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/placeholder.png"),
                null,
                new Object[]{},
                new EnumGolemTrait[]{}));

        GolemAddon.register(new GolemAddon("ARMORED",
                new String[]{"GOLEMCOMBATADV"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/addon_armored.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_armor.obj"),
                        null, PartModel.EnumAttachPoint.BODY),
                new Object[]{"base", "base", "base", "base"},
                new EnumGolemTrait[]{EnumGolemTrait.ARMORED, EnumGolemTrait.HEAVY}));

        GolemAddon.register(new GolemAddon("FIGHTER",
                new String[]{"SEALGUARD"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/addon_fighter.png"),
                null,
                new Object[]{new ItemStack(ModItems.GOLEM_MODULE_AGGRESSION.get()), "mech"},
                new EnumGolemTrait[]{EnumGolemTrait.FIGHTER}));

        GolemAddon.register(new GolemAddon("HAULER",
                new String[]{"MINDCLOCKWORK"},
                ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/addon_hauler.png"),
                new PartModel(ResourceLocation.fromNamespaceAndPath("thaumcraft", "models/obj/golem_hauler.obj"),
                        ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/entity/golems/golem_hauler.png"),
                        PartModel.EnumAttachPoint.BODY),
                new Object[]{new ItemStack(Items.LEATHER), new ItemStack(Blocks.CHEST)},
                new EnumGolemTrait[]{EnumGolemTrait.HAULER}));
    }
}
