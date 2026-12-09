package net.malisis.doors.block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Rideau d'un seul bloc. Les panneaux posés côte à côte ou les uns sous les autres (même orientation, toutes couleurs)
 * forment un seul rideau :
 * <ul>
 * <li>clic droit : ouvre ou ferme tout le rideau, chaque panneau se replie vers le bord le plus proche (rideau à deux pans) ;</li>
 * <li>accroupi + clic droit : ouvre ou ferme seulement ce panneau.</li>
 * </ul>
 * Le tissu se replie en 3 étapes (STAGE 0 fermé -> 3 replié), comme l'animation des rideaux de MalisisDoors.
 * FACING : côté vers lequel le tissu est tourné (le bloc auquel il est accroché est derrière).
 */
public class CurtainPanelBlock extends HorizontalDirectionalBlock
{
	public enum Side implements StringRepresentable
	{
		LEFT, RIGHT;

		@Override
		public String getSerializedName()
		{
			return this == LEFT ? "left" : "right";
		}
	}

	public static final BooleanProperty OPEN = BooleanProperty.create("open");
	public static final EnumProperty<Side> SIDE = EnumProperty.create("side", Side.class);
	public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
	private static final int MAX_GROUP = 256;
	private static final int STEP_TICKS = 2;
	/** Largeur du tissu (en pixels) pour chaque étape. */
	private static final int[] WIDTH = { 16, 11, 7, 4 };

	public CurtainPanelBlock(Properties props)
	{
		super(props);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false).setValue(SIDE, Side.LEFT)
				.setValue(STAGE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING, OPEN, SIDE, STAGE);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		//le tissu est contre le bloc d'accroche (derrière, à l'opposé de FACING), sur 2 pixels d'épaisseur
		int w = WIDTH[state.getValue(STAGE)];
		boolean left = state.getValue(SIDE) == Side.LEFT;
		double a = left ? 0 : 16 - w, b = left ? w : 16;
		return switch (state.getValue(FACING))
		{
			//vu de face, la gauche du joueur qui regarde le tissu
			case NORTH -> Block.box(16 - b, 0, 13, 16 - a, 16, 16);
			case SOUTH -> Block.box(a, 0, 0, b, 16, 3);
			case WEST -> Block.box(13, 0, a, 16, 16, b);
			case EAST -> Block.box(0, 0, 16 - b, 3, 16, 16 - a);
			default -> Shapes.block();
		};
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return Shapes.empty();
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx)
	{
		Direction facing = ctx.getClickedFace().getAxis().isHorizontal() ? ctx.getClickedFace() : ctx.getHorizontalDirection().getOpposite();
		//même orientation que le panneau voisin, pour prolonger un rideau existant
		for (Direction d : new Direction[] { Direction.UP, Direction.DOWN, facing.getClockWise(), facing.getCounterClockWise() })
		{
			BlockState n = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d));
			if (n.getBlock() instanceof CurtainPanelBlock)
			{
				facing = n.getValue(FACING);
				break;
			}
		}
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		boolean open = !state.getValue(OPEN);
		if (player.isShiftKeyDown())
			setTarget(level, pos, state, open, state.getValue(SIDE));
		else
		{
			List<BlockPos> group = group(level, pos, state.getValue(FACING));
			Direction right = rightOf(state.getValue(FACING));
			//bords gauche et droit de chaque rangée -> le panneau se replie vers le bord le plus proche
			for (BlockPos p : group)
			{
				int l = 0, r = 0;
				while (l < 64 && group.contains(p.relative(right.getOpposite(), l + 1)))
					l++;
				while (r < 64 && group.contains(p.relative(right, r + 1)))
					r++;
				Side side = l == 0 && r == 0 ? level.getBlockState(p).getValue(SIDE) : l <= r ? Side.LEFT : Side.RIGHT;
				setTarget(level, p, level.getBlockState(p), open, side);
			}
		}
		level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, open ? 1.1F : 0.9F);
		level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		return InteractionResult.CONSUME;
	}

	private void setTarget(Level level, BlockPos pos, BlockState state, boolean open, Side side)
	{
		if (!(state.getBlock() instanceof CurtainPanelBlock))
			return;
		BlockState s = state.setValue(OPEN, open);
		//le côté ne change que rideau fermé (sinon le tissu sauterait d'un bord à l'autre)
		if (state.getValue(STAGE) == 0)
			s = s.setValue(SIDE, side);
		level.setBlock(pos, s, Block.UPDATE_ALL);
		level.scheduleTick(pos, this, STEP_TICKS);
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
	{
		int stage = state.getValue(STAGE), target = state.getValue(OPEN) ? 3 : 0;
		if (stage == target)
			return;
		level.setBlock(pos, state.setValue(STAGE, stage + (target > stage ? 1 : -1)), Block.UPDATE_ALL);
		if (stage + (target > stage ? 1 : -1) != target)
			level.scheduleTick(pos, this, STEP_TICKS);
	}

	/** Droite vue par le joueur qui regarde le tissu (tissu tourné vers FACING). */
	private static Direction rightOf(Direction facing)
	{
		return facing.getCounterClockWise();
	}

	/** Panneaux reliés (même orientation, dans le même plan : à côté, au-dessus, au-dessous). */
	public static List<BlockPos> group(Level level, BlockPos start, Direction facing)
	{
		Set<BlockPos> seen = new HashSet<>();
		List<BlockPos> out = new ArrayList<>();
		ArrayDeque<BlockPos> todo = new ArrayDeque<>();
		todo.add(start);
		seen.add(start);
		Direction[] dirs = { Direction.UP, Direction.DOWN, facing.getClockWise(), facing.getCounterClockWise() };
		while (!todo.isEmpty() && out.size() < MAX_GROUP)
		{
			BlockPos p = todo.poll();
			out.add(p);
			for (Direction d : dirs)
			{
				BlockPos n = p.relative(d);
				if (seen.add(n))
				{
					BlockState s = level.getBlockState(n);
					if (s.getBlock() instanceof CurtainPanelBlock && s.getValue(FACING) == facing)
						todo.add(n);
				}
			}
		}
		return out;
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder)
	{
		return List.of(new ItemStack(this));
	}
}
