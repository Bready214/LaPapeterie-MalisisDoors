package net.malisis.doors.blockentity;

import net.malisis.doors.item.CustomDoorItem;
import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Door made in the Door Factory : frame + top material + bottom material.
 */
public class CustomDoorBlockEntity extends DoorBlockEntity
{
	private BlockState frame = Blocks.OAK_PLANKS.defaultBlockState();
	private BlockState top = Blocks.GLASS.defaultBlockState();
	private BlockState bottom = Blocks.GLASS.defaultBlockState();

	public CustomDoorBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.CUSTOM_DOOR.get(), pos, state);
	}

	public BlockState getFrame()
	{
		return frame;
	}

	public BlockState getTop()
	{
		return top;
	}

	public BlockState getBottom()
	{
		return bottom;
	}

	public int getLightValue()
	{
		return Math.max(Math.max(frame.getLightEmission(), top.getLightEmission()), bottom.getLightEmission());
	}

	@Override
	public boolean hasCustomDescriptor()
	{
		return descriptor != null;
	}

	@Override
	public ItemStack getItemStack()
	{
		ItemStack stack = super.getItemStack();
		CustomDoorItem.writeMaterials(stack.getOrCreateTag(), frame, top, bottom);
		return stack;
	}

	@Override
	public void onBlockPlaced(ItemStack stack)
	{
		super.onBlockPlaced(stack);
		BlockState[] mats = CustomDoorItem.readMaterials(stack.getTag());
		frame = mats[0];
		top = mats[1];
		bottom = mats[2];
		centered = shouldCenter();
		sync();
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		BlockState[] mats = CustomDoorItem.readMaterials(tag);
		frame = mats[0];
		top = mats[1];
		bottom = mats[2];
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		CustomDoorItem.writeMaterials(tag, frame, top, bottom);
	}
}
