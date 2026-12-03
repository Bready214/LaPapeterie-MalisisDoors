package net.malisis.doors.item;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.malisis.doors.DoorLocks;
import net.malisis.doors.block.MDoorBlock;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Door key : blank until used on a door, it then locks and unlocks that door (and its double door).
 */
public class DoorKeyItem extends Item
{
	private static final String LOCK = "LockId", DOOR = "DoorPos";

	public DoorKeyItem(Properties props)
	{
		super(props);
	}

	public static @Nullable String getLockId(ItemStack stack)
	{
		if (!(stack.getItem() instanceof DoorKeyItem) || stack.getTag() == null || !stack.getTag().contains(LOCK))
			return null;
		return stack.getTag().getString(LOCK);
	}

	public static void setLock(ItemStack stack, String lockId, BlockPos pos)
	{
		CompoundTag tag = stack.getOrCreateTag();
		tag.putString(LOCK, lockId);
		tag.putLong(DOOR, pos.asLong());
	}

	@Override
	public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext ctx)
	{
		DoorBlockEntity te = MDoorBlock.getDoor(ctx.getLevel(), ctx.getClickedPos());
		if (!MDoorBlock.isHandDoor(te) || ctx.getPlayer() == null)
			return InteractionResult.PASS;
		//another door's key on an unlocked door : the door just opens
		String keyId = getLockId(stack);
		if (keyId != null && !keyId.equals(te.getLockId()) && !te.isLocked())
			return InteractionResult.PASS;
		if (ctx.getPlayer() instanceof ServerPlayer player)
			DoorLocks.useKey(player, ctx.getHand(), stack, te);
		return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
	}

	@Override
	public boolean isFoil(ItemStack stack)
	{
		return false;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		if (getLockId(stack) == null)
		{
			tooltip.add(Component.translatable("tooltip.malisisdoors.key_blank").withStyle(ChatFormatting.GRAY));
			return;
		}
		BlockPos pos = BlockPos.of(stack.getTag().getLong(DOOR));
		tooltip.add(Component.translatable("tooltip.malisisdoors.key_door", pos.getX() + ", " + pos.getY() + ", " + pos.getZ())
				.withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("tooltip.malisisdoors.key_use").withStyle(ChatFormatting.DARK_GRAY));
	}
}
