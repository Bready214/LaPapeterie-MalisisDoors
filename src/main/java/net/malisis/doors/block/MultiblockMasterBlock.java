package net.malisis.doors.block;

import java.util.List;

import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.multiblock.IMultiblock;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.entity.Entity;

/**
 * Base block for the origin of a multiblock structure (big doors, rusty hatch, hi-tech door).
 */
public abstract class MultiblockMasterBlock extends HorizontalDirectionalBlock implements EntityBlock
{
	protected MultiblockMasterBlock(Properties props)
	{
		super(props);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING);
	}

	/** Cells (world positions, master included) the structure would occupy with this state at this position. */
	public abstract List<BlockPos> getCells(BlockPos pos, BlockState state);

	/** Facing like MalisisCore's DirectionalComponent : towards the player, unless sneaking. */
	protected Direction getPlacingDirection(BlockPlaceContext ctx)
	{
		Direction dir = ctx.getHorizontalDirection();
		return ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown() ? dir : dir.getOpposite();
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx)
	{
		BlockState state = defaultBlockState().setValue(FACING, getPlacingDirection(ctx));
		return checkPlacement(ctx, state);
	}

	protected BlockState checkPlacement(BlockPlaceContext ctx, BlockState state)
	{
		if (state == null)
			return null;
		return MultiblockHelper.canPlace(ctx.getLevel(), getCells(ctx.getClickedPos(), state), ctx.getClickedPos()) ? state : null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack)
	{
		if (!level.isClientSide)
			MultiblockHelper.placeParts(level, pos, getCells(pos, state));
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving)
	{
		if (!state.is(newState.getBlock()))
		{
			if (!level.isClientSide)
				MultiblockHelper.removeParts(level, pos, getCells(pos, state));
		}
		super.onRemove(state, level, pos, newState, isMoving);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		IMultiblock mb = MultiblockHelper.getMaster(level, pos);
		return mb != null ? mb.useCell(pos, player, hand, hit) : InteractionResult.PASS;
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving)
	{
		IMultiblock mb = MultiblockHelper.getMaster(level, pos);
		if (mb != null && !level.isClientSide)
			mb.cellNeighborChanged(pos);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		IMultiblock mb = MultiblockHelper.getMaster(level, pos);
		return mb != null ? mb.getCellShape(pos, false) : Shapes.block();
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		IMultiblock mb = MultiblockHelper.getMaster(level, pos);
		return mb != null ? mb.getCellShape(pos, true) : Shapes.block();
	}

	@Override
	public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos)
	{
		return Shapes.empty();
	}

	@Override
	public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity)
	{
		IMultiblock mb = MultiblockHelper.getMaster(level, pos);
		return mb != null && mb.isCellLadder(pos);
	}

	@Override
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return (l, p, s, te) -> {
			if (te instanceof DoorBlockEntity door)
				door.tick();
		};
	}

	@Override
	public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state)
	{
		IMultiblock mb = MultiblockHelper.getMaster(level, pos);
		return mb != null ? mb.getCloneItem() : new ItemStack(this);
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder)
	{
		return List.of(new ItemStack(this));
	}

	@Override
	public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity)
	{
		return super.canEntityDestroy(state, level, pos, entity);
	}
}
