package me.tuanzi.client.renderer.board;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.tuanzi.util.ModLog;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 轻量级 Bedrock 1.12.0 模型加载器与渲染器：
 * 专用于渲染从 TouhouLittleMaid 移植的五子棋/象棋/国际象棋基岩版方块与棋子模型。
 */
@Environment(EnvType.CLIENT)
public final class SimpleBedrockBlockModel {
    private static final Gson GSON = new Gson();
    private static final Map<Identifier, SimpleBedrockBlockModel> CACHE = new ConcurrentHashMap<>();

    private final Map<String, BedrockPart> partsByName = new HashMap<>();
    private final List<BedrockPart> rootParts = new ArrayList<>();

    private SimpleBedrockBlockModel() {
    }

    public static void clearCache() {
        CACHE.clear();
    }

    public static @Nullable SimpleBedrockBlockModel getOrLoad(Identifier modelLocation) {
        return CACHE.computeIfAbsent(modelLocation, SimpleBedrockBlockModel::loadFromResources);
    }

    private static @Nullable SimpleBedrockBlockModel loadFromResources(Identifier modelLocation) {
        try {
            Optional<Resource> resourceOpt = Minecraft.getInstance().getResourceManager().getResource(modelLocation);
            if (resourceOpt.isEmpty()) {
                ModLog.error("[SimpleBedrockBlockModel] 找不到基岩模型文件: " + modelLocation);
                return null;
            }
            try (InputStreamReader reader = new InputStreamReader(resourceOpt.get().open(), StandardCharsets.UTF_8)) {
                JsonObject root = GSON.fromJson(reader, JsonObject.class);
                return parseNewGeometry(root, modelLocation);
            }
        } catch (Exception e) {
            ModLog.error("[SimpleBedrockBlockModel] 解析基岩模型失败: " + modelLocation, e);
            return null;
        }
    }

    private static @Nullable SimpleBedrockBlockModel parseNewGeometry(JsonObject root, Identifier modelLocation) {
        JsonArray geometries = root.getAsJsonArray("minecraft:geometry");
        if (geometries == null || geometries.isEmpty()) {
            ModLog.error("[SimpleBedrockBlockModel] 模型缺少 minecraft:geometry: " + modelLocation);
            return null;
        }
        JsonObject geom = geometries.get(0).getAsJsonObject();
        JsonObject desc = geom.getAsJsonObject("description");
        int texWidth = desc.get("texture_width").getAsInt();
        int texHeight = desc.get("texture_height").getAsInt();

        JsonArray bonesArr = geom.getAsJsonArray("bones");
        if (bonesArr == null) {
            return new SimpleBedrockBlockModel();
        }

        SimpleBedrockBlockModel model = new SimpleBedrockBlockModel();
        Map<String, float[]> bonePivots = new HashMap<>();

        // 第一遍：注册全部骨骼节点与枢轴
        for (JsonElement elem : bonesArr) {
            JsonObject boneObj = elem.getAsJsonObject();
            String name = boneObj.get("name").getAsString();
            model.partsByName.put(name, new BedrockPart());
            bonePivots.put(name, readFloatArray(boneObj, "pivot", new float[]{0, 0, 0}));
        }

        // 第二遍：构建父子关系、旋转角和 Cube 网格
        for (JsonElement elem : bonesArr) {
            JsonObject boneObj = elem.getAsJsonObject();
            String name = boneObj.get("name").getAsString();
            String parentName = boneObj.has("parent") ? boneObj.get("parent").getAsString() : null;
            boolean boneMirror = boneObj.has("mirror") && boneObj.get("mirror").getAsBoolean();
            float[] bonePivot = bonePivots.get(name);
            float[] boneRot = boneObj.has("rotation") ? readFloatArray(boneObj, "rotation", null) : null;

            BedrockPart part = model.partsByName.get(name);
            if (parentName != null && model.partsByName.containsKey(parentName)) {
                float[] parentPivot = bonePivots.get(parentName);
                part.setPos(
                        bonePivot[0] - parentPivot[0],
                        parentPivot[1] - bonePivot[1],
                        bonePivot[2] - parentPivot[2]
                );
                model.partsByName.get(parentName).children.add(part);
            } else {
                part.setPos(bonePivot[0], 24.0F - bonePivot[1], bonePivot[2]);
                model.rootParts.add(part);
            }

            if (boneRot != null) {
                part.setRotation(degToRad(boneRot[0]), degToRad(boneRot[1]), degToRad(boneRot[2]));
            }

            if (!boneObj.has("cubes")) {
                continue;
            }
            JsonArray cubesArr = boneObj.getAsJsonArray("cubes");
            for (JsonElement cubeElem : cubesArr) {
                JsonObject cubeObj = cubeElem.getAsJsonObject();
                float[] origin = readFloatArray(cubeObj, "origin", new float[]{0, 0, 0});
                float[] size = readFloatArray(cubeObj, "size", new float[]{0, 0, 0});
                float[] uv = readFloatArray(cubeObj, "uv", new float[]{0, 0});
                float inflate = cubeObj.has("inflate") ? cubeObj.get("inflate").getAsFloat() : 0.0F;
                boolean mirror = cubeObj.has("mirror") ? cubeObj.get("mirror").getAsBoolean() : boneMirror;
                float[] cubeRot = cubeObj.has("rotation") ? readFloatArray(cubeObj, "rotation", null) : null;

                if (cubeRot == null) {
                    float ox = origin[0] - bonePivot[0];
                    float oy = bonePivot[1] - origin[1] - size[1];
                    float oz = origin[2] - bonePivot[2];
                    part.cubes.add(new BedrockCubeBox(uv[0], uv[1], ox, oy, oz, size[0], size[1], size[2], inflate, mirror, texWidth, texHeight));
                } else {
                    float[] cubePivot = readFloatArray(cubeObj, "pivot", new float[]{0, 0, 0});
                    BedrockPart cubePart = new BedrockPart();
                    cubePart.setPos(
                            cubePivot[0] - bonePivot[0],
                            bonePivot[1] - cubePivot[1],
                            cubePivot[2] - bonePivot[2]
                    );
                    cubePart.setRotation(degToRad(cubeRot[0]), degToRad(cubeRot[1]), degToRad(cubeRot[2]));
                    float ox = origin[0] - cubePivot[0];
                    float oy = cubePivot[1] - origin[1] - size[1];
                    float oz = origin[2] - cubePivot[2];
                    cubePart.cubes.add(new BedrockCubeBox(uv[0], uv[1], ox, oy, oz, size[0], size[1], size[2], inflate, mirror, texWidth, texHeight));
                    part.children.add(cubePart);
                }
            }
        }
        return model;
    }

