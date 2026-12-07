package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.menu.DoorFactoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.malisis.doors.forge.IForgeMenuType;
import net.malisis.doors.reg.DeferredRegister;
import net.malisis.doors.reg.RegistryObject;

public final class MDMenus
{
	public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.MENU, MalisisDoors.MODID);

	public static final RegistryObject<MenuType<DoorFactoryMenu>> DOOR_FACTORY = MENUS.register("door_factory",
			() -> IForgeMenuType.create(DoorFactoryMenu::new));

	private MDMenus()
	{}
}
