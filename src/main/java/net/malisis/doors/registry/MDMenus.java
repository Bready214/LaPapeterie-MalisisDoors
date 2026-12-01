package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.menu.DoorFactoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MDMenus
{
	public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MalisisDoors.MODID);

	public static final RegistryObject<MenuType<DoorFactoryMenu>> DOOR_FACTORY = MENUS.register("door_factory",
			() -> IForgeMenuType.create(DoorFactoryMenu::new));

	private MDMenus()
	{}
}
