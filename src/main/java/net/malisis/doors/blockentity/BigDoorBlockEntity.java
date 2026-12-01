package net.malisis.doors.blockentity;

import java.util.ArrayList;
import java.util.List;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorState;
import net.malisis.doors.block.BigDoorBlock;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.multiblock.IMultiblock;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Carriage door, medieval door (4x5 with a frame) and 3x3 big doors.
 */
public class BigDoorBlockEntity extends DoorBlockEntity implements IMultiblock
{
	private static final float DW = IDoorMovement.DOOR_WIDTH;
	private BlockState frameState = Blocks.QUARTZ_BLOCK.defaultBlockState();
	private DoorDescriptor desc;

	public BigDoorBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.BIG_DOOR.get(), pos, state);
	}

	public BigDoorBlock.Type getDoorType()
	{
		return getBlockState().getBlock() instanceof BigDoorBlock b ? b.getDoorType() : BigDoorBlock.Type.CARRIAGE;
	}

	@Override
	public DoorDescriptor getDescriptor()
	{
		if (desc == null)
		{
			BigDoorBlock.Type type = getDoorType();
			desc = new DoorDescriptor().doubleDoor(false);
			if (type.is3x3())
				desc.movement("door3x3").sound(type.metal ? "rustyDoor" : "vanilla_door").openingTime(15);
			else
				desc.movement("carriageDoor").sound("carriage_door").openingTime(20);
		}
		return desc;
	}

	public BlockState getFrameState()
	{
		return frameState;
	}

	public void setFrameState(BlockState state)
	{
		if (state != null && !state.isAir())
			frameState = state;
		sync();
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
	public boolean isHingeLeft()
	{
		return true;
	}

	@Override
	public boolean isTopBlock(BlockPos pos)
	{
		return false;
	}

	@Override
	public DoorBlockEntity getDoubleDoor()
	{
		return null;
	}

	@Override
	protected void applyOpenState(boolean opened)
	{}

	public ItemStack getDroppedItemStack()
	{
		ItemStack stack = new ItemStack(getBlockState().getBlock().asItem());
		stack.getOrCreateTag().put(BigDoorBlock.FRAME_TAG, NbtUtils.writeBlockState(frameState));
		return stack;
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
		return MultiblockHelper.cellsFromBox(worldPosition, getDoorType().placedBox(), getDirection());
	}

	@Override
	public List<AABB> getBoxes(boolean collision)
	{
		List<AABB> list = new ArrayList<>();
		BigDoorBlock.Type type = getDoorType();
		if (collision && (isOpened() || isMoving()))
		{
			if (type.is3x3())
			{
				list.add(new AABB(-1, 0, -.5F, DW - 1, 3, 1));
				list.add(new AABB(2 - DW, 0, -.5F, 2, 3, 1));
			}
			else
			{
				list.add(new AABB(0, 0, -0.5F, 0.5F, 4, 1));
				list.add(new AABB(3.5F, 0, -0.5F, 4, 4, 1));
				list.add(new AABB(0, 4, 1 - DW, 4, 5, 1));
			}
		}
		else
			list.add(type.placedBox());
		list.replaceAll(b -> AABBUtils.rotate(b, getDirection()));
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
		if (!getDoorType().is3x3() || level.isClientSide)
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
		return getDroppedItemStack();
	}
	//#end

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		if (tag.contains(BigDoorBlock.FRAME_TAG))
		{
			BlockState s = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound(BigDoorBlock.FRAME_TAG));
			frameState = s.isAir() ? Blocks.QUARTZ_BLOCK.defaultBlockState() : s;
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put(BigDoorBlock.FRAME_TAG, NbtUtils.writeBlockState(frameState));
	}

	@Override
	public AABB getRenderBoundingBox()
	{
		return new AABB(worldPosition).inflate(6);
	}
}
