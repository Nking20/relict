package com.foam.relict.client;

import com.foam.relict.earth.EarthMobs;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

final class EarthMobAssets {
    private static final float PIXEL = 1.0F / 16;
    private static volatile Map<String, Mesh> models = Map.of();

    private EarthMobAssets() {}

    static void reload(ResourceManager manager) {
        var loaded = new HashMap<String, Mesh>();
        for (String name : List.of("skeleton_wolf", "melon_golem", "melon_seed")) {
            var id = EarthMobs.id("earth/" + name + ".json");
            var resource = manager.getResource(id);
            if (resource.isEmpty() || manager.getResource(texture(name)).isEmpty()
                    || (name.equals("skeleton_wolf") && manager.getResource(texture("skeleton_wolf_angry")).isEmpty())) {
                continue;
            }
            try (var reader = resource.get().openAsReader()) {
                loaded.put(name, Mesh.parse(JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (Exception error) {
                LogUtils.getLogger().warn("Could not load local Earth mesh {}", id, error);
            }
        }
        models = Map.copyOf(loaded);
    }

    static ResourceLocation texture(String name) {
        return EarthMobs.id("textures/entity/earth/" + name + ".png");
    }

    static Mesh model(String name) {
        return models.get(name);
    }

    record Vec(float x, float y, float z) {
        private static final Vec ZERO = new Vec(0, 0, 0);

        Vec plus(Vec other) {
            return new Vec(x + other.x, y + other.y, z + other.z);
        }

        Vec minus(Vec other) {
            return new Vec(x - other.x, y - other.y, z - other.z);
        }

        void translate(PoseStack stack) {
            stack.translate(x * PIXEL, -y * PIXEL, z * PIXEL);
        }

        void rotate(PoseStack stack) {
            if (x != 0 || y != 0 || z != 0) {
                stack.mulPose(new Quaternionf().rotationZYX(-z * Mth.DEG_TO_RAD, y * Mth.DEG_TO_RAD, -x * Mth.DEG_TO_RAD));
            }
        }
    }

    record Motion(Vec offset, Vec rotation) {
        static final Motion STILL = new Motion(Vec.ZERO, Vec.ZERO);

        static Motion rotation(float x, float y, float z) {
            return new Motion(Vec.ZERO, new Vec(x, y, z));
        }
    }

    record Mesh(List<Part> roots, Map<String, Tracks> animation) {
        static Mesh parse(JsonObject json) {
            var descriptions = json.getAsJsonArray("parts").asList().stream().map(part -> Part.read(part.getAsJsonObject())).toList();
            var roots = descriptions.stream().filter(part -> part.parent() == null)
                    .map(part -> part.withChildren(descriptions)).toList();
            if (roots.isEmpty()) {
                throw new IllegalArgumentException("Earth mesh has no root");
            }
            var tracks = new HashMap<String, Tracks>();
            json.getAsJsonObject("animation").asMap().forEach((name, value) -> {
                var channel = value.getAsJsonObject();
                tracks.put(name, new Tracks(readFrames(channel.getAsJsonArray("position")), readFrames(channel.getAsJsonArray("rotation"))));
            });
            return new Mesh(roots, Map.copyOf(tracks));
        }

        Motion animate(String part, float time) {
            Tracks tracks = animation.get(part);
            return tracks == null ? Motion.STILL : new Motion(sample(tracks.position(), time), sample(tracks.rotation(), time));
        }

        void render(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color,
                    Function<String, Motion> animator, Predicate<String> visible) {
            for (Part root : roots) {
                root.render(stack, buffer, light, overlay, color, Vec.ZERO, animator, visible);
            }
        }
    }

    private record Part(String name, String parent, Vec pivot, Vec rotation, float[] vertices, List<Part> children) {
        static Part read(JsonObject json) {
            var data = json.getAsJsonArray("vertices");
            float[] vertices = new float[data.size()];
            if (vertices.length % 32 != 0) {
                throw new IllegalArgumentException("Incomplete face in Earth mesh");
            }
            for (int i = 0; i < vertices.length; i++) {
                vertices[i] = data.get(i).getAsFloat();
            }
            String parent = json.get("parent").isJsonNull() ? null : json.get("parent").getAsString();
            return new Part(json.get("name").getAsString(), parent, vector(json.getAsJsonArray("pivot"), 0),
                    vector(json.getAsJsonArray("rotation"), 0), vertices, List.of());
        }

        Part withChildren(List<Part> bones) {
            return new Part(name, parent, pivot, rotation, vertices,
                    bones.stream().filter(part -> name.equals(part.parent()))
                            .map(part -> part.withChildren(bones)).toList());
        }

        void render(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color, Vec origin,
                    Function<String, Motion> animator, Predicate<String> visible) {
            if (!visible.test(name)) {
                return;
            }
            Motion motion = animator.apply(name);
            stack.pushPose();
            pivot.minus(origin).plus(motion.offset()).translate(stack);
            rotation.plus(motion.rotation()).rotate(stack);
            var pose = stack.last();
            for (int i = 0; i < vertices.length; i += 8) {
                buffer.addVertex(pose, (vertices[i] - pivot.x()) * PIXEL, (pivot.y() - vertices[i + 1]) * PIXEL,
                                (vertices[i + 2] - pivot.z()) * PIXEL)
                        .setColor(color).setUv(vertices[i + 6], vertices[i + 7]).setOverlay(overlay).setLight(light)
                        .setNormal(pose, vertices[i + 3], -vertices[i + 4], vertices[i + 5]);
            }
            for (Part child : children) {
                child.render(stack, buffer, light, overlay, color, pivot, animator, visible);
            }
            stack.popPose();
        }
    }

    private record Frame(float seconds, Vec value) {}

    private record Tracks(List<Frame> position, List<Frame> rotation) {}

    private static List<Frame> readFrames(JsonArray data) {
        if (data == null) {
            return List.of();
        }
        return data.asList().stream().map(entry -> {
            var values = entry.getAsJsonArray();
            return new Frame(values.get(0).getAsFloat(), vector(values, 1));
        }).toList();
    }

    private static Vec vector(JsonArray data, int offset) {
        return new Vec(data.get(offset).getAsFloat(), data.get(offset + 1).getAsFloat(), data.get(offset + 2).getAsFloat());
    }

    private static Vec sample(List<Frame> frames, float time) {
        if (frames.isEmpty()) {
            return Vec.ZERO;
        }
        Frame a = frames.getFirst();
        for (int i = 1; i < frames.size(); i++) {
            Frame b = frames.get(i);
            if (time <= b.seconds()) {
                float t = Mth.clamp((time - a.seconds()) / (b.seconds() - a.seconds()), 0, 1);
                return new Vec(Mth.lerp(t, a.value().x(), b.value().x()),
                        Mth.lerp(t, a.value().y(), b.value().y()), Mth.lerp(t, a.value().z(), b.value().z()));
            }
            a = b;
        }
        return a.value();
    }
}
