package net.malisis.doors.block;

import java.util.function.Supplier;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.blockentity.SaloonDoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;

/** Saloon door : swings when a player walks through it. */
public class SaloonDoorBlock extends MDoorBlock
{
	public SaloonDoorBlock(BlockBehaviour.Properties props, DoorDescriptor desc, Supplier<? extends Item> drop)
	{
		super(props, BlockSetType.OAK, desc, drop);
	}

	@Override
	protected DoorBlockEntity createBlockEntity(BlockPos pos, BlockState state)
	{
		return new SaloonDoorBlockEntity(pos, state);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		return InteractionResult.PASS;
	}

	@Override
	public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity)
	{
		if (!(entity instanceof Player))
			return;
		if (!(getDoor(level, pos) instanceof SaloonDoorBlockEntity te) || te.isMoving())
			return;
		te.setOpenDirection(entity);
		if (level.isClientSide)
			return;
		te.openOrCloseDoor();
	}

	@Override
	public void setOpen(Entity entity, Level level, BlockState state, BlockPos pos, boolean open)
	{}
}
