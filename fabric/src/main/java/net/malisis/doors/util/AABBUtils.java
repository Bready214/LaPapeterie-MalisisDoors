package net.malisis.doors.util;

import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of MalisisCore's AABBUtils (same rotation conventions : SOUTH = 0, EAST = 1, NORTH = 2, WEST = 3).
 */
public final class AABBUtils
{
	private static final int[] COS = { 1, 0, -1, 0 };
	private static final int[] SIN = { 0, 1, 0, -1 };

	private AABBUtils()
	{}

	public static int getRotationCount(Direction dir)
	{
		if (dir == null)
			return 0;
		return switch (dir)
		{
			case EAST -> 1;
			case NORTH -> 2;
			case WEST -> 3;
			default -> 0;
		};
	}

	public static AABB rotate(AABB aabb, Direction dir)
	{
		if (aabb == null || dir == Direction.SOUTH)
			return aabb;
		int angle = dir.getAxis() == Axis.Y ? dir.getAxisDirection().getStep() : getRotationCount(dir);
		Axis axis = dir.getAxis() == Axis.Y ? Axis.X : Axis.Y;
		return rotate(aabb, angle, axis);
	}

	public static AABB rotate(AABB aabb, int angle)
	{
		return rotate(aabb, angle, Axis.Y);
	}

	public static AABB rotate(AABB aabb, int angle, Axis axis)
	{
		if (aabb == null || angle == 0 || axis == null)
			return aabb;

		int a = -angle & 3;
		int s = SIN[a];
		int c = COS[a];

		aabb = aabb.move(-0.5, -0.5, -0.5);
		double minX = aabb.minX, minY = aabb.minY, minZ = aabb.minZ;
		double maxX = aabb.maxX, maxY = aabb.maxY, maxZ = aabb.maxZ;

		if (axis == Axis.X)
		{
			minY = (aabb.minY * c) - (aabb.minZ * s);
			maxY = (aabb.maxY * c) - (aabb.maxZ * s);
			minZ = (aabb.minY * s) + (aabb.minZ * c);
			maxZ = (aabb.maxY * s) + (aabb.maxZ * c);
		}
		if (axis == Axis.Y)
		{
			minX = (aabb.minX * c) - (aabb.minZ * s);
			maxX = (aabb.maxX * c) - (aabb.maxZ * s);
			minZ = (aabb.minX * s) + (aabb.minZ * c);
			maxZ = (aabb.maxX * s) + (aabb.maxZ * c);
		}
		if (axis == Axis.Z)
		{
			minX = (aabb.minX * c) - (aabb.minY * s);
			maxX = (aabb.maxX * c) - (aabb.maxY * s);
			minY = (aabb.minX * s) + (aabb.minY * c);
			maxY = (aabb.maxX * s) + (aabb.maxY * c);
		}
		//AABB constructor sorts min/max
		return new AABB(minX + 0.5, minY + 0.5, minZ + 0.5, maxX + 0.5, maxY + 0.5, maxZ + 0.5);
	}

	public static VoxelShape toShape(AABB aabb)
	{
		if (aabb == null)
			return Shapes.empty();
		return Shapes.create(aabb);
	}

	public static VoxelShape toShape(List<AABB> aabbs)
	{
		VoxelShape shape = Shapes.empty();
		for (AABB aabb : aabbs)
			if (aabb != null)
				shape = Shapes.joinUnoptimized(shape, Shapes.create(aabb), BooleanOp.OR);
		return shape.optimize();
	}

	/** Clips the shape to the unit block (needed for multiblock cells). */
	public static VoxelShape clipToBlock(VoxelShape shape)
	{
		return Shapes.join(shape, Shapes.block(), BooleanOp.AND);
	}
}
