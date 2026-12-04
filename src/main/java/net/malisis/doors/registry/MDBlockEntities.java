package net.malisis.doors.registry;

import java.util.function.Supplier;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.block.SaloonDoorBlock;
import net.malisis.doors.blockentity.BigDoorBlockEntity;
import net.malisis.doors.blockentity.CustomDoorBlockEntity;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.blockentity.DoorFactoryBlockEntity;
import net.malisis.doors.blockentity.FenceGateBlockEntity;
import net.malisis.doors.blockentity.ForcefieldBlockEntity;
import net.malisis.doors.blockentity.GarageDoorBlockEntity;
import net.malisis.doors.blockentity.HitechDoorBlockEntity;
import net.malisis.doors.blockentity.PartBlockEntity;
import net.malisis.doors.blockentity.RustyHatchBlockEntity;
import net.malisis.doors.blockentity.SaloonDoorBlockEntity;
import net.malisis.doors.blockentity.SimpleRenderBlockEntity;
import net.malisis.doors.blockentity.TrapDoorBlockEntity;
import net.malisis.doors.block.CustomDoorBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@SuppressWarnings("DataFlowIssue")
public final class MDBlockEntities
{
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,
			MalisisDoors.MODID);

	public static final RegistryObject<BlockEntityType<DoorBlockEntity>> DOOR = BLOCK_ENTITIES.register("door",
			() -> BlockEntityType.Builder.of(DoorBlockEntity::new, MDBlocks.DOORS.stream()
					.map(Supplier::get)
					.filter(b -> !(b instanceof SaloonDoorBlock) && !(b instanceof CustomDoorBlock))
					.toArray(Block[]::new)).build(null));
	public static final RegistryObject<BlockEntityType<SaloonDoorBlockEntity>> SALOON_DOOR = BLOCK_ENTITIES.register("saloon_door",
			() -> BlockEntityType.Builder.of(SaloonDoorBlockEntity::new, MDBlocks.SALOON_DOOR.get()).build(null));
	public static final RegistryObject<BlockEntityType<CustomDoorBlockEntity>> CUSTOM_DOOR = BLOCK_ENTITIES.register("custom_door",
			() -> BlockEntityType.Builder.of(CustomDoorBlockEntity::new, MDBlocks.CUSTOM_DOOR.get()).build(null));
	public static final RegistryObject<BlockEntityType<TrapDoorBlockEntity>> TRAPDOOR = BLOCK_ENTITIES.register("trapdoor",
			() -> BlockEntityType.Builder.of(TrapDoorBlockEntity::new, MDBlocks.TRAPDOORS.stream().map(Supplier::get).toArray(Block[]::new))
					.build(null));
	public static final RegistryObject<BlockEntityType<FenceGateBlockEntity>> FENCE_GATE = BLOCK_ENTITIES.register("fence_gate",
			() -> BlockEntityType.Builder.of(FenceGateBlockEntity::new, MDBlocks.FENCE_GATES.stream().map(Supplier::get).toArray(Block[]::new))
					.build(null));
	public static final RegistryObject<BlockEntityType<GarageDoorBlockEntity>> GARAGE_DOOR = BLOCK_ENTITIES.register("garage_door",
			() -> BlockEntityType.Builder.of(GarageDoorBlockEntity::new,
					MDBlocks.GARAGE_DOORS.values().stream().map(Supplier::get).toArray(Block[]::new)).build(null));
	public static final RegistryObject<BlockEntityType<BigDoorBlockEntity>> BIG_DOOR = BLOCK_ENTITIES.register("big_door",
			() -> BlockEntityType.Builder.of(BigDoorBlockEntity::new, MDBlocks.BIG_DOORS.values().stream().map(Supplier::get).toArray(Block[]::new))
					.build(null));
	public static final RegistryObject<BlockEntityType<RustyHatchBlockEntity>> RUSTY_HATCH = BLOCK_ENTITIES.register("rusty_hatch",
			() -> BlockEntityType.Builder.of(RustyHatchBlockEntity::new, MDBlocks.RUSTY_HATCH.get()).build(null));
	public static final RegistryObject<BlockEntityType<SimpleRenderBlockEntity>> RUSTY_LADDER = BLOCK_ENTITIES.register("rusty_ladder",
			() -> BlockEntityType.Builder.of(SimpleRenderBlockEntity::new, MDBlocks.RUSTY_LADDER.get()).build(null));
	public static final RegistryObject<BlockEntityType<HitechDoorBlockEntity>> HITECH_DOOR = BLOCK_ENTITIES.register("hitech_door",
			() -> BlockEntityType.Builder.of(HitechDoorBlockEntity::new, MDBlocks.HITECH_DOOR.get()).build(null));
	public static final RegistryObject<BlockEntityType<ForcefieldBlockEntity>> FORCEFIELD = BLOCK_ENTITIES.register("forcefield",
			() -> BlockEntityType.Builder.of(ForcefieldBlockEntity::new, MDBlocks.FORCEFIELD.get()).build(null));
	public static final RegistryObject<BlockEntityType<PartBlockEntity>> PART = BLOCK_ENTITIES.register("multiblock_part",
			() -> BlockEntityType.Builder.of(PartBlockEntity::new, MDBlocks.MULTIBLOCK_PART.get()).build(null));
	public static final RegistryObject<BlockEntityType<DoorFactoryBlockEntity>> DOOR_FACTORY = BLOCK_ENTITIES.register("door_factory",
			() -> BlockEntityType.Builder.of(DoorFactoryBlockEntity::new, MDBlocks.DOOR_FACTORY.get()).build(null));

	private MDBlockEntities()
	{}
}