    private static float[] readFloatArray(JsonObject obj, String key, float @Nullable [] def) {
        if (!obj.has(key) || !obj.get(key).isJsonArray()) {
            return def;
        }
        JsonArray arr = obj.getAsJsonArray(key);
        float[] res = new float[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            res[i] = arr.get(i).getAsFloat();
        }
        return res;
    }

    private static float degToRad(float degree) {
        return degree * ((float) Math.PI / 180.0F);
    }

    public @Nullable BedrockPart getPart(String name) {
        return partsByName.get(name);
    }

    public void renderAll(Matrix4f basePose, Matrix3f baseNormal, VertexConsumer consumer, int light, int overlay) {
        for (BedrockPart part : rootParts) {
            part.render(basePose, baseNormal, consumer, light, overlay);
        }
    }

    public static final class BedrockPart {
        final List<BedrockCubeBox> cubes = new ArrayList<>();
        final List<BedrockPart> children = new ArrayList<>();
        float x, y, z;
        float xRot, yRot, zRot;

        void setPos(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        void setRotation(float xRot, float yRot, float zRot) {
            this.xRot = xRot;
            this.yRot = yRot;
            this.zRot = zRot;
        }

        public void render(Matrix4f parentPose, Matrix3f parentNormal, VertexConsumer consumer, int light, int overlay) {
            if (cubes.isEmpty() && children.isEmpty()) {
                return;
            }
            Matrix4f pose = new Matrix4f(parentPose).translate(this.x / 16.0F, this.y / 16.0F, this.z / 16.0F);
            Matrix3f normal = new Matrix3f(parentNormal);
            if (xRot != 0.0F || yRot != 0.0F || zRot != 0.0F) {
                pose.rotateZYX(zRot, yRot, xRot);
                normal.rotateZYX(zRot, yRot, xRot);
            }

            Vector3f[] normals = new Vector3f[]{
                    new Vector3f(-normal.m10, -normal.m11, -normal.m12),
                    new Vector3f(normal.m10, normal.m11, normal.m12),
                    new Vector3f(-normal.m20, -normal.m21, -normal.m22),
                    new Vector3f(normal.m20, normal.m21, normal.m22),
                    new Vector3f(-normal.m00, -normal.m01, -normal.m02),
                    new Vector3f(normal.m00, normal.m01, normal.m02)
            };

            for (BedrockCubeBox cube : cubes) {
                cube.compile(pose, normals, consumer, light, overlay);
            }
            for (BedrockPart child : children) {
                child.render(pose, normal, consumer, light, overlay);
            }
        }
    }

