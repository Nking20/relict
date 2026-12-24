package com.foam.relict.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Figures are framed by their rendered model, not their often much smaller hit box. */
final class TrophyFigureLayout {
    static final float BASE_HEIGHT = 4 / 16F;
    static final float THUMBNAIL_PITCH = 25;
    static final float THUMBNAIL_YAW = 28;

    private final Extents neutral = new Extents();
    private final Extents angled = new Extents();
    private final Matrix4f angle = view(THUMBNAIL_PITCH);
    private final Vector3f scratch = new Vector3f();

    private static Matrix4f view(float pitch) {
        return new Matrix4f().rotateX((float) Math.toRadians(pitch)).rotateY((float) Math.toRadians(THUMBNAIL_YAW));
    }

    VertexConsumer measure() {
        return new VertexConsumer() {
            @Override
            public VertexConsumer addVertex(float x, float y, float z) {
                if (Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z)) {
                    neutral.include(x, y, z);
                    angle.transformPosition(x, y, z, scratch);
                    angled.include(scratch.x, scratch.y, scratch.z);
                }
                return this;
            }
            @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
            @Override public VertexConsumer setUv(float u, float v) { return this; }
            @Override public VertexConsumer setUv1(int u, int v) { return this; }
            @Override public VertexConsumer setUv2(int u, int v) { return this; }
            @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        };
    }

    boolean usable() { return neutral.populated(); }

    void approximate(float width, float height) {
        var receiver = measure();
        for (float x : new float[]{-width / 2, width / 2})
            for (float y : new float[]{0, height})
                for (float z : new float[]{-width / 2, width / 2}) receiver.addVertex(x, y, z);
    }

    float minY() { return neutral.minY; }

    Frame frame(boolean showBase, boolean thumbnail) {
        Matrix4f rotation = thumbnail ? angle : null;
        Extents figure = thumbnail ? angled : neutral;
        float pitch = thumbnail ? THUMBNAIL_PITCH : 0;
        float modelScale = Math.min(1.70F, Math.min(0.71F / Math.max(0.15F, figure.width()),
                Math.min(0.70F / Math.max(0.15F, figure.height()),
                        0.85F / Math.max(0.15F, figure.depth()))));
        float modelX = -neutral.centerX() * modelScale;
        float modelY = (showBase ? BASE_HEIGHT : 0) - neutral.minY * modelScale + 0.004F;
        float modelZ = -neutral.centerZ() * modelScale;
        Vector3f shift = new Vector3f(modelX, modelY, modelZ);
        if (rotation != null) rotation.transformPosition(shift);
        Extents fitted = new Extents();
        fitted.include(figure.minX * modelScale + shift.x, figure.minY * modelScale + shift.y,
                figure.minZ * modelScale + shift.z);
        fitted.include(figure.maxX * modelScale + shift.x, figure.maxY * modelScale + shift.y,
                figure.maxZ * modelScale + shift.z);
        if (showBase) includeBase(fitted, rotation);
        return frameOf(fitted, modelScale, modelX, modelY, modelZ, pitch, thumbnail ? THUMBNAIL_YAW : 0);
    }

    static Frame emptyFrame(boolean thumbnail) {
        TrophyFigureLayout layout = new TrophyFigureLayout();
        Extents base = new Extents();
        layout.includeBase(base, thumbnail ? layout.angle : null);
        return frameOf(base, 1, 0, 0, 0, thumbnail ? THUMBNAIL_PITCH : 0, thumbnail ? THUMBNAIL_YAW : 0);
    }

    private void includeBase(Extents frame, Matrix4f rotation) {
        for (float x : new float[]{-0.375F, 0.375F})
            for (float y : new float[]{0, BASE_HEIGHT})
                for (float z : new float[]{-0.375F, 0.375F}) {
                    if (rotation != null) {
                        rotation.transformPosition(x, y, z, scratch);
                        frame.include(scratch.x, scratch.y, scratch.z);
                    } else frame.include(x, y, z);
                }
    }

    private static Frame frameOf(Extents extents, float modelScale, float modelX, float modelY, float modelZ,
                                 float pitch, float yaw) {
        float groupScale = Math.min(1.10F, Math.min(0.92F / Math.max(0.15F, extents.width()),
                Math.min(0.92F / Math.max(0.15F, extents.height()), 0.94F / Math.max(0.15F, extents.depth()))));
        return new Frame(groupScale, extents.centerX(), extents.centerY(), extents.centerZ(),
                modelScale, modelX, modelY, modelZ, pitch, yaw);
    }

    record Frame(float groupScale, float centerX, float centerY, float centerZ,
                 float modelScale, float modelX, float modelY, float modelZ, float pitch, float yaw) {}

    private static final class Extents {
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;

        void include(float x, float y, float z) {
            minX = Math.min(minX, x); minY = Math.min(minY, y); minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x); maxY = Math.max(maxY, y); maxZ = Math.max(maxZ, z);
        }
        boolean populated() { return minX <= maxX; }
        float width() { return maxX - minX; }
        float height() { return maxY - minY; }
        float depth() { return maxZ - minZ; }
        float centerX() { return (minX + maxX) * 0.5F; }
        float centerY() { return (minY + maxY) * 0.5F; }
        float centerZ() { return (minZ + maxZ) * 0.5F; }
    }
}
