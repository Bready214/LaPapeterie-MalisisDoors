package net.malisis.doors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.malisis.doors.block.MDoorBlock;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.item.DoorKeyItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Knocking on doors and door keys (server side).
 */
@Mod.EventBusSubscriber(modid = MalisisDoors.MODID)
public final class DoorLocks
{
	private static final int KNOCKS = 3, KNOCK_INTERVAL = 5, KNOCK_COOLDOWN = 25;

	private record Knock(ServerLevel level, BlockPos pos, SoundEvent sound, long time)
	{}

	private static final List<Knock> PENDING = new ArrayList<>();
	private static final Map<UUID, Long> LAST_KNOCK = new HashMap<>();

	private DoorLocks()
	{}

	//#region Knock
	public static void knock(ServerPlayer player, DoorBlockEntity te, BlockPos pos)
	{
		if (!MDoorBlock.isKnockable(te))
			return;
		ServerLevel level = player.serverLevel();
		long now = level.getGameTime();
		Long last = LAST_KNOCK.get(player.getUUID());
		if (last != null && now - last < KNOCK_COOLDOWN && now >= last)
			return;
		LAST_KNOCK.put(player.getUUID(), now);

		SoundEvent sound = te.getBlockState().getSoundType(level, pos, player).getHitSound();
		for (int i = 0; i < KNOCKS; i++)
			PENDING.add(new Knock(level, pos, sound, now + i * KNOCK_INTERVAL));
		player.swing(InteractionHand.MAIN_HAND, false);
	}

	@SubscribeEvent
	public static void serverTick(TickEvent.ServerTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END || PENDING.isEmpty())
			return;
		for (Iterator<Knock> it = PENDING.iterator(); it.hasNext();)
		{
			Knock k = it.next();
			if (k.level.getGameTime() < k.time)
				continue;
			it.remove();
			if (k.level.isLoaded(k.pos))
				k.level.playSound(null, k.pos, k.sound, SoundSource.BLOCKS, 1.5F, 0.75F + k.level.random.nextFloat() * 0.1F);
		}
	}
	//#end

	//#region Keys
	/** Finds a key for this lock in the player's inventory (hands first). */
	public static ItemStack findKey(Player player, String lockId)
	{
		if (lockId == null)
			return ItemStack.EMPTY;
		for (InteractionHand hand : InteractionHand.values())
			if (lockId.equals(DoorKeyItem.getLockId(player.getItemInHand(hand))))
				return player.getItemInHand(hand);
		for (ItemStack stack : player.getInventory().items)
			if (lockId.equals(DoorKeyItem.getLockId(stack)))
				return stack;
		return ItemStack.EMPTY;
	}

	/** Locks or unlocks the door if the player has its key. */
	public static void toggleLock(ServerPlayer player, DoorBlockEntity te)
	{
		if (!MDoorBlock.isHandDoor(te))
			return;
		if (te.getLockId() == null || findKey(player, te.getLockId()).isEmpty())
		{
			player.displayClientMessage(Component.translatable(te.getLockId() == null ? "message.malisisdoors.no_lock"
					: "message.malisisdoors.no_key"), true);
			return;
		}
		setLocked(player, te, !te.isLocked());
	}

	public static void setLocked(ServerPlayer player, DoorBlockEntity te, boolean locked)
	{
		te.setLocked(locked);
		player.level().playSound(null, te.getBlockPos(), locked ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN,
				SoundSource.BLOCKS, 0.6F, 1.8F);
		player.displayClientMessage(Component.translatable(locked ? "message.malisisdoors.door_locked" : "message.malisisdoors.door_unlocked"),
				true);
	}

	/** A key used on a door : cuts a blank key, or locks / unlocks the door. */
	public static void useKey(ServerPlayer player, InteractionHand hand, ItemStack key, DoorBlockEntity te)
	{
		String keyId = DoorKeyItem.getLockId(key);
		if (keyId != null)
		{
			if (keyId.equals(te.getLockId()))
				setLocked(player, te, !te.isLocked());
			else
				player.displayClientMessage(Component.translatable("message.malisisdoors.wrong_key"), true);
			return;
		}

		//blank key
		String message;
		String lockId = te.getLockId();
		if (lockId == null)
		{
			lockId = UUID.randomUUID().toString();
			te.setLockId(lockId);
			message = "message.malisisdoors.key_cut";
		}
		else if (!findKey(player, lockId).isEmpty())
			message = "message.malisisdoors.key_copied";
		else
		{
			player.displayClientMessage(Component.translatable("message.malisisdoors.already_keyed"), true);
			return;
		}

		ItemStack cut = key.split(1);
		DoorKeyItem.setLock(cut, lockId, te.getBlockPos());
		if (key.isEmpty())
			player.setItemInHand(hand, cut);
		else if (!player.getInventory().add(cut))
			player.drop(cut, false);
		player.level().playSound(null, te.getBlockPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.5F, 1.6F);
		player.displayClientMessage(Component.translatable(message), true);
	}
	//#end
}
