package net.malisis.doors.block;

import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.blockentity.TrapDoorBlockEntity;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Animated trapdoor (port of MalisisDoors TrapDoor). */
public class MTrapDoorBlock extends TrapDoorBlock implements EntityBlock, IDescriptorProvider
{
	protected final DoorDescriptor descriptor;
	protected final Supplier<? extends Item> dropItem;

	public MTrapDoorBlock(BlockBehaviour.Properties props, BlockSetType type, DoorDescriptor desc, @Nullable Supplier<? extends Item> drop)
	{
		super(props, type);
		this.descriptor = desc;
		this.dropItem = drop;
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
		return new TrapDoorBlockEntity(pos, state);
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
		if (!(level.getBlockEntity(pos) instanceof DoorBlockEntity te))
			return InteractionResult.PASS;
		if (te.getDescriptor().getRedstoneBehavior() == RedstoneBehavior.REDSTONE_ONLY)
			return InteractionResult.PASS;
		if (!level.isClientSide)
			te.openOrCloseDoor();
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving)
	{
		if (level.isClientSide)
			return;
		boolean powered = level.hasNeighborSignal(pos);
		if (powered || block.defaultBlockState().isSignalSource())
		{
			if (level.getBlockEntity(pos) instanceof DoorBlockEntity te && te.isPowered() != powered)
				te.setPowered(powered);
		}
	}

	protected VoxelShape getTrapShape(BlockGetter level, BlockPos pos, boolean selection)
	{
		if (!(level.getBlockEntity(pos) instanceof DoorBlockEntity te) || te.getMovement() == null)
			return null;
		if (te.isMoving())
			return Shapes.empty();
		AABB aabb = te.getMovement().getOpenBoundingBox(te, false, selection);
		return AABBUtils.toShape(AABBUtils.rotate(aabb, te.getDirection()));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		VoxelShape s = getTrapShape(level, pos, true);
		return s != null ? s : super.getShape(state, level, pos, context);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		VoxelShape s = getTrapShape(level, pos, false);
		return s != null ? s : super.getShape(state, level, pos, context);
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
