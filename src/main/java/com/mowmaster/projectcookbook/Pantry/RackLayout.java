package com.mowmaster.projectcookbook.Pantry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where jars sit on a spice rack, in pixels of the rack's own model (facing north: the wall behind it to the south,
 * the shelves at z 8 to 16), and turning those to and from the world for the way it faces.
 * <ul>
 * <li>Small rack: two shelves (tops at y 3 and 10), each 4 small jars across and 2 deep: 16.</li>
 * <li>Large rack: one shelf (top at y 3), 2 large jars across.</li>
 * </ul>
 */
public final class RackLayout {
    private RackLayout() {}

    private static final float[] SMALL_X = {2.6F, 6.2F, 9.8F, 13.4F};
    private static final float[] SMALL_Z = {10.0F, 14.0F};
    private static final float[] SMALL_Y = {3.0F, 10.0F};
    private static final float[] LARGE_X = {4.5F, 11.5F};

    public static int slots(boolean large) {
        return large ? 2 : 16;
    }

    /** A slot's jar base centre, in model pixels: x, y, z. */
    public static float[] position(boolean large, int slot) {
        if (large) return new float[]{LARGE_X[slot], 3.0F, 12.0F};
        int shelf = slot / 8, deep = (slot / 4) % 2, column = slot % 4;
        return new float[]{SMALL_X[column], SMALL_Y[shelf], SMALL_Z[deep]};
    }

    /** The slot at a point (block-local, 0 to 1) in the rack's model space. */
    public static int slotAt(boolean large, double x, double y, double z) {
        double px = x * 16, py = y * 16, pz = z * 16;
        if (large) return px < 8 ? 0 : 1;
        int column = Math.clamp((int) Math.floor(px / 4.0), 0, 3);
        int deep = pz < 12.0 ? 0 : 1;
        int shelf = py < 9.5 ? 0 : 1;
        return shelf * 8 + deep * 4 + column;
    }

    /** A world hit on a rack facing this way, as a point in its model space (0 to 1). */
    public static Vec3 toModel(Direction facing, BlockPos pos, Vec3 hit) {
        double x = hit.x - pos.getX(), y = hit.y - pos.getY(), z = hit.z - pos.getZ();
        return switch (facing) {
            case SOUTH -> new Vec3(1 - x, y, 1 - z);
            case EAST -> new Vec3(z, y, 1 - x);
            case WEST -> new Vec3(1 - z, y, x);
            default -> new Vec3(x, y, z);
        };
    }

    /** A box in model pixels, turned to face this way (in block-local 0 to 1). */
    public static AABB turned(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
        double ax = x0 / 16, ay = y0 / 16, az = z0 / 16, bx = x1 / 16, by = y1 / 16, bz = z1 / 16;
        return switch (facing) {
            case SOUTH -> new AABB(1 - bx, ay, 1 - bz, 1 - ax, by, 1 - az);
            case EAST -> new AABB(1 - bz, ay, ax, 1 - az, by, bx);
            case WEST -> new AABB(az, ay, 1 - bx, bz, by, 1 - ax);
            default -> new AABB(ax, ay, az, bx, by, bz);
        };
    }

    public static VoxelShape shape(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
        return Shapes.create(turned(facing, x0, y0, z0, x1, y1, z1));
    }

    /** The degrees to turn the rack's model (about its centre) to face this way. */
    public static float yRotation(Direction facing) {
        return 180.0F - facing.toYRot();
    }
}
