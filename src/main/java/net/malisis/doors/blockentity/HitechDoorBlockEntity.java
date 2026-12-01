package net.malisis.doors.blockentity;

import java.util.ArrayList;
import java.util.List;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorState;
import net.malisis.doors.multiblock.IMultiblock;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDItems;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Hi-tech door (3x2, animated OBJ model, opens by hand or redstone).
 */
public class HitechDoorBlockEntity extends DoorBlockEntity implements IMultiblock
{
	public static final AABB BOX = new AABB(-1, 0, 0.375F, 2, 2, 0.625F);
	/** Length of the "open" animation of hitechdoor.obj.anim (6 ticks delay + 15 ticks). */
	public static final int OPEN_TIME = 21;
	private static final DoorDescriptor DESCRIPTOR = new DoorDescriptor().sound("pneumatic_door").doubleDoor(false).openingTime(OPEN_TIME);

	public HitechDoorBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.HITECH_DOOR.get(), pos, state);
	}

	@Override
	public DoorDescriptor getDescriptor()
	{
		return DESCRIPTOR;
	}

	@Override
	public DoorBlockEntity getDoubleDoor()
	{
		return null;
	}

	@Override
	public BlockPos getMasterPos()
	{
		return worldPosition;
	}

	@Override
	public List<BlockPos> getCells()
	{
		return MultiblockHelper.cellsFromBox(worldPosition, BOX, getDirection());
	}

	@Override
	public List<AABB> getBoxes(boolean collision)
	{
		List<AABB> list = new ArrayList<>();
		if (collision && state != DoorState.CLOSED)
			return list;
		list.add(AABBUtils.rotate(BOX, getDirection()));
		return list;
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
	public void cellNeighborChanged(BlockPos cell)
	{
		if (level.isClientSide)
			return;
		boolean p = false;
		for (BlockPos c : getCells())
			p |= level.hasNeighborSignal(c);
		if (p != powered)
			setPowered(p);
	}

	@Override
	public ItemStack getCloneItem()
	{
		return new ItemStack(MDItems.HITECH_DOOR.get());
	}

	@Override
	public AABB getRenderBoundingBox()
	{
		return new AABB(worldPosition).inflate(3);
	}
}
