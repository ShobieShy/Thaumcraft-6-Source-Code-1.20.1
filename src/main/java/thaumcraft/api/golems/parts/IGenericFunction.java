package thaumcraft.api.golems.parts;

import thaumcraft.api.golems.IGolemAPI;

/**
 * Shared tick hook for golem part functions (heads, arms, legs, addons).
 */
public interface IGenericFunction {

    /**
     * Called every golem tick so a part can apply movement, particles, or other effects.
     */
    void onUpdateTick(IGolemAPI golem);
}
