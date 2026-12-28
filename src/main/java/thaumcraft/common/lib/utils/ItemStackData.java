package thaumcraft.common.lib.utils;

import thaumcraft.common.lib.utils.ItemStackData;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import javax.annotation.Nullable;

/**
 * 1.21.1 stand-in for the removed ItemStack NBT helpers.
 * Custom data is stored in {@link DataComponents#CUSTOM_DATA} and written back on mutation.
 */
public final class ItemStackData {

    private ItemStackData() {
    }

    public static boolean hasTag(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.has(DataComponents.CUSTOM_DATA);
    }

    @Nullable
    public static CompoundTag getTag(ItemStack stack) {
        if (!hasTag(stack)) {
            return null;
        }
        return new LiveTag(stack, stack.get(DataComponents.CUSTOM_DATA).copyTag());
    }

    public static CompoundTag getOrCreateTag(ItemStack stack) {
        CompoundTag existing = getTag(stack);
        if (existing != null) {
            return existing;
        }
        LiveTag created = new LiveTag(stack, new CompoundTag());
        created.flush();
        return created;
    }

    public static void setTag(ItemStack stack, CompoundTag tag) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (tag == null || tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag.copy()));
        }
    }

    public static HolderLookup.Provider fallbackRegistries() {
        return RegistryAccess.EMPTY;
    }

    public static CompoundTag saveStack(ItemStack stack, HolderLookup.Provider registries) {
        if (stack == null || stack.isEmpty()) {
            return new CompoundTag();
        }
        Tag saved = stack.save(registries == null ? fallbackRegistries() : registries);
        return saved instanceof CompoundTag compound ? compound : new CompoundTag();
    }

    public static ItemStack loadStack(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null || tag.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return ItemStack.parseOptional(registries == null ? fallbackRegistries() : registries, tag);
    }

    @Nullable
    public static CompoundTag getTagElement(ItemStack stack, String key) {
        CompoundTag tag = getTag(stack);
        if (tag != null && tag.contains(key, Tag.TAG_COMPOUND)) {
            return tag.getCompound(key);
        }
        return null;
    }

    public static CompoundTag getOrCreateTagElement(ItemStack stack, String key) {
        CompoundTag tag = getOrCreateTag(stack);
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            CompoundTag child = new CompoundTag();
            tag.put(key, child);
            return child;
        }
        return tag.getCompound(key);
    }

    public static void addTagElement(ItemStack stack, String key, Tag value) {
        getOrCreateTag(stack).put(key, value);
    }

    /**
     * CompoundTag that writes through to the owning stack after every mutation.
     */
    private static final class LiveTag extends CompoundTag {
        private final ItemStack stack;

        private LiveTag(ItemStack stack, CompoundTag source) {
            this.stack = stack;
            this.merge(source);
        }

        private void flush() {
            ItemStackData.setTag(this.stack, this);
        }

        @Override
        public Tag put(String key, Tag value) {
            Tag result = super.put(key, value);
            flush();
            return result;
        }

        @Override
        public void putByte(String key, byte value) {
            super.putByte(key, value);
            flush();
        }

        @Override
        public void putShort(String key, short value) {
            super.putShort(key, value);
            flush();
        }

        @Override
        public void putInt(String key, int value) {
            super.putInt(key, value);
            flush();
        }

        @Override
        public void putLong(String key, long value) {
            super.putLong(key, value);
            flush();
        }

        @Override
        public void putUUID(String key, java.util.UUID value) {
            super.putUUID(key, value);
            flush();
        }

        @Override
        public void putFloat(String key, float value) {
            super.putFloat(key, value);
            flush();
        }

        @Override
        public void putDouble(String key, double value) {
            super.putDouble(key, value);
            flush();
        }

        @Override
        public void putString(String key, String value) {
            super.putString(key, value);
            flush();
        }

        @Override
        public void putByteArray(String key, byte[] value) {
            super.putByteArray(key, value);
            flush();
        }

        @Override
        public void putIntArray(String key, int[] value) {
            super.putIntArray(key, value);
            flush();
        }

        @Override
        public void putLongArray(String key, long[] value) {
            super.putLongArray(key, value);
            flush();
        }

        @Override
        public void putBoolean(String key, boolean value) {
            super.putBoolean(key, value);
            flush();
        }

        @Override
        public void remove(String key) {
            super.remove(key);
            flush();
        }

        @Override
        public CompoundTag merge(CompoundTag other) {
            CompoundTag result = super.merge(other);
            flush();
            return result;
        }

        @Override
        public CompoundTag getCompound(String key) {
            CompoundTag child = super.getCompound(key);
            return new NestedLiveTag(this, child);
        }
    }

    private static final class NestedLiveTag extends CompoundTag {
        private final LiveTag root;

        private NestedLiveTag(LiveTag root, CompoundTag source) {
            this.root = root;
            super.merge(source);
        }

        private void flush() {
            this.root.flush();
        }

        @Override
        public Tag put(String key, Tag value) {
            Tag result = super.put(key, value);
            flush();
            return result;
        }

        @Override
        public void putByte(String key, byte value) {
            super.putByte(key, value);
            flush();
        }

        @Override
        public void putShort(String key, short value) {
            super.putShort(key, value);
            flush();
        }

        @Override
        public void putInt(String key, int value) {
            super.putInt(key, value);
            flush();
        }

        @Override
        public void putLong(String key, long value) {
            super.putLong(key, value);
            flush();
        }

        @Override
        public void putFloat(String key, float value) {
            super.putFloat(key, value);
            flush();
        }

        @Override
        public void putDouble(String key, double value) {
            super.putDouble(key, value);
            flush();
        }

        @Override
        public void putString(String key, String value) {
            super.putString(key, value);
            flush();
        }

        @Override
        public void putBoolean(String key, boolean value) {
            super.putBoolean(key, value);
            flush();
        }

        @Override
        public void remove(String key) {
            super.remove(key);
            flush();
        }
    }
}
