package thaumcraft.common.entities.projectile;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import thaumcraft.init.ModEntities;

/**
 * Small arrow fired by dart-arm golems. Not pickupable.
 */
public class EntityGolemDart extends AbstractArrow {

    public EntityGolemDart(EntityType<? extends EntityGolemDart> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
    }

    public EntityGolemDart(Level level, double x, double y, double z) {
        super(ModEntities.GOLEM_DART.get(), x, y, z, level, new ItemStack(Items.ARROW), null);
        this.pickup = Pickup.DISALLOWED;
    }

    public EntityGolemDart(Level level, LivingEntity owner) {
        super(ModEntities.GOLEM_DART.get(), owner, level, new ItemStack(Items.ARROW), null);
        this.pickup = Pickup.DISALLOWED;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}
