package thaumcraft;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Resource-level checks for the visual-test bugfixes.
 * These do not boot Minecraft; they verify the assets the client will load.
 */
public class VisualBugfixResourceTest {

    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void modernEntityKeysExistForRegisteredTypes() throws Exception {
        JsonObject lang = readJson(RESOURCES.resolve("assets/thaumcraft/lang/en_us.json"));
        List<String> keys = List.of(
                "entity.thaumcraft.wisp",
                "entity.thaumcraft.fire_bat",
                "entity.thaumcraft.thaumic_slime",
                "entity.thaumcraft.taint_seed",
                "entity.thaumcraft.taint_crawler",
                "entity.thaumcraft.taintacle",
                "entity.thaumcraft.taint_swarm",
                "entity.thaumcraft.brainy_zombie",
                "entity.thaumcraft.eldritch_guardian",
                "entity.thaumcraft.eldritch_crab",
                "entity.thaumcraft.thaumcraft_golem",
                "entity.thaumcraft.pech",
                "entity.thaumcraft.cultist_knight",
                "entity.thaumcraft.arcane_bore",
                "entity.Firebat.name",
                "entity.Taintacle.name"
        );
        for (String key : keys) {
            assertTrue(lang.has(key), "Missing language key " + key);
            assertFalse(lang.get(key).getAsString().isBlank(), "Empty language key " + key);
        }
    }

    @Test
    void scanResearchUsesModernEntityKeys() throws Exception {
        String scans = Files.readString(RESOURCES.resolve("assets/thaumcraft/research/scans.json"));
        assertFalse(scans.contains("entity.Firebat.name"));
        assertFalse(scans.contains("entity.Wisp.name"));
        assertTrue(scans.contains("entity.thaumcraft.fire_bat"));
        assertTrue(scans.contains("entity.thaumcraft.wisp"));
    }

    @Test
    void researchIconsUseModernItemTextureFolder() throws Exception {
        Path research = RESOURCES.resolve("assets/thaumcraft/research");
        try (Stream<Path> files = Files.list(research)) {
            files.filter(path -> path.toString().endsWith(".json")).forEach(path -> {
                try {
                    String text = Files.readString(path);
                    assertFalse(text.contains("textures/items/"), path + " still references textures/items/");
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/item/thaumonomicon.png")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/item/alumentum.png")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/item/seals/seal_pickup.png")));
    }

    @Test
    void restoredBlockModelsAreNotFullCubes() throws Exception {
        assertFalse(Files.readString(RESOURCES.resolve("assets/thaumcraft/models/block/table_wood.json"))
                .contains("cube_all"));
        assertFalse(Files.readString(RESOURCES.resolve("assets/thaumcraft/models/block/table_stone.json"))
                .contains("cube_all"));
        assertFalse(Files.readString(RESOURCES.resolve("assets/thaumcraft/models/block/vis_relay.json"))
                .contains("cube_all"));
        assertFalse(Files.readString(RESOURCES.resolve("assets/thaumcraft/models/block/lamp_arcane.json"))
                .contains("cube_all"));
        assertTrue(Files.readString(RESOURCES.resolve("assets/thaumcraft/models/block/lamp_arcane.json"))
                .contains("thaumcraft:block/lamp"));
    }

    @Test
    void golemAndPressAssetsExist() {
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/models/obj/golem_base.obj")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/models/block/golembuilder.obj")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/entity/golems/mat_wood.png")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/block/golembuilder.png")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/block/vis_relay.png")));
    }

    private static JsonObject readJson(Path path) throws Exception {
        try (var reader = new InputStreamReader(Files.newInputStream(path), StandardCharsets.UTF_8)) {
            JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
            assertNotNull(obj);
            return obj;
        }
    }
}
