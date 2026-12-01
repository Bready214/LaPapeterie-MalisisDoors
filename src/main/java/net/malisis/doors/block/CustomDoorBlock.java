package net.malisis.doors.block;

import java.util.function.Supplier;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.CustomDoorBlockEntity;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/** Door created in the Door Factory. */
public class CustomDoorBlock extends MDoorBlock
{
	public CustomDoorBlock(BlockBehaviour.Properties props, DoorDescriptor desc, Supplier<? extends Item> drop)
	{
		super(props, BlockSetType.OAK, desc, drop);
	}

	@Override
	protected DoorBlockEntity createBlockEntity(BlockPos pos, BlockState state)
	{
		return new CustomDoorBlockEntity(pos, state);
	}

	@Override
	public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos)
	{
		if (isTop(state))
			return 0;
		return level.getExistingBlockEntity(pos) instanceof CustomDoorBlockEntity te ? te.getLightValue() : 0;
	}
}