    private static final class BedrockCubeBox {
        private static final int[][] VERTEX_ORDER = new int[][]{
                {5, 4, 0, 1},
                {2, 3, 7, 6},
                {1, 0, 3, 2},
                {4, 5, 6, 7},
                {0, 4, 7, 3},
                {5, 1, 2, 6},
        };
        private static final int[][] UV_ORDER_NO_MIRROR = new int[][]{
                {1, 2, 6, 7},
                {2, 3, 7, 6},
                {1, 2, 7, 8},
                {4, 5, 7, 8},
                {0, 1, 7, 8},
                {2, 4, 7, 8},
        };
        private static final int[][] UV_ORDER_MIRRORED = new int[][]{
                {2, 1, 6, 7},
                {3, 2, 7, 6},
                {2, 1, 7, 8},
                {5, 4, 7, 8},
                {4, 2, 7, 8},
                {1, 0, 7, 8},
        };

        private final float x, y, z, width, height, depth;
        private final float[] uvs;
        private final int[][] uvOrder;

        BedrockCubeBox(float texOffX, float texOffY, float x, float y, float z,
                       float width, float height, float depth, float delta, boolean mirror,
                       float texWidth, float texHeight) {
            this.x = (x - delta) / 16.0F;
            this.y = (y - delta) / 16.0F;
            this.z = (z - delta) / 16.0F;
            this.width = (width + delta * 2.0F) / 16.0F;
            this.height = (height + delta * 2.0F) / 16.0F;
            this.depth = (depth + delta * 2.0F) / 16.0F;

            float dx = Mth.floor(width);
            float dy = Mth.floor(height);
            float dz = Mth.floor(depth);
            float scaleU = 1.0F / texWidth;
            float scaleV = 1.0F / texHeight;

            this.uvs = new float[]{
                    scaleU * texOffX,
                    scaleU * (texOffX + dz),
                    scaleU * (texOffX + dz + dx),
                    scaleU * (texOffX + dz + dx + dx),
                    scaleU * (texOffX + dz + dx + dz),
                    scaleU * (texOffX + dz + dx + dz + dx),
                    scaleV * texOffY,
                    scaleV * (texOffY + dz),
                    scaleV * (texOffY + dz + dy)
            };
            this.uvOrder = mirror ? UV_ORDER_MIRRORED : UV_ORDER_NO_MIRROR;
        }

        void compile(Matrix4f pose, Vector3f[] normals, VertexConsumer consumer, int light, int overlay) {
            Vector3f edgeX = new Vector3f(pose.m00(), pose.m01(), pose.m02()).mul(width);
            Vector3f edgeY = new Vector3f(pose.m10(), pose.m11(), pose.m12()).mul(height);
            Vector3f edgeZ = new Vector3f(pose.m20(), pose.m21(), pose.m22()).mul(depth);

            Vector3f[] v = new Vector3f[8];
            v[0] = new Vector3f(x, y, z).mulPosition(pose);
            v[1] = new Vector3f(v[0]).add(edgeX);
            v[2] = new Vector3f(v[1]).add(edgeY);
            v[3] = new Vector3f(v[0]).add(edgeY);
            v[4] = new Vector3f(v[0]).add(edgeZ);
            v[5] = new Vector3f(v[1]).add(edgeZ);
            v[6] = new Vector3f(v[2]).add(edgeZ);
            v[7] = new Vector3f(v[3]).add(edgeZ);

            for (int i = 0; i < 6; i++) {
                Vector3f n = normals[i];
                int[] vo = VERTEX_ORDER[i];
                int[] uo = uvOrder[i];
                consumer.addVertex(v[vo[0]].x, v[vo[0]].y, v[vo[0]].z, 0xFFFFFFFF, uvs[uo[1]], uvs[uo[2]], overlay, light, n.x, n.y, n.z);
                consumer.addVertex(v[vo[1]].x, v[vo[1]].y, v[vo[1]].z, 0xFFFFFFFF, uvs[uo[0]], uvs[uo[2]], overlay, light, n.x, n.y, n.z);
                consumer.addVertex(v[vo[2]].x, v[vo[2]].y, v[vo[2]].z, 0xFFFFFFFF, uvs[uo[0]], uvs[uo[3]], overlay, light, n.x, n.y, n.z);
                consumer.addVertex(v[vo[3]].x, v[vo[3]].y, v[vo[3]].z, 0xFFFFFFFF, uvs[uo[1]], uvs[uo[3]], overlay, light, n.x, n.y, n.z);
            }
        }
    }
}
