package net.malisis.doors.block;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.blockentity.BigDoorBlockEntity;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;

/**
 * Carriage door, medieval door and the 3x3 big doors (ports of BigDoor and Door3x3).
 */
public class BigDoorBlock extends MultiblockMasterBlock
{
	public static final String FRAME_TAG = "Frame";
	private static final float DW = IDoorMovement.DOOR_WIDTH;

	public enum Type
	{
		CARRIAGE("carriage_door", false),
		MEDIEVAL("medieval_door", false),
		OAK("big_door_oak_3x3", false),
		SPRUCE("big_door_spruce_3x3", false),
		BIRCH("big_door_birch_3x3", false),
		JUNGLE("big_door_jungle_3x3", false),
		ACACIA("big_door_acacia_3x3", false),
		DARK_OAK("big_door_dark_oak_3x3", false),
		IRON("big_door_iron_3x3", true),
		RUSTY("big_door_rusty_3x3", true);

		public final String name;
		public final boolean metal;

		Type(String name, boolean metal)
		{
			this.name = name;
			this.metal = metal;
		}

		public boolean is3x3()
		{
			return this != CARRIAGE && this != MEDIEVAL;
		}

		public AABB placedBox()
		{
			return is3x3() ? new AABB(-1, 0, 1 - DW, 2, 3, 1) : new AABB(0, 0, 1 - DW, 4, 5, 1);
		}

		public ResourceLocation texture()
		{
			return MalisisDoors.rl("block/" + name);
		}
	}

	private final Type type;

	public BigDoorBlock(Properties props, Type type)
	{
		super(props);
		this.type = type;
	}

	public Type getDoorType()
	{
		return type;
	}

	@Override
	public List<BlockPos> getCells(BlockPos pos, BlockState state)
	{
		return MultiblockHelper.cellsFromBox(pos, type.placedBox(), state.getValue(FACING));
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new BigDoorBlockEntity(pos, state);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack)
	{
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof BigDoorBlockEntity te && stack.getTag() != null
				&& stack.getTag().contains(FRAME_TAG))
			te.setFrameState(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), stack.getTag().getCompound(FRAME_TAG)));
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder)
	{
		BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		if (be instanceof BigDoorBlockEntity te)
			return List.of(te.getDroppedItemStack());
		return super.getDrops(state, builder);
	}
}
