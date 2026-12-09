package net.malisis.doors.registry;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.block.BigDoorBlock;
import net.malisis.doors.block.MDoorBlock;
import net.malisis.doors.item.CustomDoorItem;
import net.malisis.doors.item.DoorKeyItem;
import net.malisis.doors.item.ForcefieldItem;
import net.malisis.doors.item.MDoorItem;
import net.malisis.doors.item.RenderedItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MDItems
{
	public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MalisisDoors.MODID);

	/** Items shown in the creative tab, in order. */
	public static final List<RegistryObject<? extends Item>> TAB = new ArrayList<>();

	/** Hidden items used to place the animated versions of vanilla blocks (the player only ever holds vanilla items). */
	public static final Map<Wood, RegistryObject<Item>> WOOD_DOORS = new EnumMap<>(Wood.class);
	public static final Map<Wood, RegistryObject<Item>> WOOD_TRAPDOORS = new EnumMap<>(Wood.class);
	public static final Map<Wood, RegistryObject<Item>> WOOD_FENCE_GATES = new EnumMap<>(Wood.class);
	public static final RegistryObject<Item> IRON_DOOR, IRON_TRAPDOOR;

	public static final RegistryObject<Item> WOOD_SLIDING_DOOR, IRON_SLIDING_DOOR, JAIL_DOOR, LABORATORY_DOOR, FACTORY_DOOR, SHOJI_DOOR;
	public static final RegistryObject<Item> ENTRANCE_DOOR, INTERIOR_DOOR, GLASS_DOOR, METAL_DOOR, CHALET_DOOR;
	public static final RegistryObject<Item> AUTOMATIC_DOOR, SECURITY_DOOR, SERVICE_DOOR, FIRE_DOOR;
	public static final RegistryObject<Item> SALOON_DOOR, VERTICAL_HATCH, CUSTOM_DOOR, SLIDING_TRAPDOOR, CAMO_FENCE_GATE, GARAGE_DOOR;
	public static final RegistryObject<Item> RUSTY_HATCH, RUSTY_LADDER, RUSTY_HANDLE, HITECH_DOOR, FORCEFIELD_CONTROLLER, DOOR_FACTORY;
	public static final RegistryObject<Item> DOOR_KEY, DOORBELL;
	public static final List<RegistryObject<Item>> CURTAINS = new ArrayList<>();
	public static final List<RegistryObject<Item>> GARAGE_DOORS = new ArrayList<>();
	public static final Map<BigDoorBlock.Type, RegistryObject<Item>> BIG_DOORS = new EnumMap<>(BigDoorBlock.Type.class);

	private static RegistryObject<Item> door(String name, Supplier<? extends Block> block, boolean tab)
	{
		RegistryObject<Item> ro = ITEMS.register(name, () -> new MDoorItem(block.get(), new Item.Properties()));
		if (tab)
			TAB.add(ro);
		return ro;
	}

	private static RegistryObject<Item> block(String name, Supplier<? extends Block> block, boolean tab)
	{
		RegistryObject<Item> ro = ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
		if (tab)
			TAB.add(ro);
		return ro;
	}

	static
	{
		for (Wood w : Wood.values())
		{
			WOOD_DOORS.put(w, door(w.name + "_door", MDBlocks.WOOD_DOORS.get(w), false));
			WOOD_TRAPDOORS.put(w, block(w.name + "_trapdoor", MDBlocks.WOOD_TRAPDOORS.get(w), false));
			WOOD_FENCE_GATES.put(w, block(w.name + "_fence_gate", MDBlocks.WOOD_FENCE_GATES.get(w), false));
		}
		IRON_DOOR = door("iron_door", MDBlocks.IRON_DOOR, false);
		IRON_TRAPDOOR = block("iron_trapdoor", MDBlocks.IRON_TRAPDOOR, false);

		JAIL_DOOR = door("jail_door", MDBlocks.JAIL_DOOR, true);
		WOOD_SLIDING_DOOR = door("wood_sliding_door", MDBlocks.WOOD_SLIDING_DOOR, true);
		IRON_SLIDING_DOOR = door("iron_sliding_door", MDBlocks.IRON_SLIDING_DOOR, true);
		LABORATORY_DOOR = door("laboratory_door", MDBlocks.LABORATORY_DOOR, true);
		FACTORY_DOOR = door("factory_door", MDBlocks.FACTORY_DOOR, true);
		SHOJI_DOOR = door("shoji_door", MDBlocks.SHOJI_DOOR, true);
		ENTRANCE_DOOR = door("entrance_door", MDBlocks.ENTRANCE_DOOR, true);
		INTERIOR_DOOR = door("interior_door", MDBlocks.INTERIOR_DOOR, true);
		GLASS_DOOR = door("glass_door", MDBlocks.GLASS_DOOR, true);
		METAL_DOOR = door("metal_door", MDBlocks.METAL_DOOR, true);
		CHALET_DOOR = door("chalet_door", MDBlocks.CHALET_DOOR, true);
		AUTOMATIC_DOOR = door("automatic_door", MDBlocks.AUTOMATIC_DOOR, true);
		SECURITY_DOOR = door("security_door", MDBlocks.SECURITY_DOOR, true);
		SERVICE_DOOR = door("service_door", MDBlocks.SERVICE_DOOR, true);
		FIRE_DOOR = door("fire_door", MDBlocks.FIRE_DOOR, true);
		SALOON_DOOR = door("saloon_door", MDBlocks.SALOON_DOOR, true);
		VERTICAL_HATCH = ITEMS.register("vertical_hatch", () -> new RenderedItem.Door3D(MDBlocks.VERTICAL_HATCH.get(), new Item.Properties()));
		TAB.add(VERTICAL_HATCH);
		for (RegistryObject<MDoorBlock> c : MDBlocks.CURTAINS.values())
			CURTAINS.add(door(c.getId().getPath(), c, true));
		for (var c : MDBlocks.CURTAIN_PANELS.values())
			CURTAINS.add(block(c.getId().getPath(), c, true));
		CUSTOM_DOOR = ITEMS.register("custom_door", () -> new CustomDoorItem(MDBlocks.CUSTOM_DOOR.get(), new Item.Properties()));

		SLIDING_TRAPDOOR = block("sliding_trapdoor", MDBlocks.SLIDING_TRAPDOOR, true);
		CAMO_FENCE_GATE = block("camo_fence_gate", MDBlocks.CAMO_FENCE_GATE, true);
		GARAGE_DOOR = block("garage_door", MDBlocks.GARAGE_DOOR, true);
		for (var e : MDBlocks.GARAGE_DOORS.entrySet())
			if (e.getKey() != net.malisis.doors.block.GarageDoorBlock.Style.SECTIONAL)
				GARAGE_DOORS.add(block(e.getKey().id, e.getValue(), true));
		for (BigDoorBlock.Type type : BigDoorBlock.Type.values())
			BIG_DOORS.put(type, block(type.name, MDBlocks.BIG_DOORS.get(type), true));
		RUSTY_HANDLE = ITEMS.register("rusty_handle", () -> new RenderedItem.Simple(new Item.Properties()));
		TAB.add(RUSTY_HANDLE);
		RUSTY_HATCH = block("rusty_hatch", MDBlocks.RUSTY_HATCH, true);
		RUSTY_LADDER = ITEMS.register("rusty_ladder", () -> new RenderedItem.Block3D(MDBlocks.RUSTY_LADDER.get(), new Item.Properties()));
		TAB.add(RUSTY_LADDER);
		HITECH_DOOR = ITEMS.register("hitech_door", () -> new RenderedItem.Block3D(MDBlocks.HITECH_DOOR.get(), new Item.Properties()));
		TAB.add(HITECH_DOOR);
		FORCEFIELD_CONTROLLER = ITEMS.register("forcefield_controller", () -> new ForcefieldItem(new Item.Properties()));
		TAB.add(FORCEFIELD_CONTROLLER);
		DOOR_FACTORY = block("door_factory", MDBlocks.DOOR_FACTORY, true);
		DOOR_KEY = ITEMS.register("door_key", () -> new DoorKeyItem(new Item.Properties().stacksTo(16)));
		TAB.add(DOOR_KEY);
		DOORBELL = block("doorbell", MDBlocks.DOORBELL, true);
	}

	private MDItems()
	{}
}
