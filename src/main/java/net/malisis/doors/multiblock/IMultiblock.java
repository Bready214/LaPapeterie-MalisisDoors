package net.malisis.doors.multiblock;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.malisis.doors.util.AABBUtils;

/**
 * Master block entity of a multiblock structure. Cells are filled with {@link net.malisis.doors.block.PartBlock}
 * that delegate everything to the master (replaces MalisisCore's MultiBlock and ChunkCollision).
 */
public interface IMultiblock
{
	BlockPos getMasterPos();

	/** World positions of every cell, master included. */
	List<BlockPos> getCells();

	/** Bounding boxes relative to the master position, already rotated. */
	List<AABB> getBoxes(boolean collision);

	InteractionResult useCell(BlockPos cell, Player player, InteractionHand hand, BlockHitResult hit);

	default boolean isCellLadder(BlockPos cell)
	{
		return false;
	}

	default void cellNeighborChanged(BlockPos cell)
	{}

	ItemStack getCloneItem();

	default VoxelShape getCellShape(BlockPos cell, boolean collision)
	{
		List<AABB> boxes = getBoxes(collision);
		if (boxes.isEmpty())
			return Shapes.empty();
		BlockPos m = getMasterPos();
		int dx = m.getX() - cell.getX(), dy = m.getY() - cell.getY(), dz = m.getZ() - cell.getZ();
		VoxelShape shape = Shapes.empty();
		AABB unit = new AABB(0, 0, 0, 1, 1, 1);
		for (AABB box : boxes)
		{
			if (box == null)
				continue;
			AABB b = box.move(dx, dy, dz);
			if (!b.intersects(unit))
				continue;
			b = b.intersect(unit);
			if (b.getXsize() <= 0 || b.getYsize() <= 0 || b.getZsize() <= 0)
				continue;
			shape = Shapes.or(shape, AABBUtils.toShape(b));
		}
		return shape;
	}
}
