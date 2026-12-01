package net.malisis.doors.item;

import java.util.function.Consumer;

import net.malisis.doors.client.ClientHooks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Items drawn by {@link net.malisis.doors.client.render.MDItemRenderer} (OBJ models). */
public final class RenderedItem
{
	private RenderedItem()
	{}

	public static class Simple extends Item
	{
		public Simple(Properties props)
		{
			super(props);
		}

		@Override
		public void initializeClient(Consumer<IClientItemExtensions> consumer)
		{
			consumer.accept(ClientHooks.ITEM_EXTENSIONS);
		}
	}

	public static class Block3D extends BlockItem
	{
		public Block3D(Block block, Properties props)
		{
			super(block, props);
		}

		@Override
		public void initializeClient(Consumer<IClientItemExtensions> consumer)
		{
			consumer.accept(ClientHooks.ITEM_EXTENSIONS);
		}
	}

	public static class Door3D extends MDoorItem
	{
		public Door3D(Block block, Properties props)
		{
			super(block, props);
		}

		@Override
		public void initializeClient(Consumer<IClientItemExtensions> consumer)
		{
			consumer.accept(ClientHooks.ITEM_EXTENSIONS);
		}
	}
}
