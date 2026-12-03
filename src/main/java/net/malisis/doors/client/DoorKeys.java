package net.malisis.doors.client;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.block.MDoorBlock;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.network.MDNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Key bindings : knock on the door being looked at, lock / unlock it when the player has its key.
 */
public final class DoorKeys
{
	public static final String CATEGORY = "key.categories.malisisdoors";
	public static final KeyMapping KNOCK = new KeyMapping("key.malisisdoors.knock", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_K, CATEGORY);
	public static final KeyMapping LOCK = new KeyMapping("key.malisisdoors.lock", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_J, CATEGORY);

	private DoorKeys()
	{}

	@Mod.EventBusSubscriber(modid = MalisisDoors.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
	public static final class Registration
	{
		private Registration()
		{}

		@SubscribeEvent
		public static void keys(RegisterKeyMappingsEvent event)
		{
			event.register(KNOCK);
			event.register(LOCK);
		}
	}

	@Mod.EventBusSubscriber(modid = MalisisDoors.MODID, value = Dist.CLIENT)
	public static final class Handler
	{
		private Handler()
		{}

		@SubscribeEvent
		public static void clientTick(TickEvent.ClientTickEvent event)
		{
			if (event.phase != TickEvent.Phase.END)
				return;
			while (KNOCK.consumeClick())
				send(false);
			while (LOCK.consumeClick())
				send(true);
		}

		private static void send(boolean lock)
		{
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null || mc.level == null || mc.screen != null)
				return;
			if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
				return;
			DoorBlockEntity te = MDoorBlock.getDoor(mc.level, hit.getBlockPos());
			if (lock ? !MDoorBlock.isHandDoor(te) : !MDoorBlock.isKnockable(te))
				return;
			if (!lock)
				mc.player.swing(InteractionHand.MAIN_HAND);
			MDNetwork.CHANNEL.sendToServer(new MDNetwork.DoorAction(hit.getBlockPos(), lock));
		}
	}
}
