package net.malisis.doors.block;

import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.client.ClientHooks;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Animated door (port of MalisisDoors Door). The block is invisible to the chunk renderer, the door is drawn by
 * {@link net.malisis.doors.client.render.DoorRenderer}.
 */
public class MDoorBlock extends DoorBlock implements EntityBlock, IDescriptorProvider
{
	public static final String DOOR_TAG = "Door";

	protected final DoorDescriptor descriptor;
	protected final Supplier<? extends Item> dropItem;

	public MDoorBlock(BlockBehaviour.Properties props, BlockSetType type, DoorDescriptor descriptor, @Nullable Supplier<? extends Item> dropItem)
	{
		super(props, type);
		this.descriptor = descriptor;
		this.dropItem = dropItem;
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

	public static boolean isTop(BlockState state)
	{
		return state.getBlock() instanceof DoorBlock && state.getValue(HALF) == DoubleBlockHalf.UPPER;
	}

	/** Doors opened by hand (not redstone only, not curtains or special doors) : they can be knocked on and locked with a key. */
	public static boolean isHandDoor(DoorBlockEntity te)
	{
		if (te == null || !(te.getBlockState().getBlock() instanceof MDoorBlock))
			return false;
		DoorDescriptor desc = te.getDescriptor();
		return desc.getRedstoneBehavior() != RedstoneBehavior.REDSTONE_ONLY && desc.getMovement() != null && !desc.getMovement().isSpecial();
	}

	/** Doors that can be knocked on : every door except curtains and special doors (iron doors included). */
	public static boolean isKnockable(DoorBlockEntity te)
	{
		if (te == null || !(te.getBlockState().getBlock() instanceof MDoorBlock))
			return false;
		DoorDescriptor desc = te.getDescriptor();
		return desc.getMovement() != null && !desc.getMovement().isSpecial();
	}

	public static DoorBlockEntity getDoor(BlockGetter level, BlockPos pos)
	{
		BlockState state = level.getBlockState(pos);
		if (isTop(state))
			pos = pos.below();
		return level.getBlockEntity(pos) instanceof DoorBlockEntity te ? te : null;
	}

	//#region Block entity
	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		if (isTop(state))
			return null;
		return createBlockEntity(pos, state);
	}

	protected DoorBlockEntity createBlockEntity(BlockPos pos, BlockState state)
	{
		return new DoorBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return isTop(state) ? null : (l, p, s, te) -> {
			if (te instanceof DoorBlockEntity door)
				door.tick();
		};
	}

	@Override
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}
	//#end

	//#region Events
	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
	{
		super.setPlacedBy(level, pos, state, placer, stack);
		DoorBlockEntity te = getDoor(level, pos);
		if (te != null && !level.isClientSide)
		{
			te.onBlockPlaced(stack);
			te.setCentered(shouldCenter(te));
			te.sync();
		}
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		DoorBlockEntity te = getDoor(level, pos);
		if (te == null)
			return InteractionResult.sidedSuccess(level.isClientSide);

		if (te.isLocked())
		{
			if (!level.isClientSide)
			{
				level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.8F, 1.2F);
				player.displayClientMessage(Component.translatable("message.malisisdoors.locked"), true);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		DoorDescriptor desc = te.getDescriptor();
		if (desc.hasCode() && !te.isOpened())
		{
			if (level.isClientSide)
				DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openDigicode(te.getBlockPos()));
			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		if (desc.getRedstoneBehavior() == RedstoneBehavior.REDSTONE_ONLY)
			return InteractionResult.PASS;

		if (level.isClientSide)
			return InteractionResult.SUCCESS;

		if (desc.getRedstoneBehavior() == RedstoneBehavior.REDSTONE_LOCK)
		{
			if (te.isPowered())
				return InteractionResult.CONSUME;
			DoorBlockEntity dd = te.getDoubleDoor();
			if (dd != null && dd.isPowered())
				return InteractionResult.CONSUME;
		}

		te.openOrCloseDoor();
		return InteractionResult.CONSUME;
	}

	/** Used by villagers and other entities. */
	@Override
	public void setOpen(@Nullable Entity entity, Level level, BlockState state, BlockPos pos, boolean open)
	{
		DoorBlockEntity te = getDoor(level, pos);
		if (te == null)
			return;
		DoorDescriptor desc = te.getDescriptor();
		if (te.isLocked() || desc.hasCode() || desc.getRedstoneBehavior() == RedstoneBehavior.REDSTONE_ONLY)
			return;
		if (desc.getRedstoneBehavior() == RedstoneBehavior.REDSTONE_LOCK && te.isPowered())
			return;
		if (open == te.isOpened() || te.isMoving())
			return;
		te.openOrCloseDoor();
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving)
	{
		if (level.isClientSide)
			return;
		if (isTop(state))
		{
			BlockState down = level.getBlockState(pos.below());
			if (down.is(this) && block != this)
				neighborChanged(down, level, pos.below(), block, fromPos, isMoving);
			return;
		}

		DoorBlockEntity te = getDoor(level, pos);
		if (te == null)
			return;

		//center check
		boolean centered = shouldCenter(te);
		DoorBlockEntity dd = te.getDoubleDoor();
		if (dd != null)
		{
			centered |= shouldCenter(dd);
			dd.setCentered(centered);
		}
		te.setCentered(centered);

		DoorDescriptor desc = te.getDescriptor();
		if (desc.getRedstoneBehavior() == RedstoneBehavior.HAND_ONLY || desc.hasCode())
			return;
		if (block == this || !block.defaultBlockState().isSignalSource())
			return;

		if (desc.getRedstoneBehavior() == RedstoneBehavior.REDSTONE_LOCK)
		{
			//only keep track of the power, the door is locked while powered
			te.setPoweredSilently(level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above()));
			return;
		}
		te.updatePowered();
	}

	protected boolean shouldCenter(DoorBlockEntity te)
	{
		return te.shouldCenter();
	}
	//#end

	//#region Shapes
	protected VoxelShape getDoorShape(BlockState state, BlockGetter level, BlockPos pos, boolean selection)
	{
		DoorBlockEntity te = getDoor(level, pos);
		if (te == null || te.getMovement() == null)
			return null;
		if (te.isMoving())
			return Shapes.empty();
		IDoorMovement mvt = te.getMovement();
		boolean top = te.isTopBlock(pos);
		AABB aabb = te.isOpened() ? mvt.getOpenBoundingBox(te, top, selection) : mvt.getClosedBoundingBox(te, top, selection);
		if (aabb == null)
			return Shapes.empty();
		if (te.isCentered())
			aabb = aabb.move(0, 0, 0.5F - IDoorMovement.DOOR_WIDTH / 2);
		aabb = AABBUtils.rotate(aabb, te.getDirection());
		return AABBUtils.toShape(aabb);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		VoxelShape shape = getDoorShape(state, level, pos, true);
		return shape != null ? shape : super.getShape(state, level, pos, context);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		VoxelShape shape = getDoorShape(state, level, pos, false);
		return shape != null ? shape : super.getShape(state, level, pos, context);
	}

	@Override
	public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos)
	{
		return Shapes.empty();
	}
	//#end

	//#region Drops
	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder)
	{
		if (isTop(state))
			return List.of();
		BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		if (be instanceof DoorBlockEntity te)
			return List.of(te.getItemStack());
		return List.of(new ItemStack(asItem()));
	}

	@Override
	public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state)
	{
		DoorBlockEntity te = getDoor(level, pos);
		return te != null ? te.getItemStack() : new ItemStack(asItem());
	}
	//#end
}
