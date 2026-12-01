package net.malisis.doors.item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.block.MDoorBlock;
import net.malisis.doors.blockentity.DoorFactoryBlockEntity;
import net.malisis.doors.registry.MDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** Item of the doors created in the Door Factory. */
public class CustomDoorItem extends MDoorItem
{
	private static final Map<Item, BlockState> ITEMS_ALLOWED = new HashMap<>();

	static
	{
		ITEMS_ALLOWED.put(Items.FLINT_AND_STEEL, Blocks.FIRE.defaultBlockState());
		ITEMS_ALLOWED.put(Items.ENDER_PEARL, Blocks.NETHER_PORTAL.defaultBlockState());
		ITEMS_ALLOWED.put(Items.WATER_BUCKET, Blocks.WATER.defaultBlockState());
		ITEMS_ALLOWED.put(Items.LAVA_BUCKET, Blocks.LAVA.defaultBlockState());
	}

	public CustomDoorItem(Block block, Properties props)
	{
		super(block, props.rarity(Rarity.RARE));
	}

	public static BlockState getStateFromItem(ItemStack stack)
	{
		if (stack.getItem() instanceof BlockItem bi)
			return bi.getBlock().defaultBlockState();
		return null;
	}

	public static boolean canBeUsedForDoor(ItemStack stack, boolean frame)
	{
		if (!frame && ITEMS_ALLOWED.containsKey(stack.getItem()))
			return true;
		BlockState state = getStateFromItem(stack);
		return state != null && state.getRenderShape() == RenderShape.MODEL && !(state.getBlock() instanceof MDoorBlock);
	}

	public static ItemStack fromDoorFactory(DoorFactoryBlockEntity te)
	{
		ItemStack isFrame = te.inventory.getItem(DoorFactoryBlockEntity.FRAME);
		ItemStack isTop = te.inventory.getItem(DoorFactoryBlockEntity.TOP);
		ItemStack isBottom = te.inventory.getItem(DoorFactoryBlockEntity.BOTTOM);
		if (!canBeUsedForDoor(isFrame, true) || !canBeUsedForDoor(isTop, false) || !canBeUsedForDoor(isBottom, false))
			return ItemStack.EMPTY;

		BlockState frame = getStateFromItem(isFrame);
		BlockState top = ITEMS_ALLOWED.getOrDefault(isTop.getItem(), getStateFromItem(isTop));
		BlockState bottom = ITEMS_ALLOWED.getOrDefault(isBottom.getItem(), getStateFromItem(isBottom));

		ItemStack stack = new ItemStack(MDItems.CUSTOM_DOOR.get());
		CompoundTag nbt = stack.getOrCreateTag();
		CompoundTag door = new CompoundTag();
		te.buildDescriptor().writeNBT(door);
		nbt.put(MDoorBlock.DOOR_TAG, door);
		writeMaterials(nbt, frame, top, bottom);
		return stack;
	}

	public static BlockState[] readMaterials(CompoundTag nbt)
	{
		BlockState frame = Blocks.OAK_PLANKS.defaultBlockState();
		BlockState top = Blocks.GLASS.defaultBlockState();
		BlockState bottom = Blocks.GLASS.defaultBlockState();
		if (nbt != null)
		{
			if (nbt.contains("frame"))
				frame = read(nbt.getCompound("frame"), frame);
			if (nbt.contains("topMaterial"))
				top = read(nbt.getCompound("topMaterial"), top);
			if (nbt.contains("bottomMaterial"))
				bottom = read(nbt.getCompound("bottomMaterial"), bottom);
		}
		return new BlockState[] { frame, top, bottom };
	}

	private static BlockState read(CompoundTag tag, BlockState def)
	{
		BlockState s = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag);
		return s.isAir() ? def : s;
	}

	public static CompoundTag writeMaterials(CompoundTag nbt, BlockState frame, BlockState top, BlockState bottom)
	{
		nbt.put("frame", NbtUtils.writeBlockState(frame != null ? frame : Blocks.OAK_PLANKS.defaultBlockState()));
		nbt.put("topMaterial", NbtUtils.writeBlockState(top != null ? top : Blocks.GLASS.defaultBlockState()));
		nbt.put("bottomMaterial", NbtUtils.writeBlockState(bottom != null ? bottom : Blocks.GLASS.defaultBlockState()));
		return nbt;
	}

	@Override
	public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer)
	{
		consumer.accept(net.malisis.doors.client.ClientHooks.ITEM_EXTENSIONS);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		if (stack.getTag() == null)
			return;
		BlockState[] mats = readMaterials(stack.getTag());
		for (BlockState s : mats)
			tooltip.add(s.getBlock().getName().withStyle(ChatFormatting.GRAY));
	}
}
