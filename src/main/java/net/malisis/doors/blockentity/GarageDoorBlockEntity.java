package net.malisis.doors.blockentity;

import java.util.LinkedHashSet;
import java.util.Set;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorState;
import net.malisis.doors.block.GarageDoorBlock;
import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * Garage door : a column of blocks that roll up into the ceiling. The top block renders the whole column.
 */
public class GarageDoorBlockEntity extends DoorBlockEntity
{
	/** Ticks per block of height, plus a fixed start / stop time. */
	public static final int MAX_OPEN_TIME = 14, EXTRA_TIME = 10;
	private static final DoorDescriptor DESCRIPTOR = new DoorDescriptor().sound("silent_door").doubleDoor(false);

	public GarageDoorBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.GARAGE_DOOR.get(), pos, state);
	}

	@Override
	public DoorDescriptor getDescriptor()
	{
		return DESCRIPTOR;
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

	public boolean isTop()
	{
		return getTopDoor() == this;
	}

	@Override
	public int getOpeningTime()
	{
		return getTopDoor().getDoors().size() * MAX_OPEN_TIME + EXTRA_TIME;
	}

	public GarageDoorBlock.Style style()
	{
		return getBlockState().getBlock() instanceof GarageDoorBlock b ? b.style : GarageDoorBlock.Style.SECTIONAL;
	}

	/** Opening progress, 0 closed to 1 opened. */
	public float progress(float partialTick)
	{
		if (!isMoving())
			return state == DoorState.OPENED || state == DoorState.OPENING ? 1 : 0;
		float t = Math.min(1, Math.max(0, getElapsed(partialTick) / getOpeningTime()));
		return state == DoorState.CLOSING ? 1 - t : t;
	}

	public GarageDoorBlockEntity getTopDoor()
	{
		GarageDoorBlockEntity te = this;
		GarageDoorBlockEntity up;
		int guard = 0;
		while ((up = te.getDoor(Direction.UP)) != null && guard++ < 256)
			te = up;
		return te;
	}

	public boolean isBlockPowered()
	{
		return getBlockState().getValue(BlockStateProperties.POWERED);
	}

	public GarageDoorBlockEntity getDoor(Direction dir)
	{
		if (level == null)
			return null;
		if (!(level.getBlockEntity(worldPosition.relative(dir)) instanceof GarageDoorBlockEntity te) || te.getDirection() != getDirection()
				|| te.getBlockState().getBlock() != getBlockState().getBlock())
			return null;
		if (dir.getAxis() != Direction.Axis.Y)
			return te;
		return te.getState() == getState() ? te : null;
	}

	public Set<GarageDoorBlockEntity> getDoors()
	{
		Set<GarageDoorBlockEntity> doors = new LinkedHashSet<>();
		GarageDoorBlockEntity te = this;
		while (te != null && doors.add(te))
			te = te.getDoor(Direction.DOWN);
		return doors;
	}

	@Override
	public void setPowered(boolean powered)
	{
		if (!isTop())
		{
			getTopDoor().setPowered(powered);
			return;
		}

		if (isBlockPowered() == powered && !isMoving())
			return;
		if ((state == DoorState.OPENING && powered) || (state == DoorState.CLOSING && !powered))
			return;

		DoorState newState = powered ? DoorState.OPENING : DoorState.CLOSING;
		for (GarageDoorBlockEntity te : getDoors())
		{
			te.setDoorState(newState);
			BlockState s = level.getBlockState(te.getBlockPos());
			if (s.hasProperty(BlockStateProperties.POWERED))
				level.setBlock(te.getBlockPos(), s.setValue(BlockStateProperties.POWERED, powered), Block.UPDATE_CLIENTS);
		}

		Direction dir = getDirection().getClockWise();
		GarageDoorBlockEntity te = getDoor(dir);
		if (te != null)
			te.setPowered(powered);
		te = getDoor(dir.getOpposite());
		if (te != null)
			te.setPowered(powered);
	}

	@Override
	protected void applyOpenState(boolean opened)
	{}

	@Override
	public void tick()
	{
		if (state == DoorState.CLOSED || state == DoorState.OPENED)
			return;
		if (getElapsed(0) > getOpeningTime())
			setDoorState(state == DoorState.CLOSING ? DoorState.CLOSED : DoorState.OPENED);
	}

	@Override
	public AABB getRenderBoundingBox()
	{
		int n = level != null ? getDoors().size() : 1;
		return new AABB(worldPosition).inflate(n + 2);
	}
}
