package net.malisis.doors.blockentity;

import java.util.List;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorState;
import net.malisis.doors.block.IDescriptorProvider;
import net.malisis.doors.block.MDoorBlock;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

/**
 * Port of MalisisDoors DoorTileEntity : handles the state machine of an animated door.
 * Timing uses the level game time (ticks) instead of the system clock.
 */
public class DoorBlockEntity extends BlockEntity
{
	private static final AABB DETECT_BASE = new AABB(0, 0, -1, 1, 2, 3);
	private static final DoorDescriptor FALLBACK = new DoorDescriptor();

	protected DoorDescriptor descriptor;
	protected DoorState state = DoorState.CLOSED;
	protected boolean moving;
	protected long startTick;
	protected boolean centered;
	protected boolean powered;
	/** Lock cut by a door key (null : no lock yet) and whether the door is locked. */
	protected String lockId;
	protected boolean locked;
	protected BooleanProperty openProperty = BlockStateProperties.OPEN;

	public DoorBlockEntity(BlockPos pos, BlockState blockState)
	{
		this(MDBlockEntities.DOOR.get(), pos, blockState);
	}

	protected DoorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState)
	{
		super(type, pos, blockState);
		if (isOpened(blockState))
			state = DoorState.OPENED;
	}

	//#region Getters
	public DoorDescriptor getDescriptor()
	{
		if (descriptor != null)
			return descriptor;
		return getDefaultDescriptor();
	}

	public DoorDescriptor getDefaultDescriptor()
	{
		if (getBlockState().getBlock() instanceof IDescriptorProvider p)
			return p.getDescriptor();
		return FALLBACK;
	}

	public void setDescriptor(DoorDescriptor descriptor)
	{
		this.descriptor = descriptor;
	}

	public boolean hasCustomDescriptor()
	{
		return descriptor != null && !descriptor.sameBehavior(getDefaultDescriptor());
	}

	public IDoorMovement getMovement()
	{
		return getDescriptor().getMovement();
	}

	public int getOpeningTime()
	{
		return getDescriptor().getOpeningTime();
	}

	public DoorState getState()
	{
		return state;
	}

	public boolean isMoving()
	{
		return moving;
	}

	public long now()
	{
		return level != null ? level.getGameTime() : 0;
	}

	/** Ticks elapsed since the start of the current movement. */
	public float getElapsed(float partialTick)
	{
		return now() - startTick + partialTick;
	}

	public Direction getDirection()
	{
		BlockState s = getBlockState();
		return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
	}

	public boolean isTopBlock(BlockPos pos)
	{
		return worldPosition.above().equals(pos);
	}

	public boolean isOpened()
	{
		return isOpened(getBlockState());
	}

	public boolean isOpened(BlockState s)
	{
		return s != null && s.hasProperty(openProperty) && s.getValue(openProperty);
	}

	public boolean isHingeLeft()
	{
		BlockState s = getBlockState();
		return s.getBlock() instanceof DoorBlock && s.getValue(BlockStateProperties.DOOR_HINGE) == DoorHingeSide.LEFT;
	}

	public boolean isCentered()
	{
		return centered;
	}

	public boolean isPowered()
	{
		return powered;
	}

	public String getLockId()
	{
		return lockId;
	}

	public boolean isLocked()
	{
		return locked;
	}

	/** Cuts the lock of this door (and of its double door). */
	public void setLockId(String lockId)
	{
		this.lockId = lockId;
		sync();
		DoorBlockEntity te = getDoubleDoor();
		if (te != null && te.lockId == null)
		{
			te.lockId = lockId;
			te.sync();
		}
	}

	/** Locks or unlocks this door (and its double door when it uses the same lock) : a door being locked is closed first. */
	public void setLocked(boolean locked)
	{
		DoorBlockEntity te = getDoubleDoor();
		if (locked)
			close();
		this.locked = locked;
		sync();
		if (te != null && lockId != null && lockId.equals(te.lockId))
		{
			te.locked = locked;
			te.sync();
		}
	}
	//#end

	//#region Redstone / centering
	public void updatePowered()
	{
		if (level == null)
			return;
		setPowered(level.hasNeighborSignal(worldPosition) || level.hasNeighborSignal(worldPosition.above()));
	}

	public void setPowered(boolean powered)
	{
		boolean wasPowered = this.powered;
		this.powered = powered;
		setChanged();
		if (wasPowered && !powered && !isDoubleDoorPowered())
			close();
		else if (!wasPowered && powered)
			open();
	}

	/** Updates the power state without opening or closing the door (redstone lock). */
	public void setPoweredSilently(boolean powered)
	{
		this.powered = powered;
		setChanged();
	}

	public boolean isDoubleDoorPowered()
	{
		DoorBlockEntity te = getDoubleDoor();
		return te != null && te.isPowered();
	}

	public boolean shouldCenter()
	{
		if (level == null || getMovement() == null)
			return false;
		Direction offset = getDirection().getClockWise();
		return isCenterBlock(level.getBlockState(worldPosition.relative(offset, 1)))
				|| isCenterBlock(level.getBlockState(worldPosition.relative(offset, -1)));
	}

	public static boolean isCenterBlock(BlockState s)
	{
		Block b = s.getBlock();
		return b instanceof IronBarsBlock || b instanceof WallBlock || b instanceof FenceBlock;
	}

	public void setCentered(boolean centered)
	{
		if (this.centered == centered)
			return;
		this.centered = centered;
		sync();
	}
	//#end

	public ItemStack getItemStack()
	{
		ItemStack stack = new ItemStack(getBlockState().getBlock().asItem());
		if (hasCustomDescriptor())
		{
			CompoundTag nbt = new CompoundTag();
			descriptor.writeNBT(nbt);
			stack.getOrCreateTag().put(MDoorBlock.DOOR_TAG, nbt);
		}
		return stack;
	}

	public void onBlockPlaced(ItemStack stack)
	{
		if (stack.getTag() != null && stack.getTag().contains(MDoorBlock.DOOR_TAG))
			descriptor = new DoorDescriptor(stack.getTag().getCompound(MDoorBlock.DOOR_TAG));
		setChanged();
	}

	//#region State machine
	public void openOrCloseDoor()
	{
		if (state == DoorState.OPENED)
			close();
		else
			open();
	}

	public boolean open()
	{
		if (locked || state == DoorState.OPENING || state == DoorState.OPENED)
			return false;
		setDoorState(DoorState.OPENING);
		DoorBlockEntity te = getDoubleDoor();
		if (te != null)
			te.setDoorState(DoorState.OPENING);
		return true;
	}

	public boolean close()
	{
		if (state == DoorState.CLOSING || state == DoorState.CLOSED)
			return false;
		setDoorState(DoorState.CLOSING);
		DoorBlockEntity te = getDoubleDoor();
		if (te != null)
			te.setDoorState(DoorState.CLOSING);
		return true;
	}

	public void setDoorState(DoorState newState)
	{
		if (state == newState)
			return;
		state = newState;
		if (level == null)
			return;

		if (newState.isMoving())
			startMoving();
		else
		{
			moving = false;
			if (!level.isClientSide)
				applyOpenState(newState == DoorState.OPENED);
		}

		if (!level.isClientSide)
		{
			playSound();
			sync();
		}
	}

	protected void startMoving()
	{
		if (moving)
		{
			//reverse the movement where it currently is
			float elapsed = Math.min(getElapsed(0), getOpeningTime());
			startTick = now() - (long) Math.max(0, getOpeningTime() - elapsed);
		}
		else
		{
			startTick = now();
			moving = true;
		}
	}

	/** Changes the blockstate once the animation is done. */
	protected void applyOpenState(boolean opened)
	{
		BlockState s = level.getBlockState(worldPosition);
		if (s.hasProperty(openProperty) && s.getValue(openProperty) != opened)
			level.setBlock(worldPosition, s.setValue(openProperty, opened), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
	}

	public void playSound()
	{
		if (level == null || level.isClientSide || getDescriptor().getSound() == null)
			return;
		SoundEvent sound = getDescriptor().getSound().getSound(state);
		if (sound != null)
			level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1F, 1F);
	}

	public void sync()
	{
		setChanged();
		if (level != null && !level.isClientSide)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
	}

	/** Gets the matching double door. */
	public DoorBlockEntity getDoubleDoor()
	{
		if (level == null || !getDescriptor().isDoubleDoor())
			return null;
		Direction offset = getDirection().getCounterClockWise();
		if (isHingeLeft())
			offset = offset.getOpposite();
		DoorBlockEntity te = MDoorBlock.getDoor(level, worldPosition.relative(offset));
		return isMatchingDoubleDoor(te) ? te : null;
	}

	public boolean isMatchingDoubleDoor(DoorBlockEntity te)
	{
		if (te == null || te == this)
			return false;
		if (getBlockState().getBlock() != te.getBlockState().getBlock())
			return false;
		if (getDirection() != te.getDirection())
			return false;
		if (getMovement() != te.getMovement())
			return false;
		if (isOpened() != te.isOpened())
			return false;
		if (isHingeLeft() == te.isHingeLeft())
			return false;
		return true;
	}

	protected boolean hasPlayer()
	{
		AABB aabb = AABBUtils.rotate(DETECT_BASE, getDirection().getOpposite()).move(worldPosition);
		List<Player> list = level.getEntitiesOfClass(Player.class, aabb);
		return !list.isEmpty();
	}

	protected boolean doubleDoorHasPlayer()
	{
		DoorBlockEntity te = getDoubleDoor();
		return te != null && te.hasPlayer();
	}

	public static <T extends DoorBlockEntity> void tick(Level level, BlockPos pos, BlockState state, T te)
	{
		te.tick();
	}

	public void tick()
	{
		if (moving && getElapsed(0) > getOpeningTime())
			setDoorState(state == DoorState.CLOSING ? DoorState.CLOSED : DoorState.OPENED);

		if (level.isClientSide)
			return;

		if (getDescriptor().hasProximityDetection() && (hasPlayer() || doubleDoorHasPlayer()))
		{
			open();
			return;
		}

		if (getDescriptor().getAutoCloseTime() > 0 && state == DoorState.OPENED && getElapsed(0) > getDescriptor().getAutoCloseTime())
			close();
	}
	//#end

	//#region NBT / sync
	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		descriptor = tag.contains("descriptor") ? new DoorDescriptor(tag.getCompound("descriptor")) : null;
		centered = tag.getBoolean("centered");
		powered = tag.getBoolean("powered");
		lockId = tag.contains("lockId") ? tag.getString("lockId") : null;
		locked = tag.getBoolean("locked");
		DoorState newState = DoorState.values()[Math.floorMod(tag.getInt("state"), DoorState.values().length)];
		if (level != null && level.isClientSide)
		{
			if (newState != state)
			{
				state = newState;
				if (newState.isMoving())
					startMoving();
				else
					moving = false;
			}
		}
		else
		{
			state = newState;
			moving = newState.isMoving();
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		if (descriptor != null)
		{
			CompoundTag d = new CompoundTag();
			descriptor.writeNBT(d);
			tag.put("descriptor", d);
		}
		tag.putInt("state", state.ordinal());
		tag.putBoolean("centered", centered);
		tag.putBoolean("powered", powered);
		if (lockId != null)
			tag.putString("lockId", lockId);
		tag.putBoolean("locked", locked);
	}

	@Override
	public CompoundTag getUpdateTag()
	{
		return saveWithoutMetadata();
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket()
	{
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public AABB getRenderBoundingBox()
	{
		return new AABB(worldPosition.offset(-1, 0, -1), worldPosition.offset(2, 3, 2));
	}
	//#end

	public boolean isLowerHalf(BlockState s)
	{
		return !s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER;
	}
}
