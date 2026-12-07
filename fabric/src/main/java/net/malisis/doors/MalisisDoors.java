package net.malisis.doors;

import net.malisis.doors.network.MDNetwork;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDBlocks;
import net.malisis.doors.registry.MDItems;
import net.malisis.doors.registry.MDMenus;
import net.malisis.doors.registry.MDRecipes;
import net.malisis.doors.registry.MDSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.malisis.doors.reg.DeferredRegister;
import net.malisis.doors.reg.RegistryObject;

/**
 * Malisis' Doors, ported to Minecraft 1.20.1 / Forge from the 1.12.2 version by Ordinastie (MIT license).
 */
public class MalisisDoors implements net.fabricmc.api.ModInitializer
{
	public static final String MODID = "malisisdoors";
	public static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

	public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
	public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder()
			.title(Component.translatable("itemGroup.malisisdoors"))
			.icon(() -> new ItemStack(MDItems.JAIL_DOOR.get()))
			.displayItems((params, output) -> MDItems.TAB.forEach(ro -> output.accept(ro.get())))
			.build());

	@Override
	public void onInitialize()
	{
		MDSounds.SOUNDS.register();
		MDBlocks.BLOCKS.register();
		MDItems.ITEMS.register();
		MDBlockEntities.BLOCK_ENTITIES.register();
		MDMenus.MENUS.register();
		MDRecipes.SERIALIZERS.register();
		TABS.register();
		MDNetwork.register();
		DoorLocks.init();
		VanillaDoors.init0();
		//onItemUseFirst de Forge : la clé agit avant le clic sur la porte
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((p, l, h, hit) -> p.getItemInHand(h).getItem() instanceof net.malisis.doors.item.DoorKeyItem key
				? key.onItemUseFirst(p.getItemInHand(h), new net.minecraft.world.item.context.UseOnContext(p, h, hit))
				: net.minecraft.world.InteractionResult.PASS);
	}


	public static ResourceLocation rl(String path)
	{
		return new ResourceLocation(MODID, path);
	}
}
