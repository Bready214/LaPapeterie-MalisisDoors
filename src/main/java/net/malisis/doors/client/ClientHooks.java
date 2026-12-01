package net.malisis.doors.client;

import net.malisis.doors.client.render.MDItemRenderer;
import net.malisis.doors.client.screen.DigicodeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client only code called from common classes. */
public final class ClientHooks
{
	private static MDItemRenderer itemRenderer;

	public static final IClientItemExtensions ITEM_EXTENSIONS = new IClientItemExtensions()
	{
		@Override
		public BlockEntityWithoutLevelRenderer getCustomRenderer()
		{
			if (itemRenderer == null)
				itemRenderer = new MDItemRenderer();
			return itemRenderer;
		}
	};

	private ClientHooks()
	{}

	public static void openDigicode(BlockPos pos)
	{
		Minecraft.getInstance().setScreen(new DigicodeScreen(pos));
	}
}
