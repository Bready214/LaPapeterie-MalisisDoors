package net.malisis.doors.block;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.DoorState;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.blockentity.GarageDoorBlockEntity;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Garage door, opened with redstone only. */
public class GarageDoorBlock extends HorizontalDirectionalBlock implements EntityBlock
{
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public GarageDoorBlock(Properties props)
	{
		super(props);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING, POWERED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx)
	{
		BlockState neighbor = ctx.getLevel().getBlockState(ctx.getClickedPos().above());
		if (neighbor.is(this))
			return neighbor;
		neighbor = ctx.getLevel().getBlockState(ctx.getClickedPos().below());
		if (neighbor.is(this))
			return neighbor;
		Direction dir = ctx.getHorizontalDirection();
		return defaultBlockState().setValue(FACING, ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown() ? dir : dir.getOpposite());
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving)
	{
		if (level.isClientSide || !(level.getBlockEntity(pos) instanceof GarageDoorBlockEntity te) || te.isMoving())
			return;
		boolean powered = level.hasNeighborSignal(pos);
		if ((powered || block.defaultBlockState().isSignalSource()) && block != this)
			te.getTopDoor().setPowered(powered);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		if (level.getBlockEntity(pos) instanceof GarageDoorBlockEntity te && (te.isMoving() || te.getState() != DoorState.CLOSED))
			return Shapes.empty();
		float w = IDoorMovement.DOOR_WIDTH / 2;
		return AABBUtils.toShape(AABBUtils.rotate(new AABB(0, 0, 0.5F - w, 1, 1, 0.5F + w), state.getValue(FACING)));
	}

	@Override
	public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos)
	{
		return Shapes.empty();
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new GarageDoorBlockEntity(pos, state);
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
	public java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,
			net.minecraft.world.level.storage.loot.LootParams.Builder builder)
	{
		return java.util.List.of(new net.minecraft.world.item.ItemStack(this));
	}

	@Override
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}
}
