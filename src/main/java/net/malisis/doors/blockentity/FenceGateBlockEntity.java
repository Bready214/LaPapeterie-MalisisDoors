package net.malisis.doors.blockentity;

import net.malisis.doors.block.MFenceGateBlock;
import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class FenceGateBlockEntity extends DoorBlockEntity
{
	public FenceGateBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.FENCE_GATE.get(), pos, state);
	}

	@Override
	public boolean isHingeLeft()
	{
		return false;
	}

	public boolean isWall()
	{
		return getBlockState().getValue(FenceGateBlock.IN_WALL);
	}

	@Override
	public FenceGateBlockEntity getDoubleDoor()
	{
		if (level == null || !(getBlockState().getBlock() instanceof MFenceGateBlock))
			return null;
		Direction dir = getDirection().getClockWise();
		if (level.getBlockEntity(worldPosition.relative(dir)) instanceof FenceGateBlockEntity te && isMatchingDoubleDoor(te))
			return te;
		if (level.getBlockEntity(worldPosition.relative(dir.getOpposite())) instanceof FenceGateBlockEntity te && isMatchingDoubleDoor(te))
			return te;
		return null;
	}

	@Override
	public boolean isMatchingDoubleDoor(DoorBlockEntity te)
	{
		if (te == null || te == this)
			return false;
		if (getBlockState().getBlock() != te.getBlockState().getBlock())
			return false;
		return getDirection().getAxis() == te.getDirection().getAxis();
	}

	@Override
	public AABB getRenderBoundingBox()
	{
		return new AABB(worldPosition).inflate(1);
	}
}
