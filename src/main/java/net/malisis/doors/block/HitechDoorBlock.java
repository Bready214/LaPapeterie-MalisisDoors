package net.malisis.doors.block;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.blockentity.HitechDoorBlockEntity;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Hi-tech door (port of ModelDoor). */
public class HitechDoorBlock extends MultiblockMasterBlock
{
	public HitechDoorBlock(Properties props)
	{
		super(props);
	}

	@Override
	public List<BlockPos> getCells(BlockPos pos, BlockState state)
	{
		return MultiblockHelper.cellsFromBox(pos, HitechDoorBlockEntity.BOX, state.getValue(FACING));
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new HitechDoorBlockEntity(pos, state);
	}
}
