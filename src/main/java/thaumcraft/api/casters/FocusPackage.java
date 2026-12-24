package thaumcraft.api.casters;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * A FocusPackage contains the configuration of a focus's spell effect.
 * It holds a list of focus elements (medium, modifiers, effect) that
 * define how the spell behaves.
 */
public class FocusPackage implements IFocusElement {

    /** The elements that make up this focus package */
    public List<IFocusElement> nodes = Collections.synchronizedList(new ArrayList<>());

    /** The world this package is executing in */
    public Level world;

    /** Current processing index */
    public int index = 0;

    /** Cached complexity value */
    private int complexity = -1;

    /** Power multiplier for this package */
    private float power = 1.0f;

    /** Unique ID for tracking this spell cast */
    private long uniqueID;

    /** UUID of the entity that cast this spell */
    private UUID casterUUID;

    /** Cached caster entity */
    private LivingEntity caster;

    public FocusPackage() {
        this.uniqueID = System.currentTimeMillis();
    }

    public FocusPackage(LivingEntity caster) {
        this();
        if (caster != null) {
            this.world = caster.level();
            this.caster = caster;
            this.casterUUID = caster.getUUID();
        }
    }

    @Override
    public String getKey() {
        return "thaumcraft.PACKAGE";
    }

    @Override
    public String getResearch() {
        return null;
    }

    @Override
    public EnumUnitType getType() {
        return EnumUnitType.PACKAGE;
    }

    /**
     * Calculate the complexity (vis cost) of this focus package.
     * Higher complexity = higher vis cost.
     */
    public int getComplexity() {
        if (complexity < 0) {
            complexity = 0;
            for (IFocusElement element : nodes) {
                if (element instanceof FocusNode node) {
                    complexity += node.getComplexity();
                } else {
                    complexity += 5;
                }
            }
        }
        return Math.max(1, complexity);
    }

    /**
     * Get a sorting helper string for comparing focus configurations.
     */
    public int getSortingHelper() {
        StringBuilder sb = new StringBuilder();
        for (IFocusElement element : nodes) {
            sb.append(element.getKey());
            if (element instanceof FocusNode node && node.getSettingList() != null) {
                for (String ns : node.getSettingList()) {
                    sb.append(node.getSettingValue(ns));
                }
            }
        }
        return sb.toString().hashCode();
    }

    /**
     * Serialize this package to NBT for storage.
     */
    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("uid", uniqueID);
        tag.putInt("index", index);
        if (getCasterUUID() != null) {
            tag.putUUID("casterUUID", getCasterUUID());
        }
        tag.putFloat("power", power);
        tag.putInt("complexity", getComplexity());

        ListTag nodeList = new ListTag();
        synchronized (nodes) {
            for (IFocusElement element : nodes) {
                if (element == null || element.getType() == null) {
                    continue;
                }
                CompoundTag nodeTag = new CompoundTag();
                nodeTag.putString("key", element.getKey());
                nodeTag.putString("type", element.getType().name());
                if (element.getType() == EnumUnitType.PACKAGE && element instanceof FocusPackage nested) {
                    nodeTag.put("package", nested.serialize());
                    nodeList.add(nodeTag);
                    break;
                }
                if (element instanceof FocusNode node) {
                    node.serialize(nodeTag);
                    if (node.getSettingList() != null) {
                        for (String ns : node.getSettingList()) {
                            nodeTag.putInt("setting." + ns, node.getSettingValue(ns));
                        }
                    }
                }
                if (element instanceof FocusModSplit split) {
                    nodeTag.put("packages", split.serialize());
                }
                nodeList.add(nodeTag);
            }
        }

