package net.malisis.doors.registry;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.MalisisDoors;
import net.malisis.doors.block.BigDoorBlock;
import net.malisis.doors.block.CustomDoorBlock;
import net.malisis.doors.block.DoorFactoryBlock;
import net.malisis.doors.block.DoorbellBlock;
import net.malisis.doors.block.ForcefieldBlock;
import net.malisis.doors.block.GarageDoorBlock;
import net.malisis.doors.block.HitechDoorBlock;
import net.malisis.doors.block.MDoorBlock;
import net.malisis.doors.block.MFenceGateBlock;
import net.malisis.doors.block.MTrapDoorBlock;
import net.malisis.doors.block.PartBlock;
import net.malisis.doors.block.RustyHatchBlock;
import net.malisis.doors.block.RustyLadderBlock;
import net.malisis.doors.block.SaloonDoorBlock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MDBlocks
{
	public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MalisisDoors.MODID);

	/** Animated versions of the vanilla blocks (they drop the vanilla item). */
	public static final Map<Wood, RegistryObject<MDoorBlock>> WOOD_DOORS = new EnumMap<>(Wood.class);
	public static final Map<Wood, RegistryObject<MTrapDoorBlock>> WOOD_TRAPDOORS = new EnumMap<>(Wood.class);
	public static final Map<Wood, RegistryObject<MFenceGateBlock>> WOOD_FENCE_GATES = new EnumMap<>(Wood.class);
	public static final RegistryObject<MDoorBlock> IRON_DOOR;
	public static final RegistryObject<MTrapDoorBlock> IRON_TRAPDOOR;

	/** Every block drawn by the door renderer (used for the block entity type). */
	public static final List<RegistryObject<? extends MDoorBlock>> DOORS = new ArrayList<>();
	public static final Map<DyeColor, RegistryObject<MDoorBlock>> CURTAINS = new LinkedHashMap<>();
	/** Rideaux d'un bloc, reliables entre eux. */
	public static final Map<DyeColor, RegistryObject<net.malisis.doors.block.CurtainPanelBlock>> CURTAIN_PANELS = new LinkedHashMap<>();
	public static final List<RegistryObject<MTrapDoorBlock>> TRAPDOORS = new ArrayList<>();
	public static final List<RegistryObject<MFenceGateBlock>> FENCE_GATES = new ArrayList<>();
	public static final Map<BigDoorBlock.Type, RegistryObject<BigDoorBlock>> BIG_DOORS = new EnumMap<>(BigDoorBlock.Type.class);

	public static final RegistryObject<MDoorBlock> WOOD_SLIDING_DOOR, IRON_SLIDING_DOOR, JAIL_DOOR, LABORATORY_DOOR, FACTORY_DOOR, SHOJI_DOOR;
	public static final RegistryObject<MDoorBlock> SALOON_DOOR, VERTICAL_HATCH, CUSTOM_DOOR;
	public static final RegistryObject<MDoorBlock> ENTRANCE_DOOR, INTERIOR_DOOR, GLASS_DOOR, METAL_DOOR, CHALET_DOOR;
	public static final RegistryObject<MDoorBlock> AUTOMATIC_DOOR, SECURITY_DOOR, SERVICE_DOOR, FIRE_DOOR;
	public static final RegistryObject<MTrapDoorBlock> SLIDING_TRAPDOOR;
	public static final RegistryObject<MFenceGateBlock> CAMO_FENCE_GATE;
	public static final RegistryObject<GarageDoorBlock> GARAGE_DOOR;
	public static final Map<GarageDoorBlock.Style, RegistryObject<GarageDoorBlock>> GARAGE_DOORS = new EnumMap<>(GarageDoorBlock.Style.class);
	public static final RegistryObject<RustyHatchBlock> RUSTY_HATCH;
	public static final RegistryObject<RustyLadderBlock> RUSTY_LADDER;
	public static final RegistryObject<HitechDoorBlock> HITECH_DOOR;
	public static final RegistryObject<ForcefieldBlock> FORCEFIELD;
	public static final RegistryObject<PartBlock> MULTIBLOCK_PART;
	public static final RegistryObject<DoorFactoryBlock> DOOR_FACTORY;
	public static final RegistryObject<DoorbellBlock> DOORBELL;

	private static BlockBehaviour.Properties doorProps(MapColor color, float hardness, SoundType sound)
	{
		return BlockBehaviour.Properties.of().mapColor(color).strength(hardness).sound(sound).noOcclusion().dynamicShape()
				.pushReaction(PushReaction.DESTROY);
	}

	private static BlockBehaviour.Properties wood(float hardness)
	{
		return doorProps(MapColor.WOOD, hardness, SoundType.WOOD).instrument(NoteBlockInstrument.BASS).ignitedByLava();
	}

	private static BlockBehaviour.Properties metal(float hardness)
	{
		return doorProps(MapColor.METAL, hardness, SoundType.METAL).requiresCorrectToolForDrops();
	}

	private static RegistryObject<MDoorBlock> door(String name, BlockBehaviour.Properties props, BlockSetType type, DoorDescriptor desc,
			Supplier<? extends Item> drop)
	{
		RegistryObject<MDoorBlock> ro = BLOCKS.register(name, () -> new MDoorBlock(props, type, desc, drop));
		DOORS.add(ro);
		return ro;
	}

	private static RegistryObject<MDoorBlock> modDoor(String name, BlockBehaviour.Properties props, BlockSetType type, DoorDescriptor desc)
	{
		return door(name, props, type, desc, null);
	}

	private static ResourceLocation mc(String path)
	{
		return new ResourceLocation("minecraft", path);
	}

	static
	{
		//vanilla replacements
		for (Wood w : Wood.values())
		{
			DoorDescriptor d = new DoorDescriptor().sound(w.doorSound)
					.model(w.name + "_door");
			WOOD_DOORS.put(w, door(w.name + "_door", BlockBehaviour.Properties.copy(w.door).dynamicShape(), w.setType, d, () -> w.door.asItem()));

			DoorDescriptor t = new DoorDescriptor().movement("trap_door").sound(w.trapdoorSound)
					.textures(mc("block/" + w.name + "_trapdoor"), null, null);
			RegistryObject<MTrapDoorBlock> trap = BLOCKS.register(w.name + "_trapdoor",
					() -> new MTrapDoorBlock(BlockBehaviour.Properties.copy(w.trapdoor).dynamicShape(), w.setType, t, () -> w.trapdoor.asItem()));
			WOOD_TRAPDOORS.put(w, trap);
			TRAPDOORS.add(trap);

			RegistryObject<MFenceGateBlock> gate = BLOCKS.register(w.name + "_fence_gate",
					() -> new MFenceGateBlock(BlockBehaviour.Properties.copy(w.fenceGate).dynamicShape(), w.woodType, mc("block/" + w.name + "_planks"),
							false, w.fenceGateSound, () -> w.fenceGate.asItem()));
			WOOD_FENCE_GATES.put(w, gate);
			FENCE_GATES.add(gate);
		}

		IRON_DOOR = door("iron_door", BlockBehaviour.Properties.copy(Blocks.IRON_DOOR).dynamicShape(), BlockSetType.IRON,
				new DoorDescriptor().sound("iron_door").redstone(RedstoneBehavior.REDSTONE_ONLY)
						.model("iron_door"),
				() -> Blocks.IRON_DOOR.asItem());
		IRON_TRAPDOOR = BLOCKS.register("iron_trapdoor",
				() -> new MTrapDoorBlock(BlockBehaviour.Properties.copy(Blocks.IRON_TRAPDOOR).dynamicShape(), BlockSetType.IRON,
						new DoorDescriptor().movement("trap_door").sound("iron_trapdoor").redstone(RedstoneBehavior.REDSTONE_ONLY)
								.textures(mc("block/iron_trapdoor"), null, null),
						() -> Blocks.IRON_TRAPDOOR.asItem()));
		TRAPDOORS.add(IRON_TRAPDOOR);

		//MalisisDoors doors
		WOOD_SLIDING_DOOR = modDoor("wood_sliding_door", wood(2), BlockSetType.OAK,
				new DoorDescriptor().movement("sliding_door").sound("glass_door").model("wood_sliding_door"));
		IRON_SLIDING_DOOR = modDoor("iron_sliding_door", metal(3), BlockSetType.IRON, new DoorDescriptor().movement("sliding_door")
				.sound("glass_door").redstone(RedstoneBehavior.REDSTONE_ONLY).model("iron_sliding_door"));
		JAIL_DOOR = modDoor("jail_door", metal(5), BlockSetType.IRON, new DoorDescriptor().movement("sliding_door").sound("jail_door")
				.redstone(RedstoneBehavior.REDSTONE_ONLY).openingTime(12).model("jail_door"));
		LABORATORY_DOOR = modDoor("laboratory_door", metal(4), BlockSetType.IRON,
				new DoorDescriptor().movement("sliding_up_door").sound("pneumatic_door").openingTime(12).doubleDoor(false).model("laboratory_door"));
		FACTORY_DOOR = modDoor("factory_door", metal(4), BlockSetType.IRON,
				new DoorDescriptor().movement("sliding_split_door").sound("pneumatic_door").openingTime(12).model("factory_door"));
		SHOJI_DOOR = modDoor("shoji_door", doorProps(MapColor.WOOD, 1, SoundType.WOOL).ignitedByLava(), BlockSetType.OAK,
				new DoorDescriptor().movement("sliding_door").sound("shoji_door").openingTime(20).model("shoji_door"));

		//La Papeterie : portes réalistes en 3D (tools/gen_realistic_doors.js)
		ENTRANCE_DOOR = modDoor("entrance_door", wood(3.5F), BlockSetType.OAK,
				new DoorDescriptor().sound("vanilla_door").openingTime(9).model("entrance_door"));
		INTERIOR_DOOR = modDoor("interior_door", doorProps(MapColor.SNOW, 2.5F, SoundType.WOOD).instrument(NoteBlockInstrument.BASS).ignitedByLava(),
				BlockSetType.OAK, new DoorDescriptor().sound("vanilla_door").openingTime(8).model("interior_door"));
		GLASS_DOOR = modDoor("glass_door", metal(3), BlockSetType.IRON,
				new DoorDescriptor().sound("iron_door").openingTime(9).model("glass_door"));
		METAL_DOOR = modDoor("metal_door", metal(5), BlockSetType.IRON,
				new DoorDescriptor().sound("iron_door").openingTime(10).model("metal_door"));
		CHALET_DOOR = modDoor("chalet_door", wood(3), BlockSetType.SPRUCE,
				new DoorDescriptor().sound("vanilla_door").openingTime(10).model("chalet_door"));
		AUTOMATIC_DOOR = modDoor("automatic_door", metal(3), BlockSetType.IRON, new DoorDescriptor().movement("sliding_door").sound("glass_door")
				.openingTime(8).model("automatic_door").translucent().proximity().autoClose(40));
		SECURITY_DOOR = modDoor("security_door", metal(25), BlockSetType.IRON, new DoorDescriptor().movement("vault_door").sound("pneumatic_door")
				.openingTime(20).model("security_door"));
		SERVICE_DOOR = modDoor("service_door", metal(4), BlockSetType.IRON,
				new DoorDescriptor().sound("iron_door").openingTime(9).model("service_door").translucent().autoClose(60));
		FIRE_DOOR = modDoor("fire_door", metal(5), BlockSetType.IRON,
				new DoorDescriptor().sound("iron_door").openingTime(10).model("fire_door").autoClose(60));

		for (DyeColor color : DyeColor.values())
		{
			DoorDescriptor d = new DoorDescriptor().movement("curtain").sound("silent_door").openingTime(6)
					.model("curtain", "block/curtain_3d/" + color.getName());
			CURTAINS.put(color, modDoor("curtain_" + color.getName(), doorProps(color.getMapColor(), 2, SoundType.WOOL).ignitedByLava(),
					BlockSetType.OAK, d));
			CURTAIN_PANELS.put(color, BLOCKS.register("curtain_panel_" + color.getName(), () -> new net.malisis.doors.block.CurtainPanelBlock(
					BlockBehaviour.Properties.of().mapColor(color.getMapColor()).strength(0.5F).sound(SoundType.WOOL).noCollission().noOcclusion()
							.ignitedByLava().pushReaction(PushReaction.DESTROY))));
		}

		SALOON_DOOR = BLOCKS.register("saloon_door", () -> new SaloonDoorBlock(wood(2.5F),
				new DoorDescriptor().movement("saloon_door").sound("silent_door").openingTime(40).textures(
						MalisisDoors.rl("block/saloon_door"), MalisisDoors.rl("block/saloon_door"), null),
				null));
		DOORS.add(SALOON_DOOR);
		VERTICAL_HATCH = modDoor("vertical_hatch", metal(3.5F), BlockSetType.IRON,
				new DoorDescriptor().movement("vertical_hatch").sound("rusty_hatch").openingTime(60).doubleDoor(false)
						.textures(MalisisDoors.rl("block/vertical_hatch"), MalisisDoors.rl("block/vertical_hatch"), null));
		CUSTOM_DOOR = BLOCKS.register("custom_door", () -> new CustomDoorBlock(wood(3), new DoorDescriptor().translucent(), null));
		DOORS.add(CUSTOM_DOOR);

		SLIDING_TRAPDOOR = BLOCKS.register("sliding_trapdoor",
				() -> new MTrapDoorBlock(metal(4), BlockSetType.IRON, new DoorDescriptor().movement("sliding_trapdoor").sound("pneumatic_door")
						.openingTime(12).textures(MalisisDoors.rl("block/sliding_trapdoor"), null, null), null));
		TRAPDOORS.add(SLIDING_TRAPDOOR);

		CAMO_FENCE_GATE = BLOCKS.register("camo_fence_gate", () -> new MFenceGateBlock(
				BlockBehaviour.Properties.copy(Blocks.OAK_FENCE_GATE).dynamicShape(), WoodType.OAK, MalisisDoors.rl("block/camo_fencegate"), true,
				"fence_gate", null));
		FENCE_GATES.add(CAMO_FENCE_GATE);

		for (GarageDoorBlock.Style style : GarageDoorBlock.Style.values())
		{
			BlockBehaviour.Properties p = style == GarageDoorBlock.Style.WOOD ? wood(2) : metal(3);
			GARAGE_DOORS.put(style, BLOCKS.register(style.id, () -> new GarageDoorBlock(p.pushReaction(PushReaction.BLOCK), style)));
		}
		GARAGE_DOOR = GARAGE_DOORS.get(GarageDoorBlock.Style.SECTIONAL);

		for (BigDoorBlock.Type type : BigDoorBlock.Type.values())
		{
			BlockBehaviour.Properties p = type.is3x3() ? (type.metal ? metal(5) : wood(4)) : doorProps(MapColor.WOOD, 5, SoundType.STONE);
			BIG_DOORS.put(type, BLOCKS.register(type.name,
					() -> new BigDoorBlock(p.explosionResistance(10).pushReaction(PushReaction.BLOCK), type)));
		}

		RUSTY_HATCH = BLOCKS.register("rusty_hatch",
				() -> new RustyHatchBlock(metal(3).explosionResistance(10000).pushReaction(PushReaction.BLOCK)));
		RUSTY_LADDER = BLOCKS.register("rusty_ladder", () -> new RustyLadderBlock(
				BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2).sound(SoundType.LADDER).noOcclusion().pushReaction(PushReaction.DESTROY)));
		HITECH_DOOR = BLOCKS.register("hitech_door", () -> new HitechDoorBlock(metal(4).pushReaction(PushReaction.BLOCK)));
		FORCEFIELD = BLOCKS.register("forcefield", () -> new ForcefieldBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
				.strength(-1, 3600000).sound(SoundType.ANVIL).noOcclusion().dynamicShape().noLootTable().pushReaction(PushReaction.BLOCK)
				.lightLevel(s -> 7)));
		MULTIBLOCK_PART = BLOCKS.register("multiblock_part", () -> new PartBlock(BlockBehaviour.Properties.of().strength(2).noOcclusion()
				.dynamicShape().noLootTable().pushReaction(PushReaction.BLOCK)));
		DOOR_FACTORY = BLOCKS.register("door_factory",
				() -> new DoorFactoryBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3).sound(SoundType.METAL)));
		DOORBELL = BLOCKS.register("doorbell", () -> new DoorbellBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.5F)
				.sound(SoundType.METAL).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
	}

	private MDBlocks()
	{}
}
