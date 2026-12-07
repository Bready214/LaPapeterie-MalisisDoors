package net.malisis.doors.blockentity;

import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A cell of a multiblock : only knows where its master is. */
public class PartBlockEntity extends BlockEntity
{
	private BlockPos offset;

	public PartBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.PART.get(), pos, state);
	}

	public BlockPos getMaster()
	{
		return offset == null ? null : worldPosition.offset(offset);
	}

	public void setMaster(BlockPos master)
	{
		offset = master.subtract(worldPosition);
		setChanged();
		if (level != null && !level.isClientSide)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		offset = tag.contains("mx") ? new BlockPos(tag.getInt("mx"), tag.getInt("my"), tag.getInt("mz")) : null;
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		if (offset != null)
		{
			tag.putInt("mx", offset.getX());
			tag.putInt("my", offset.getY());
			tag.putInt("mz", offset.getZ());
		}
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
}
