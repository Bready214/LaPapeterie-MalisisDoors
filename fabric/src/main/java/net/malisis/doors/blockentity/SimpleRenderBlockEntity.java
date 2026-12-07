package net.malisis.doors.blockentity;

import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Block entity without data, only used to draw OBJ models (rusty ladder). */
public class SimpleRenderBlockEntity extends BlockEntity
{
	public SimpleRenderBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.RUSTY_LADDER.get(), pos, state);
	}
}