        tag.put("nodes", nodeList);
        return tag;
    }

    /**
     * Deserialize this package from NBT.
     */
    public void deserialize(CompoundTag tag) {
        if (tag.contains("uid")) {
            uniqueID = tag.getLong("uid");
        }
        index = tag.getInt("index");
        if (tag.hasUUID("casterUUID")) {
            setCasterUUID(tag.getUUID("casterUUID"));
        }
        if (tag.contains("power")) {
            power = tag.getFloat("power");
        }
        complexity = tag.contains("complexity") ? tag.getInt("complexity") : -1;

        nodes.clear();
        if (tag.contains("nodes", Tag.TAG_LIST)) {
            ListTag nodeList = tag.getList("nodes", Tag.TAG_COMPOUND);
            for (int i = 0; i < nodeList.size(); i++) {
                CompoundTag nodeTag = nodeList.getCompound(i);
                EnumUnitType ut = null;
                if (nodeTag.contains("type")) {
                    try {
                        ut = EnumUnitType.valueOf(nodeTag.getString("type"));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                if (ut == EnumUnitType.PACKAGE) {
                    FocusPackage nested = new FocusPackage();
                    nested.deserialize(nodeTag.getCompound("package"));
                    nodes.add(nested);
                    break;
                }

                String key = nodeTag.getString("key");
                FocusNode node = FocusEngine.createFocusNode(key);
                if (node != null) {
                    node.initialize();
                    node.deserialize(nodeTag);
                    if (node.getSettingList() != null) {
                        for (String ns : node.getSettingList()) {
                            if (nodeTag.contains("setting." + ns)) {
                                node.getSetting(ns).setValue(nodeTag.getInt("setting." + ns));
                            }
                        }
                    }
                    if (node instanceof FocusModSplit split && nodeTag.contains("packages")) {
                        split.deserialize(nodeTag.getCompound("packages"));
                    }
                    node.setPackage(this);
                    nodes.add(node);
                }
            }
        }
    }

    /**
     * Get all effect elements in this package, including nested split packages.
     */
    public FocusEffect[] getFocusEffects() {
        return getFocusEffectsPackage(this);
    }

    private FocusEffect[] getFocusEffectsPackage(FocusPackage fp) {
        ArrayList<FocusEffect> out = new ArrayList<>();
        for (IFocusElement el : fp.nodes) {
            if (el instanceof FocusEffect effect) {
                out.add(effect);
            } else if (el instanceof FocusPackage nested) {
                Collections.addAll(out, getFocusEffectsPackage(nested));
            } else if (el instanceof FocusModSplit split) {
                for (FocusPackage splitPackage : split.getSplitPackages()) {
                    Collections.addAll(out, getFocusEffectsPackage(splitPackage));
                }
            }
        }
        return out.toArray(new FocusEffect[0]);
    }

    /**
     * Get all effect elements in this package.
     */
    public List<IFocusElement> getEffects() {
        List<IFocusElement> effects = new ArrayList<>();
        for (FocusEffect effect : getFocusEffects()) {
            effects.add(effect);
        }
        return effects;
    }

    /**
     * Create a simple focus package with basic settings.
     * This is a helper for creating default focus configurations.
     */
    public static FocusPackage createSimple(String effectKey) {
        FocusPackage pack = new FocusPackage();
        FocusNode touch = FocusEngine.createFocusNode("thaumcraft.TOUCH");
        FocusNode effect = FocusEngine.createFocusNode(effectKey);
        if (touch != null) {
            pack.addNode(touch);
        }
        if (effect != null) {
            pack.addNode(effect);
        }
        pack.complexity = pack.getComplexity();
        return pack;
    }

    // ==================== Node Management ====================

    /**
     * Add a focus node to this package.
     */
    public void addNode(FocusNode node) {
        if (node != null) {
            nodes.add(node);
        }
    }

    public void addNode(IFocusElement element) {
        if (element != null) {
            nodes.add(element);
        }
    }

    /**
     * Set the complexity directly (used during crafting).
     */
    public void setComplexity(int complexity) {
        this.complexity = complexity;
    }

    // ==================== Power ====================

    public float getPower() {
        return power;
    }

    public void setPower(float power) {
        this.power = power;
    }

    public void multiplyPower(float multiplier) {
        this.power *= multiplier;
    }

    // ==================== Unique ID ====================

    public long getUniqueID() {
        return uniqueID;
    }

    public void setUniqueID(long id) {
        this.uniqueID = id;
    }

    public int getExecutionIndex() {
        return index;
    }

    public void setExecutionIndex(int idx) {
        this.index = idx;
    }

    // ==================== Caster ====================

    public UUID getCasterUUID() {
        if (caster != null) {
            casterUUID = caster.getUUID();
        }
        return casterUUID;
    }

    public void setCasterUUID(UUID uuid) {
        this.casterUUID = uuid;
    }

    /**
     * Get the caster entity from the world.
     * Returns null if the caster cannot be found.
     */
    public LivingEntity getCaster() {
        if (caster != null) {
            return caster;
        }
        if (casterUUID == null || world == null) {
            return null;
        }
        if (world instanceof ServerLevel serverLevel) {
            Entity entity = serverLevel.getEntity(casterUUID);
            if (entity instanceof LivingEntity living) {
                caster = living;
                return living;
            }
        }
        for (var player : world.players()) {
            if (casterUUID.equals(player.getUUID())) {
                caster = player;
                return player;
            }
        }
        return null;
    }

    /**
     * Set the caster for this focus package.
     */
    public void setCaster(LivingEntity caster) {
        this.caster = caster;
        if (caster != null) {
            this.casterUUID = caster.getUUID();
            this.world = caster.level();
        }
    }

    public FocusPackage copy(LivingEntity caster) {
        FocusPackage fp = new FocusPackage(caster);
        fp.deserialize(serialize());
        if (caster != null) {
            fp.world = caster.level();
            fp.setCaster(caster);
        }
        return fp;
    }

    public void initialize(LivingEntity caster) {
        if (caster != null) {
            world = caster.level();
            setCaster(caster);
        }
        if (nodes.isEmpty()) {
            return;
        }
        IFocusElement node = nodes.get(0);
        if (node instanceof FocusMediumRoot root && root.supplyTargets() == null) {
            root.setupFromCaster(caster);
        }
    }
}
