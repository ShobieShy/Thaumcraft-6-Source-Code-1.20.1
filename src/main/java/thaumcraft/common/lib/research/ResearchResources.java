package thaumcraft.common.lib.research;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import thaumcraft.Thaumcraft;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads research JSON from the owning mod's files.
 * 1.20.1 isolates each mod on its own classloader, so
 * {@code ResearchManager.class.getResourceAsStream} cannot see add-on assets.
 */
public final class ResearchResources {

    private ResearchResources() {
    }

    public static InputStream openResearchJson(ResourceLocation loc) {
        String relative = loc.getPath();
        if (!relative.endsWith(".json")) {
            relative += ".json";
        }
        String assetPath = "assets/" + loc.getNamespace() + "/" + relative;

        InputStream fromMod = openFromModFile(loc.getNamespace(), assetPath);
        if (fromMod != null) {
            return fromMod;
        }

        ClassLoader context = Thread.currentThread().getContextClassLoader();
        if (context != null) {
            InputStream stream = context.getResourceAsStream(assetPath);
            if (stream != null) {
                return stream;
            }
        }

        InputStream own = ResearchResources.class.getResourceAsStream("/" + assetPath);
        if (own != null) {
            return own;
        }

        Thaumcraft.LOGGER.debug("Research resource not found on any loader: {}", assetPath);
        return null;
    }

    private static InputStream openFromModFile(String modId, String assetPath) {
        try {
            IModFileInfo info = ModList.get().getModFileById(modId);
            if (info == null || info.getFile() == null) {
                return null;
            }
            Path path = info.getFile().findResource(assetPath.split("/"));
            if (path != null && Files.exists(path)) {
                return Files.newInputStream(path);
            }
        } catch (IOException | RuntimeException e) {
            Thaumcraft.LOGGER.debug("Unable to open {} from mod file {}: {}", assetPath, modId, e.toString());
        }
        return null;
    }

    /**
     * Convert leftover 1.12 {@code textures/items/} icon paths to 1.20 {@code textures/item/}.
     */
    public static String modernizeTexturePath(String icon) {
        if (icon == null) {
            return null;
        }
        return icon.replace(":textures/items/", ":textures/item/");
    }
}
