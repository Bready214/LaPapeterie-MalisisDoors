package net.malisis.doors.block;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.blockentity.PartBlockEntity;
import net.malisis.doors.multiblock.IMultiblock;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible cell of a multiblock structure : delegates shapes, interactions, hardness and sounds to its master.
 */
public class PartBlock extends Block implements EntityBlock
{
	public PartBlock(Properties props)
	{
		super(props);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new PartBlockEntity(pos, state);
	}

	private static BlockPos masterPos(BlockGetter level, BlockPos pos)
	{
		return level.getBlockEntity(pos) instanceof PartBlockEntity p ? p.getMaster() : null;
	}

	private static BlockState masterState(BlockGetter level, BlockPos pos)
	{
		BlockPos m = masterPos(level, pos);
		return m != null ? level.getBlockState(m) : null;
	}

	@Override
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.INVISIBLE;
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
		return mb != null ? mb.getCellShape(pos, true) : Shapes.empty();
	}

	@Override
	public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos)
	{
		return Shapes.empty();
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
	public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity)
	{
		IMultiblock mb = MultiblockHelper.getMaster(level, pos);
		return mb != null && mb.isCellLadder(pos);
	}

	@Override
	public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos)
	{
		BlockPos m = masterPos(level, pos);
		BlockState ms = m != null ? level.getBlockState(m) : null;
		return ms != null && !(ms.getBlock() instanceof PartBlock) ? ms.getDestroyProgress(player, level, m) : 1;
	}

	@Override
	public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion)
	{
		BlockState ms = masterState(level, pos);
		return ms != null && !(ms.getBlock() instanceof PartBlock) ? ms.getExplosionResistance(level, masterPos(level, pos), explosion)
				: super.getExplosionResistance(state, level, pos, explosion);
	}

	@Override
	public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity)
	{
		BlockState ms = masterState(level, pos);
		return ms != null && !(ms.getBlock() instanceof PartBlock) ? ms.getSoundType(level, masterPos(level, pos), entity)
				: super.getSoundType(state, level, pos, entity);
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player)
	{
		IMultiblock mb = MultiblockHelper.getMaster(level, pos);
		return mb != null ? mb.getCloneItem() : ItemStack.EMPTY;
	}

	@Override
	public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player)
	{
		BlockPos m = masterPos(level, pos);
		if (!level.isClientSide && m != null && player.isCreative() && !(level.getBlockState(m).getBlock() instanceof PartBlock))
			level.removeBlock(m, false);
		super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving)
	{
		if (!state.is(newState.getBlock()) && !level.isClientSide)
		{
			BlockPos m = masterPos(level, pos);
			if (m != null)
			{
				BlockState ms = level.getBlockState(m);
				if (!ms.isAir() && !(ms.getBlock() instanceof PartBlock) && MultiblockHelper.getMaster(level, m) != null)
					level.destroyBlock(m, true);
			}
		}
		super.onRemove(state, level, pos, newState, isMoving);
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder)
	{
		return List.of();
	}
}
