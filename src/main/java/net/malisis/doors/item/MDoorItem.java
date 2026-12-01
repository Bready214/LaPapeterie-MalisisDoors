package net.malisis.doors.item;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.block.MDoorBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Door item, shows the movement when the door was modified in the Door Factory. */
public class MDoorItem extends DoubleHighBlockItem
{
	public MDoorItem(Block block, Properties props)
	{
		super(block, props);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		appendDoorTooltip(stack, tooltip);
	}

	public static void appendDoorTooltip(ItemStack stack, List<Component> tooltip)
	{
		if (stack.getTag() == null || !stack.getTag().contains(MDoorBlock.DOOR_TAG))
			return;
		String movement = stack.getTag().getCompound(MDoorBlock.DOOR_TAG).getString("movement");
		tooltip.add(Component.translatable("door_movement." + movement).withStyle(ChatFormatting.WHITE));
		if (stack.getTag().getCompound(MDoorBlock.DOOR_TAG).contains("code"))
			tooltip.add(Component.translatable("tooltip.malisisdoors.digicode").withStyle(ChatFormatting.GRAY));
	}
}
