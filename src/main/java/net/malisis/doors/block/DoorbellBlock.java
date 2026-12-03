package net.malisis.doors.block;

import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Doorbell placed on a wall next to a door : rings a "ding dong" heard around the house.
 * FACING is the side the button faces (the wall is behind).
 */
public class DoorbellBlock extends HorizontalDirectionalBlock
{
	private static final Map<Direction, VoxelShape> SHAPES = Map.of(
			Direction.NORTH, Block.box(5.5, 4, 14, 10.5, 12, 16),
			Direction.SOUTH, Block.box(5.5, 4, 0, 10.5, 12, 2),
			Direction.WEST, Block.box(14, 4, 5.5, 16, 12, 10.5),
			Direction.EAST, Block.box(0, 4, 5.5, 2, 12, 10.5));
	private static final int DONG_DELAY = 8;

	public DoorbellBlock(Properties props)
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
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos)
	{
		Direction facing = state.getValue(FACING);
		BlockPos wall = pos.relative(facing.getOpposite());
		return level.getBlockState(wall).isFaceSturdy(level, wall, facing);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx)
	{
		BlockState state = defaultBlockState();
		for (Direction dir : ctx.getNearestLookingDirections())
		{
			if (!dir.getAxis().isHorizontal())
				continue;
			state = state.setValue(FACING, dir.getOpposite());
			if (state.canSurvive(ctx.getLevel(), ctx.getClickedPos()))
				return state;
		}
		return null;
	}

	@Override
	public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos)
	{
		if (dir.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos))
			return Blocks.AIR.defaultBlockState();
		return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (level.getBlockTicks().hasScheduledTick(pos, this))
			return InteractionResult.CONSUME;
		ring(level, pos, 1.5F);
		level.scheduleTick(pos, this, DONG_DELAY);
		level.gameEvent(player, GameEvent.BLOCK_ACTIVATE, pos);
		return InteractionResult.CONSUME;
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
	{
		ring(level, pos, 1.19F);
	}

	private static void ring(Level level, BlockPos pos, float pitch)
	{
		level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 2F, pitch);
		level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1F, pitch);
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder)
	{
		return List.of(new ItemStack(this));
	}
}
