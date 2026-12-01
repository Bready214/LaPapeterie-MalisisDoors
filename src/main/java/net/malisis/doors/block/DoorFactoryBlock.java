package net.malisis.doors.block;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.blockentity.DoorFactoryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

public class DoorFactoryBlock extends HorizontalDirectionalBlock implements EntityBlock
{
	public DoorFactoryBlock(Properties props)
	{
		super(props);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx)
	{
		return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new DoorFactoryBlockEntity(pos, state);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (player.isShiftKeyDown())
			return InteractionResult.PASS;
		if (!level.isClientSide && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof DoorFactoryBlockEntity te)
			NetworkHooks.openScreen(sp, te, buf -> buf.writeBlockPos(pos));
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,
			net.minecraft.world.level.storage.loot.LootParams.Builder builder)
	{
		return java.util.List.of(new net.minecraft.world.item.ItemStack(this));
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DoorFactoryBlockEntity te)
			te.dropContents();
		super.onRemove(state, level, pos, newState, isMoving);
	}
}
