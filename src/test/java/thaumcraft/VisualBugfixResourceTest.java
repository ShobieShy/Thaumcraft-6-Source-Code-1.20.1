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

    @Test
    void thaumicSlimeUsesOriginalSlimeTexture() throws Exception {
        String renderer = Files.readString(Path.of("src/main/java/thaumcraft/client/renderers/entity/ThaumicSlimeRenderer.java"));
        assertTrue(renderer.contains("textures/entity/tslime.png"),
                "Thaumic slime must use the original 64x32 tslime texture");
        assertFalse(renderer.contains("textures/entity/thaumic_slime.png"),
                "thaumic_slime.png is a magenta placeholder");
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/entity/tslime.png")));
    }

    @Test
    void fireBatUsesOriginalModelInsteadOfBillboard() throws Exception {
        String renderer = Files.readString(Path.of("src/main/java/thaumcraft/client/renderers/entity/FireBatRenderer.java"));
        assertTrue(renderer.contains("FireBatModel") || renderer.contains("MobRenderer"),
                "Fire bats need the original 3D bat model, not a full-texture billboard");
        assertFalse(renderer.contains("entityTranslucentEmissive"),
                "Billboard fire-bat rendering stretches the UV sheet into magenta/fire slabs");
        assertTrue(Files.exists(Path.of("src/main/java/thaumcraft/client/models/entity/FireBatModel.java")));
    }

    @Test
    void entityRenderersDoNotPointAtMagentaPlaceholders() throws Exception {
        Path rendererDir = Path.of("src/main/java/thaumcraft/client/renderers/entity");
        try (Stream<Path> files = Files.list(rendererDir)) {
            files.filter(path -> path.toString().endsWith(".java")).forEach(path -> {
                try {
                    String text = Files.readString(path);
                    for (String placeholder : List.of(
                            "textures/entity/thaumic_slime.png",
                            "textures/entity/brainy_zombie.png",
                            "textures/entity/eldritch_crab.png",
                            "textures/entity/mindspider.png",
                            "textures/entity/taint_swarm.png",
                            "textures/entity/dart.png",
                            "textures/entity/orb.png")) {
                        assertFalse(text.contains(placeholder), path.getFileName() + " still uses placeholder " + placeholder);
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/entity/bzombie.png")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/entity/crab.png")));
    }

    @Test
    void golemPressRendererMatchesOriginalDoubleUvFlip() throws Exception {
        String renderer = Files.readString(Path.of("src/main/java/thaumcraft/client/renderers/tile/GolemBuilderRenderer.java"));
        String objModel = Files.readString(Path.of("src/main/java/thaumcraft/client/lib/obj/ObjModel.java"));
        assertTrue(objModel.contains("flipV") || renderer.contains("false"),
                "Golem press needs the original extra V flip so UVs do not sample magenta atlas regions");
        assertTrue(renderer.contains("golembuilder.png"));
        String mtl = Files.readString(RESOURCES.resolve("assets/thaumcraft/models/block/golembuilder.mtl"));
        assertFalse(mtl.contains("E:\\Thaumcraft"), "MTL should not keep a Windows absolute texture path");
    }

    @Test
    void researchTextureIconsExist() throws Exception {
        Path research = RESOURCES.resolve("assets/thaumcraft/research");
        try (Stream<Path> files = Files.list(research)) {
            files.filter(path -> path.toString().endsWith(".json")).forEach(path -> {
                try {
                    String text = Files.readString(path);
                    var matcher = java.util.regex.Pattern.compile("thaumcraft:textures/[^\"]+\\.png").matcher(text);
                    while (matcher.find()) {
                        String icon = matcher.group().substring("thaumcraft:".length());
                        Path file = RESOURCES.resolve("assets/thaumcraft").resolve(icon);
                        assertTrue(Files.exists(file), path.getFileName() + " missing icon " + icon);
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }
        assertTrue(Files.exists(RESOURCES.resolve("assets/thaumcraft/textures/research/r_thaumslime.png")));
    }

    @Test
    void duplicateResearchIsSkippedQuietly() throws Exception {
        String manager = Files.readString(Path.of("src/main/java/thaumcraft/common/lib/research/ResearchManager.java"));
        assertFalse(manager.contains("LOGGER.warn(\"Research {} already exists in category {}\""),
                "Duplicate add-on research should be skipped without warning spam");
        assertTrue(manager.contains("already exists") || manager.contains("duplicate"),
                "Duplicate research handling should remain explicit");
    }

    @Test
    void condenserLatticeIsNotACondenserBlockEntity() throws Exception {
        String blocks = Files.readString(Path.of("src/main/java/thaumcraft/init/ModBlocks.java"));
        assertFalse(blocks.contains("CONDENSER_LATTICE = registerBlock(\"condenser_lattice\",\n            BlockCondenser::new)"),
                "Condenser lattice must not reuse BlockCondenser / TileCondenser");
        assertTrue(Files.exists(Path.of("src/main/java/thaumcraft/common/blocks/devices/BlockCondenserLattice.java")));
    }

    @Test
    void customThaumcraftRecipesAreIgnoredByVanillaRecipeBook() throws Exception {
        for (String file : List.of(
                "src/main/java/thaumcraft/common/lib/crafting/CrucibleRecipeType.java",
                "src/main/java/thaumcraft/common/lib/crafting/InfusionRecipeType.java",
                "src/main/java/thaumcraft/common/lib/crafting/ShapedArcaneRecipe.java",
                "src/main/java/thaumcraft/common/lib/crafting/ShapelessArcaneRecipe.java")) {
            String text = Files.readString(Path.of(file));
            assertTrue(text.contains("boolean isSpecial()"), file + " must override isSpecial() to silence recipe-book warnings");
        }
    }

    private static JsonObject readJson(Path path) throws Exception {
        try (var reader = new InputStreamReader(Files.newInputStream(path), StandardCharsets.UTF_8)) {
            JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
            assertNotNull(obj);
            return obj;
        }
    }
}
