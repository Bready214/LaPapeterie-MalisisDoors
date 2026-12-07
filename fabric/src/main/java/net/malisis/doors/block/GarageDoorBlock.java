package net.malisis.doors.block;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.DoorState;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.blockentity.GarageDoorBlockEntity;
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

/**
 * Garage door, opened with redstone only. Every style shares the same block entity and renderer ; a door is a column of blocks (the
 * top one draws the whole column) and side by side columns move together.
 */
public class GarageDoorBlock extends HorizontalDirectionalBlock implements EntityBlock
{
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	/** How the door moves. */
	public enum Kind
	{
		/** Hinged panels running in a vertical track, a curve, then a horizontal track under the ceiling. */
		SECTIONAL,
		/** One rigid leaf : the top slides inside along a rail while the bottom swings out and up (canopy door). */
		TILT,
		/** Steel slats rolling up into a box above the opening. */
		ROLLER
	}

	/** Door styles : id, movement, glazed (translucent render) and special texture for the top block. */
	public enum Style
	{
		SECTIONAL("garage_door", Kind.SECTIONAL, false, false),
		WINDOWS("garage_door_windows", Kind.SECTIONAL, true, true),
		GLASS("garage_door_glass", Kind.SECTIONAL, true, false),
		WOOD("garage_door_wood", Kind.SECTIONAL, true, true),
		TILT("garage_door_tilt", Kind.TILT, false, false),
		ROLLER("garage_door_roller", Kind.ROLLER, false, false);

		public final String id;
		public final Kind kind;
		public final boolean glazed, topVariant;

		Style(String id, Kind kind, boolean glazed, boolean topVariant)
		{
			this.id = id;
			this.kind = kind;
			this.glazed = glazed;
			this.topVariant = topVariant;
		}
	}

	/** Thickness of the leaf and gap left on the inner side of the block (the door is fixed behind the opening like a real one). */
	public static final float THICKNESS = 0.11F, INSET = 0.03F;

	public final Style style;

	public GarageDoorBlock(Properties props, Style style)
	{
		super(props);
		this.style = style;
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
		if (level.isClientSide || !(level.getBlockEntity(pos) instanceof GarageDoorBlockEntity te))
			return;
		boolean powered = level.hasNeighborSignal(pos);
		if ((powered || block.defaultBlockState().isSignalSource()) && !(block instanceof GarageDoorBlock))
			te.getTopDoor().setPowered(powered);
	}

	/** The door goes inside, away from the side it faces (the side the player stood on when placing it). */
	public static Direction inside(Direction facing)
	{
		return facing.getOpposite();
	}

	/** Closed leaf, against the inner side of the block. */
	public static AABB closedBox(Direction facing)
	{
		float a = 1 - INSET - THICKNESS, b = 1 - INSET;
		return switch (inside(facing))
		{
			case SOUTH -> new AABB(0, 0, a, 1, 1, b);
			case NORTH -> new AABB(0, 0, 1 - b, 1, 1, 1 - a);
			case EAST -> new AABB(a, 0, 0, b, 1, 1);
			default -> new AABB(1 - b, 0, 0, 1 - a, 1, 1);
		};
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		if (level.getBlockEntity(pos) instanceof GarageDoorBlockEntity te && (te.isMoving() || te.getState() != DoorState.CLOSED))
			return Shapes.empty();
		return AABBUtils.toShape(closedBox(state.getValue(FACING)));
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
