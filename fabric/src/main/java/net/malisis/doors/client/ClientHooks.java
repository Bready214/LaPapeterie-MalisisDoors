package net.malisis.doors.client;

import net.malisis.doors.client.render.MDItemRenderer;
import net.malisis.doors.client.screen.DigicodeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;

/** Client only code called from common classes. */
public final class ClientHooks
{
	private static MDItemRenderer itemRenderer;

	/** Fabric : rendu OBJ des items RenderedItem / CustomDoorItem (remplace IClientItemExtensions). */
	public static void registerItemRenderers()
	{
		for (net.minecraft.world.item.Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM)
			if (item instanceof net.malisis.doors.item.RenderedItem.Simple || item instanceof net.malisis.doors.item.RenderedItem.Block3D
					|| item instanceof net.malisis.doors.item.RenderedItem.Door3D || item instanceof net.malisis.doors.item.CustomDoorItem)
				net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(item, (stack, mode, pose, buf, light, overlay) -> {
					if (itemRenderer == null)
						itemRenderer = new MDItemRenderer();
					itemRenderer.renderByItem(stack, mode, pose, buf, light, overlay);
				});
	}

	private ClientHooks()
	{}

	public static void openDigicode(BlockPos pos)
	{
		Minecraft.getInstance().setScreen(new DigicodeScreen(pos));
	}
}
