package com.foam.relict.client;

import java.util.ArrayList;
import java.util.SplittableRandom;

/**
 * Standalone math/VertexConsumer check, not a launched Minecraft client. Compile this
 * class and TrophyFigureLayout against the usual NeoForge mapped artifacts.
 */
public final class TrophyFigureLayoutProof {
    private static final double EPSILON = 0.0001;
    private record Point(double x, double y, double z) {}

    public static void main(String[] args) {
        SplittableRandom random = new SplittableRandom(102);
        int checks = 0;
        for (int i = 0; i < 500; i++) {
            float width = (float) random.nextDouble(0.03, 12);
            float height = (float) random.nextDouble(0.03, 12);
            float depth = (float) random.nextDouble(0.03, 16);
            var input = corners(random.nextDouble(-1, 1), random.nextDouble(-1, 1), random.nextDouble(-1, 1),
                    width, height, depth);
            var layout = new TrophyFigureLayout();
            var vertex = layout.measure();
            vertex.addVertex(Float.NaN, 0, 0);
            require(!layout.usable(), "nonfinite positions ignored");
            for (Point p : input) vertex.addVertex((float)p.x, (float)p.y, (float)p.z);
            require(layout.usable(), "valid probes measure");
            for (boolean showBase : new boolean[]{true, false}) {
                for (boolean thumbnail : new boolean[]{true, false}) {
                    var frame = layout.frame(showBase, thumbnail);
                    require(frame.pitch() == (thumbnail ? TrophyFigureLayout.THUMBNAIL_PITCH : 0),
                            "every thumbnail uses the same camera pitch");
                    require(frame.yaw() == (thumbnail ? TrophyFigureLayout.THUMBNAIL_YAW : 0),
                            "every thumbnail uses the same camera yaw");
                    double bottom = Double.POSITIVE_INFINITY;
                    for (Point p : input) {
                        var q = new Point(p.x * frame.modelScale() + frame.modelX(),
                                p.y * frame.modelScale() + frame.modelY(), p.z * frame.modelScale() + frame.modelZ());
                        bottom = Math.min(bottom, q.y);
                        assertViewport(frame, q);
                    }
                    require(Math.abs(bottom - (showBase ? .254 : .004)) <= EPSILON, "feet align with actual support plane");
                    if (showBase)
                        for (Point p : corners(-.375, 0, -.375, .75, .25, .75)) assertViewport(frame, p);
                    checks++;
                }
            }
        }
        for (boolean thumbnail : new boolean[]{true, false})
            for (Point p : corners(-.375, 0, -.375, .75, .25, .75))
                assertViewport(TrophyFigureLayout.emptyFrame(thumbnail), p);
        System.out.println("Verified " + checks + " thumbnail/object and visible/hidden fits; both empty-pedestal views fit.");
    }

    private static ArrayList<Point> corners(double x, double y, double z, double width, double height, double depth) {
        var list = new ArrayList<Point>(8);
        for (double xx : new double[]{x, x + width})
            for (double yy : new double[]{y, y + height})
                for (double zz : new double[]{z, z + depth}) list.add(new Point(xx, yy, zz));
        return list;
    }

    private static void assertViewport(TrophyFigureLayout.Frame f, Point p) {
        double yaw = Math.toRadians(f.yaw()), pitch = Math.toRadians(f.pitch());
        double x = Math.cos(yaw) * p.x + Math.sin(yaw) * p.z;
        double z = -Math.sin(yaw) * p.x + Math.cos(yaw) * p.z;
        double y = Math.cos(pitch) * p.y - Math.sin(pitch) * z;
        z = Math.sin(pitch) * p.y + Math.cos(pitch) * z;
        require(Math.abs((x - f.centerX()) * f.groupScale()) <= .46 + EPSILON, "viewport x");
        require(Math.abs((y - f.centerY()) * f.groupScale()) <= .46 + EPSILON, "viewport y");
        require(Math.abs((z - f.centerZ()) * f.groupScale()) <= .47 + EPSILON, "viewport z");
    }

    private static void require(boolean yes, String context) {
        if (!yes) throw new AssertionError(context);
    }
}
