package net.malisis.doors.blockentity;

import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;

public class TrapDoorBlockEntity extends DoorBlockEntity
{
	public TrapDoorBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.TRAPDOOR.get(), pos, state);
	}

	@Override
	public DoorBlockEntity getDoubleDoor()
	{
		return null;
	}

	@Override
	public boolean isHingeLeft()
	{
		return false;
	}

	public boolean isTop()
	{
		return getBlockState().getValue(TrapDoorBlock.HALF) == Half.TOP;
	}

	@Override
	public AABB getRenderBoundingBox()
	{
		return new AABB(worldPosition).inflate(1);
	}
}
