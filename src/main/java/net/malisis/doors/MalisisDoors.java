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
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Malisis' Doors, ported to Minecraft 1.20.1 / Forge from the 1.12.2 version by Ordinastie (MIT license).
 */
@Mod(MalisisDoors.MODID)
public class MalisisDoors
{
	public static final String MODID = "malisisdoors";
	public static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

	public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
	public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.malisisdoors"))
			.icon(() -> new ItemStack(MDItems.JAIL_DOOR.get()))
			.displayItems((params, output) -> MDItems.TAB.forEach(ro -> output.accept(ro.get())))
			.build());

	public MalisisDoors()
	{
		IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
		MDSounds.SOUNDS.register(bus);
		MDBlocks.BLOCKS.register(bus);
		MDItems.ITEMS.register(bus);
		MDBlockEntities.BLOCK_ENTITIES.register(bus);
		MDMenus.MENUS.register(bus);
		MDRecipes.SERIALIZERS.register(bus);
		TABS.register(bus);
		bus.addListener(this::commonSetup);
		ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MDConfig.SPEC);
	}

	private void commonSetup(FMLCommonSetupEvent event)
	{
		event.enqueueWork(MDNetwork::register);
	}

	public static ResourceLocation rl(String path)
	{
		return new ResourceLocation(MODID, path);
	}
}
