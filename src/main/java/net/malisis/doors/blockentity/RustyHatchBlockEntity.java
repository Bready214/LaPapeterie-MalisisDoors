package net.malisis.doors.blockentity;

import java.util.ArrayList;
import java.util.List;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorState;
import net.malisis.doors.block.RustyHatchBlock;
import net.malisis.doors.multiblock.IMultiblock;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDItems;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

public class RustyHatchBlockEntity extends DoorBlockEntity implements IMultiblock
{
	public static final AABB BOTTOM_REGION = new AABB(-1, -2, 0, 1, 1, 2);
	public static final AABB TOP_REGION = new AABB(-1, 0, 0, 1, 3, 2);
	private static final DoorDescriptor DESCRIPTOR = new DoorDescriptor().movement("rusty_hatch").sound("rusty_hatch").doubleDoor(false)
			.openingTime(60);

	public RustyHatchBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.RUSTY_HATCH.get(), pos, state);
	}

	@Override
	public DoorDescriptor getDescriptor()
	{
		return DESCRIPTOR;
	}

	public boolean isTop()
	{
		BlockState s = getBlockState();
		return s.hasProperty(RustyHatchBlock.TOP) && s.getValue(RustyHatchBlock.TOP);
	}

	@Override
	public boolean isOpened(BlockState s)
	{
		return false;
	}

	@Override
	public boolean isOpened()
	{
		return state == DoorState.OPENED;
	}

	@Override
	public DoorBlockEntity getDoubleDoor()
	{
		return null;
	}

	@Override
	protected void applyOpenState(boolean opened)
	{}

	@Override
	public void openOrCloseDoor()
	{
		if (state != DoorState.CLOSED && state != DoorState.OPENED)
			return;
		super.openOrCloseDoor();
	}

	public AABB getRegion()
	{
		return isTop() ? TOP_REGION : BOTTOM_REGION;
	}

	public boolean shouldLadder(BlockPos pos)
	{
		if (level == null)
			return false;
		Direction dir = getDirection();
		if (pos.getZ() == worldPosition.getZ() && (dir == Direction.NORTH || dir == Direction.SOUTH))
			return false;
		if (pos.getX() == worldPosition.getX() && (dir == Direction.WEST || dir == Direction.EAST))
			return false;
		BlockPos wall = pos.relative(dir);
		return level.getBlockState(wall).isFaceSturdy(level, wall, dir.getOpposite());
	}

	//#region IMultiblock
	@Override
	public BlockPos getMasterPos()
	{
		return worldPosition;
	}

	@Override
	public List<BlockPos> getCells()
	{
		return MultiblockHelper.cellsFromBox(worldPosition, getRegion(), getDirection());
	}

	/** Relative (unrotated) cells of the region. */
	public List<BlockPos> getRelativeCells()
	{
		AABB r = getRegion();
		List<BlockPos> list = new ArrayList<>();
		for (int x = (int) r.minX; x < r.maxX; x++)
			for (int y = (int) r.minY; y < r.maxY; y++)
				for (int z = (int) r.minZ; z < r.maxZ; z++)
					list.add(new BlockPos(x, y, z));
		return list;
	}

	@Override
	public List<AABB> getBoxes(boolean collision)
	{
		List<AABB> boxes = new ArrayList<>();
		Direction dir = getDirection();
		if (collision)
		{
			for (BlockPos rel : getRelativeCells())
			{
				BlockPos world = worldPosition.offset(MultiblockHelper.rotateCell(rel, dir));
				if (shouldLadder(world))
					boxes.add(AABBUtils.rotate(new AABB(0, 0, 1 - 0.1875F, 1, 1, 1).move(rel.getX(), rel.getY(), rel.getZ()), dir));
			}
		}
		if (!isMoving() && getMovement() != null)
		{
			AABB aabb = isOpened() ? getMovement().getOpenBoundingBox(this, isTop(), !collision)
					: getMovement().getClosedBoundingBox(this, isTop(), !collision);
			if (aabb != null)
				boxes.add(AABBUtils.rotate(aabb, dir));
		}
		return boxes;
	}

	@Override
	public InteractionResult useCell(BlockPos cell, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		openOrCloseDoor();
		return InteractionResult.CONSUME;
	}

	@Override
	public boolean isCellLadder(BlockPos cell)
	{
		return shouldLadder(cell);
	}

	@Override
	public ItemStack getCloneItem()
	{
		return new ItemStack(MDItems.RUSTY_HATCH.get());
	}
	//#end

	@Override
	public AABB getRenderBoundingBox()
	{
		return new AABB(worldPosition).inflate(4);
	}
}
