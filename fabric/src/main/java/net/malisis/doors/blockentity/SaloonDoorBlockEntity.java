package net.malisis.doors.blockentity;

import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

public class SaloonDoorBlockEntity extends DoorBlockEntity
{
	private boolean openBackward = false;

	public SaloonDoorBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.SALOON_DOOR.get(), pos, state);
	}

	public boolean isBackward()
	{
		return openBackward;
	}

	public void setBackward(boolean backward)
	{
		this.openBackward = backward;
	}

	public void setOpenDirection(Entity entity)
	{
		double entityPos = 0;
		double tePos = 0;
		switch (getDirection())
		{
			case NORTH:
				entityPos = entity.getZ();
				tePos = worldPosition.getZ() + 0.5F;
				break;
			case SOUTH:
				entityPos = -entity.getZ();
				tePos = -worldPosition.getZ() - 0.5F;
				break;
			case EAST:
				entityPos = -entity.getX();
				tePos = -worldPosition.getX() - 0.5F;
				break;
			case WEST:
				entityPos = entity.getX();
				tePos = worldPosition.getX() + 0.5F;
				break;
			default:
				break;
		}
		openBackward = entityPos < tePos;
	}

	@Override
	public DoorBlockEntity getDoubleDoor()
	{
		DoorBlockEntity te = super.getDoubleDoor();
		if (te instanceof SaloonDoorBlockEntity s)
			s.setBackward(openBackward);
		return te;
	}

	@Override
	public void load(CompoundTag tag)
	{
		openBackward = tag.getBoolean("backward");
		super.load(tag);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putBoolean("backward", openBackward);
	}
}
