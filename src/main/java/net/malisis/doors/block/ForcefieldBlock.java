package net.malisis.doors.block;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.blockentity.ForcefieldBlockEntity;
import net.malisis.doors.multiblock.IMultiblock;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.malisis.doors.registry.MDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Origin of a forcefield, the other cells are {@link PartBlock}s. */
public class ForcefieldBlock extends Block implements EntityBlock
{
	public ForcefieldBlock(Properties props)
	{
		super(props);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new ForcefieldBlockEntity(pos, state);
	}

	@Override
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		IMultiblock mb = MultiblockHelper.getMaster(level, pos);
		return mb != null ? mb.useCell(pos, player, hand, hit) : InteractionResult.PASS;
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
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving)
	{
		if (!state.is(newState.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof ForcefieldBlockEntity te)
			MultiblockHelper.removeParts(level, pos, te.getCells());
		super.onRemove(state, level, pos, newState, isMoving);
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player)
	{
		return new ItemStack(MDItems.FORCEFIELD_CONTROLLER.get());
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder)
	{
		return List.of();
	}
}
