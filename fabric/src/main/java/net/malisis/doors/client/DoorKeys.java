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

/**
 * Key bindings : knock on the door being looked at, lock / unlock it when the player has its key.
 */
public final class DoorKeys
{
	public static final String CATEGORY = "key.categories.malisisdoors";
	public static final KeyMapping KNOCK = new KeyMapping("key.malisisdoors.knock", InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_K, CATEGORY);
	public static final KeyMapping LOCK = new KeyMapping("key.malisisdoors.lock", InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_J, CATEGORY);

	private DoorKeys()
	{}

	public static void init()
	{
		net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(KNOCK);
		net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(LOCK);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> Handler.clientTick());
	}

	public static final class Handler
	{
		private Handler()
		{}

		static void clientTick()
		{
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
