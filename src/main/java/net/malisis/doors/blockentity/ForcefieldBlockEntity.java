package net.malisis.doors.blockentity;

import java.util.ArrayList;
import java.util.List;

import net.malisis.doors.item.ForcefieldItem;
import net.malisis.doors.multiblock.IMultiblock;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Forcefield : a flat wall/floor of energy created with the Forcefield Controller.
 * The box is relative to the origin (min corner).
 */
public class ForcefieldBlockEntity extends BlockEntity implements IMultiblock
{
	private AABB box = new AABB(0, 0, 0, 1, 1, 1);
	private boolean opened = false;

	public ForcefieldBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.FORCEFIELD.get(), pos, state);
	}

	public AABB getBox()
	{
		return box;
	}

	public void setBox(AABB box)
	{
		this.box = box;
		sync();
	}

	public boolean isOpened()
	{
		return opened;
	}

	public void switchForcefield()
	{
		opened = !opened;
		sync();
	}

	private void sync()
	{
		setChanged();
		if (level != null && !level.isClientSide)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
	}

	@Override
	public BlockPos getMasterPos()
	{
		return worldPosition;
	}

	@Override
	public List<BlockPos> getCells()
	{
		List<BlockPos> list = new ArrayList<>();
		for (int x = (int) box.minX; x < box.maxX; x++)
			for (int y = (int) box.minY; y < box.maxY; y++)
				for (int z = (int) box.minZ; z < box.maxZ; z++)
					list.add(worldPosition.offset(x, y, z));
		return list;
	}

	/** The plane of the forcefield, relative to the origin. */
	public AABB getPlane(float thickness)
	{
		float h = thickness / 2;
		if (box.getYsize() == 1)
			return new AABB(box.minX, 0.5F - h, box.minZ, box.maxX, 0.5F + h, box.maxZ);
		else if (box.getXsize() == 1)
			return new AABB(0.5F - h, box.minY, box.minZ, 0.5F + h, box.maxY, box.maxZ);
		else
			return new AABB(box.minX, box.minY, 0.5F - h, box.maxX, box.maxY, 0.5F + h);
	}

	@Override
	public List<AABB> getBoxes(boolean collision)
	{
		List<AABB> list = new ArrayList<>();
		if (collision)
		{
			if (!opened)
				list.add(getPlane(1 / 16F));
		}
		else
			list.add(box);
		return list;
	}

	@Override
	public InteractionResult useCell(BlockPos cell, Player player, InteractionHand hand, BlockHitResult hit)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (!(stack.getItem() instanceof ForcefieldItem item))
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (player.isShiftKeyDown())
		{
			if (item.destroyForcefield(stack, box))
			{
				for (BlockPos p : getCells())
					level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
			}
		}
		else if (item.toggleForcefield(stack, box))
			switchForcefield();
		return InteractionResult.CONSUME;
	}

	@Override
	public ItemStack getCloneItem()
	{
		return new ItemStack(MDItems.FORCEFIELD_CONTROLLER.get());
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		opened = tag.getBoolean("opened");
		if (tag.contains("minX"))
			box = new AABB(tag.getDouble("minX"), tag.getDouble("minY"), tag.getDouble("minZ"), tag.getDouble("maxX"), tag.getDouble("maxY"),
					tag.getDouble("maxZ"));
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.putBoolean("opened", opened);
		tag.putDouble("minX", box.minX);
		tag.putDouble("minY", box.minY);
		tag.putDouble("minZ", box.minZ);
		tag.putDouble("maxX", box.maxX);
		tag.putDouble("maxY", box.maxY);
		tag.putDouble("maxZ", box.maxZ);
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
		return box.move(worldPosition).inflate(1);
	}
}
