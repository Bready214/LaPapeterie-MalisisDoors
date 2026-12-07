package net.malisis.doors.registry;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Vanilla wood types that get an animated door, trapdoor and fence gate. */
public enum Wood
{
	OAK("oak", BlockSetType.OAK, WoodType.OAK, Blocks.OAK_DOOR, Blocks.OAK_TRAPDOOR, Blocks.OAK_FENCE_GATE, "vanilla_door", "wooden_trapdoor", "fence_gate"),
	SPRUCE("spruce", BlockSetType.SPRUCE, WoodType.SPRUCE, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_FENCE_GATE, "vanilla_door", "wooden_trapdoor", "fence_gate"),
	BIRCH("birch", BlockSetType.BIRCH, WoodType.BIRCH, Blocks.BIRCH_DOOR, Blocks.BIRCH_TRAPDOOR, Blocks.BIRCH_FENCE_GATE, "vanilla_door", "wooden_trapdoor", "fence_gate"),
	JUNGLE("jungle", BlockSetType.JUNGLE, WoodType.JUNGLE, Blocks.JUNGLE_DOOR, Blocks.JUNGLE_TRAPDOOR, Blocks.JUNGLE_FENCE_GATE, "vanilla_door", "wooden_trapdoor", "fence_gate"),
	ACACIA("acacia", BlockSetType.ACACIA, WoodType.ACACIA, Blocks.ACACIA_DOOR, Blocks.ACACIA_TRAPDOOR, Blocks.ACACIA_FENCE_GATE, "vanilla_door", "wooden_trapdoor", "fence_gate"),
	DARK_OAK("dark_oak", BlockSetType.DARK_OAK, WoodType.DARK_OAK, Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_FENCE_GATE, "vanilla_door", "wooden_trapdoor", "fence_gate"),
	MANGROVE("mangrove", BlockSetType.MANGROVE, WoodType.MANGROVE, Blocks.MANGROVE_DOOR, Blocks.MANGROVE_TRAPDOOR, Blocks.MANGROVE_FENCE_GATE, "vanilla_door", "wooden_trapdoor", "fence_gate"),
	CHERRY("cherry", BlockSetType.CHERRY, WoodType.CHERRY, Blocks.CHERRY_DOOR, Blocks.CHERRY_TRAPDOOR, Blocks.CHERRY_FENCE_GATE, "cherry_door", "cherry_trapdoor", "cherry_fence_gate"),
	BAMBOO("bamboo", BlockSetType.BAMBOO, WoodType.BAMBOO, Blocks.BAMBOO_DOOR, Blocks.BAMBOO_TRAPDOOR, Blocks.BAMBOO_FENCE_GATE, "bamboo_door", "bamboo_trapdoor", "bamboo_fence_gate"),
	CRIMSON("crimson", BlockSetType.CRIMSON, WoodType.CRIMSON, Blocks.CRIMSON_DOOR, Blocks.CRIMSON_TRAPDOOR, Blocks.CRIMSON_FENCE_GATE, "nether_wood_door", "nether_wood_trapdoor", "nether_wood_fence_gate"),
	WARPED("warped", BlockSetType.WARPED, WoodType.WARPED, Blocks.WARPED_DOOR, Blocks.WARPED_TRAPDOOR, Blocks.WARPED_FENCE_GATE, "nether_wood_door", "nether_wood_trapdoor", "nether_wood_fence_gate");

	public final String name;
	public final BlockSetType setType;
	public final WoodType woodType;
	public final Block door, trapdoor, fenceGate;
	public final String doorSound, trapdoorSound, fenceGateSound;

	Wood(String name, BlockSetType setType, WoodType woodType, Block door, Block trapdoor, Block fenceGate, String doorSound, String trapdoorSound,
			String fenceGateSound)
	{
		this.name = name;
		this.setType = setType;
		this.woodType = woodType;
		this.door = door;
		this.trapdoor = trapdoor;
		this.fenceGate = fenceGate;
		this.doorSound = doorSound;
		this.trapdoorSound = trapdoorSound;
		this.fenceGateSound = fenceGateSound;
	}
}
