package net.malisis.doors.multiblock;

import java.util.ArrayList;
import java.util.List;

import net.malisis.doors.blockentity.PartBlockEntity;
import net.malisis.doors.registry.MDBlocks;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

public final class MultiblockHelper
{
	private MultiblockHelper()
	{}

	/** All the block positions covered by the box (relative to master, unrotated), rotated with direction, in world coordinates. */
	public static List<BlockPos> cellsFromBox(BlockPos master, AABB box, Direction dir)
	{
		AABB r = AABBUtils.rotate(box, dir);
		List<BlockPos> cells = new ArrayList<>();
		int x0 = Mth.floor(r.minX + 1.0E-4), x1 = Mth.ceil(r.maxX - 1.0E-4);
		int y0 = Mth.floor(r.minY + 1.0E-4), y1 = Mth.ceil(r.maxY - 1.0E-4);
		int z0 = Mth.floor(r.minZ + 1.0E-4), z1 = Mth.ceil(r.maxZ - 1.0E-4);
		for (int x = x0; x < x1; x++)
			for (int y = y0; y < y1; y++)
				for (int z = z0; z < z1; z++)
					cells.add(master.offset(x, y, z));
		return cells;
	}

	/** Rotates a relative cell position (unrotated coordinates) like {@link AABBUtils#rotate(AABB, Direction)}. */
	public static BlockPos rotateCell(BlockPos rel, Direction dir)
	{
		AABB r = AABBUtils.rotate(new AABB(rel), dir);
		return new BlockPos(Mth.floor(r.minX + 1.0E-4), Mth.floor(r.minY + 1.0E-4), Mth.floor(r.minZ + 1.0E-4));
	}

	public static boolean canPlace(Level level, List<BlockPos> cells, BlockPos except)
	{
		for (BlockPos p : cells)
		{
			if (p.equals(except))
				continue;
			if (!level.isInWorldBounds(p) || !level.getBlockState(p).canBeReplaced())
				return false;
		}
		return true;
	}

	public static void placeParts(Level level, BlockPos master, List<BlockPos> cells)
	{
		for (BlockPos p : cells)
		{
			if (p.equals(master))
				continue;
			level.setBlock(p, MDBlocks.MULTIBLOCK_PART.get().defaultBlockState(), Block.UPDATE_ALL);
			if (level.getBlockEntity(p) instanceof PartBlockEntity part)
				part.setMaster(master);
		}
	}

	public static void removeParts(Level level, BlockPos master, List<BlockPos> cells)
	{
		for (BlockPos p : cells)
		{
			if (p.equals(master))
				continue;
			if (level.getBlockEntity(p) instanceof PartBlockEntity part && master.equals(part.getMaster()))
				level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	public static IMultiblock getMaster(BlockGetter level, BlockPos pos)
	{
		BlockEntity be = level.getBlockEntity(pos);
		if (be instanceof IMultiblock mb)
			return mb;
		if (be instanceof PartBlockEntity part && part.getMaster() != null && level.getBlockEntity(part.getMaster()) instanceof IMultiblock mb)
			return mb;
		return null;
	}
}
