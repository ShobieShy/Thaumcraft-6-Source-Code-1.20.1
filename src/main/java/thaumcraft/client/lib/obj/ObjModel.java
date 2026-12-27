package thaumcraft.client.lib.obj;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import thaumcraft.Thaumcraft;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Minimal Wavefront OBJ loader for Thaumcraft's original golem and device models.
 */
@OnlyIn(Dist.CLIENT)
public class ObjModel {

    private static final Map<ResourceLocation, ObjModel> CACHE = new HashMap<>();

    private final Map<String, List<Face>> groups = new HashMap<>();

    public static ObjModel get(ResourceLocation location) {
        return CACHE.computeIfAbsent(location, ObjModel::load);
    }

    private static ObjModel load(ResourceLocation location) {
        ObjModel model = new ObjModel();
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isEmpty()) {
            Thaumcraft.LOGGER.warn("Missing OBJ model {}", location);
            return model;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.get().open(), StandardCharsets.UTF_8))) {
            List<float[]> positions = new ArrayList<>();
            List<float[]> uvs = new ArrayList<>();
            List<float[]> normals = new ArrayList<>();
            String group = "default";
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                switch (parts[0]) {
                    case "v" -> positions.add(new float[]{
                            Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), Float.parseFloat(parts[3])});
                    case "vt" -> uvs.add(new float[]{Float.parseFloat(parts[1]), Float.parseFloat(parts[2])});
                    case "vn" -> normals.add(new float[]{
                            Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), Float.parseFloat(parts[3])});
                    case "g", "o" -> {
                        if (parts.length > 1) {
                            group = parts[1];
                        }
                    }
                    case "f" -> {
                        List<Vertex> verts = new ArrayList<>();
                        for (int i = 1; i < parts.length; i++) {
                            verts.add(parseVertex(parts[i], positions, uvs, normals));
                        }
                        // Fan triangulation
                        for (int i = 1; i < verts.size() - 1; i++) {
                            model.groups.computeIfAbsent(group, key -> new ArrayList<>())
                                    .add(new Face(verts.get(0), verts.get(i), verts.get(i + 1)));
                        }
                    }
                    default -> {
                    }
                }
            }
        } catch (Exception e) {
            Thaumcraft.LOGGER.warn("Failed to load OBJ model {}", location, e);
        }
        return model;
    }

    private static Vertex parseVertex(String token, List<float[]> positions, List<float[]> uvs, List<float[]> normals) {
        String[] bits = token.split("/");
        float[] pos = positions.get(index(bits[0], positions.size()));
        float[] uv = bits.length > 1 && !bits[1].isEmpty() ? uvs.get(index(bits[1], uvs.size())) : new float[]{0, 0};
        float[] n = bits.length > 2 && !bits[2].isEmpty() ? normals.get(index(bits[2], normals.size())) : new float[]{0, 1, 0};
        // Store raw OBJ V. Callers that follow the 1.12 WavefrontObject loader flip it at render time.
        return new Vertex(pos[0], pos[1], pos[2], uv[0], uv[1], n[0], n[1], n[2]);
    }

    private static int index(String raw, int size) {
        int value = Integer.parseInt(raw);
        return value < 0 ? size + value : value - 1;
    }

    public void renderAll(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay) {
        renderAll(poseStack, consumer, packedLight, packedOverlay, true);
    }

    public void renderAll(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, boolean flipV) {
        for (String group : groups.keySet()) {
            renderPart(group, poseStack, consumer, packedLight, packedOverlay, flipV);
        }
    }

    public void renderAllExcept(String excluded, PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay) {
        renderAllExcept(excluded, poseStack, consumer, packedLight, packedOverlay, true);
    }

    public void renderAllExcept(String excluded, PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, boolean flipV) {
        for (String group : groups.keySet()) {
            if (!group.equals(excluded)) {
                renderPart(group, poseStack, consumer, packedLight, packedOverlay, flipV);
            }
        }
    }

    public void renderPart(String group, PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay) {
        renderPart(group, poseStack, consumer, packedLight, packedOverlay, true);
    }

    public void renderPart(String group, PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, boolean flipV) {
        List<Face> faces = groups.get(group);
        if (faces == null) {
            return;
        }
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        for (Face face : faces) {
            putVertex(consumer, pose, normal, face.a, packedLight, packedOverlay, flipV);
            putVertex(consumer, pose, normal, face.b, packedLight, packedOverlay, flipV);
            putVertex(consumer, pose, normal, face.c, packedLight, packedOverlay, flipV);
            // Degenerate fourth vertex keeps the quad-oriented entity consumer happy.
            putVertex(consumer, pose, normal, face.c, packedLight, packedOverlay, flipV);
        }
    }

    public Iterable<String> getPartNames() {
        return groups.keySet();
    }

    private static void putVertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normalMat,
                                  Vertex vertex, int packedLight, int packedOverlay, boolean flipV) {
        Vector3f n = new Vector3f(vertex.nx, vertex.ny, vertex.nz);
        n.mul(normalMat);
        float v = flipV ? 1.0f - vertex.v : vertex.v;
        consumer.vertex(pose, vertex.x, vertex.y, vertex.z)
                .color(255, 255, 255, 255)
                .uv(vertex.u, v)
                .overlayCoords(packedOverlay == 0 ? OverlayTexture.NO_OVERLAY : packedOverlay)
                .uv2(packedLight)
                .normal(n.x(), n.y(), n.z())
                .endVertex();
    }

    private record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
    }

    private record Face(Vertex a, Vertex b, Vertex c) {
    }
}
