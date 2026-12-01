package net.malisis.doors.block;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.blockentity.RustyHatchBlockEntity;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Rusty hatch : a 2x2 hatch over (or under) a 2 blocks deep shaft, with ladders on the wall.
 */
public class RustyHatchBlock extends MultiblockMasterBlock
{
	public static final BooleanProperty TOP = BooleanProperty.create("top");

	public RustyHatchBlock(Properties props)
	{
		super(props);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TOP, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING, TOP);
	}

	@Override
	public List<BlockPos> getCells(BlockPos pos, BlockState state)
	{
		return MultiblockHelper.cellsFromBox(pos, state.getValue(TOP) ? RustyHatchBlockEntity.TOP_REGION : RustyHatchBlockEntity.BOTTOM_REGION,
				state.getValue(FACING));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx)
	{
		Direction side = ctx.getClickedFace();
		if (side.getAxis() == Direction.Axis.Y)
			return null;
		BlockPos wall = ctx.getClickedPos().relative(side.getOpposite());
		if (!ctx.getLevel().getBlockState(wall).isFaceSturdy(ctx.getLevel(), wall, side))
			return null;
		double hitY = ctx.getClickLocation().y - ctx.getClickedPos().getY();
		BlockState state = defaultBlockState().setValue(FACING, getPlacingDirection(ctx)).setValue(TOP, hitY > 0.5);
		return checkPlacement(ctx, state);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new RustyHatchBlockEntity(pos, state);
	}
}
