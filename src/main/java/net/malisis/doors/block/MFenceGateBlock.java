package net.malisis.doors.block;

import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.blockentity.FenceGateBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Animated fence gate (port of MalisisDoors FenceGate), also used for the camo fence gate. */
public class MFenceGateBlock extends FenceGateBlock implements EntityBlock, IDescriptorProvider
{
	protected final Supplier<? extends Item> dropItem;
	public final ResourceLocation texture;
	public final boolean camo;
	protected final DoorDescriptor descriptor;

	public MFenceGateBlock(BlockBehaviour.Properties props, WoodType type, ResourceLocation texture, boolean camo, String sound,
			@Nullable Supplier<? extends Item> drop)
	{
		super(props, type);
		this.dropItem = drop;
		this.texture = texture;
		this.camo = camo;
		this.descriptor = new DoorDescriptor().movement("fence_gate").sound(sound);
	}

	@Override
	public DoorDescriptor getDescriptor()
	{
		return descriptor;
	}

	@Override
	public Item asItem()
	{
		return dropItem != null ? dropItem.get() : super.asItem();
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new FenceGateBlockEntity(pos, state);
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
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (!(level.getBlockEntity(pos) instanceof FenceGateBlockEntity te))
			return InteractionResult.CONSUME;

		boolean opened = te.isOpened();
		te.openOrCloseDoor();
		if (opened)
			return InteractionResult.CONSUME;

		//open away from the player
		Direction facing = player.getDirection();
		if (state.getValue(FACING) != facing.getOpposite())
			return InteractionResult.CONSUME;
		level.setBlock(pos, state.setValue(FACING, facing), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
		FenceGateBlockEntity dd = te.getDoubleDoor();
		if (dd != null)
		{
			BlockState ds = level.getBlockState(dd.getBlockPos());
			level.setBlock(dd.getBlockPos(), ds.setValue(FACING, facing), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving)
	{
		if (level.isClientSide)
			return;
		boolean powered = level.hasNeighborSignal(pos);
		if ((powered || block.defaultBlockState().isSignalSource()) && level.getBlockEntity(pos) instanceof FenceGateBlockEntity te
				&& te.isPowered() != powered)
			te.setPowered(powered);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		if (level.getBlockEntity(pos) instanceof FenceGateBlockEntity te && (te.isMoving() || te.isOpened()))
			return Shapes.empty();
		return super.getCollisionShape(state, level, pos, context);
	}

	@Override
	public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos)
	{
		return Shapes.empty();
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder)
	{
		return List.of(new ItemStack(asItem()));
	}
}
