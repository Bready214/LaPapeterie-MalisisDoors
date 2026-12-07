package net.malisis.doors;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.movement.Movements;
import net.malisis.doors.sound.IDoorSound;
import net.malisis.doors.registry.MDSounds;
import net.minecraft.sounds.SoundEvents;

/**
 * Registry of door movements and door sounds (ids are the same as MalisisDoors 1.12 so NBT stays compatible).
 */
public final class DoorRegistry
{
	private static final Map<String, IDoorMovement> MOVEMENTS = new LinkedHashMap<>();
	private static final Map<String, IDoorSound> SOUNDS = new LinkedHashMap<>();

	static
	{
		registerMovement("rotating_door", new Movements.RotatingDoor());
		registerMovement("sliding_door", new Movements.SlidingDoor());
		registerMovement("sliding_up_door", new Movements.SlidingUpDoor());
		registerMovement("sliding_split_door", new Movements.SlidingSplitDoor());
		registerMovement("vault_door", new Movements.VaultDoor());
		registerMovement("trap_door", new Movements.TrapDoor());
		registerMovement("fence_gate", new Movements.FenceGate());
		registerMovement("rotating_split_door", new Movements.RotatingSplit());
		registerMovement("sliding_4ways", new Movements.Sliding4Ways());
		registerMovement("rotating_4ways", new Movements.Rotating4Ways());
		registerMovement("rotate_around", new Movements.RotateAround());
		registerMovement("rotate_slide", new Movements.RotateAndSlide());
		registerMovement("rotate_place", new Movements.RotateAndPlace());
		registerMovement("rusty_hatch", new Movements.RustyHatch());
		registerMovement("curtain", new Movements.Curtain());
		registerMovement("carriageDoor", new Movements.CarriageDoor());
		registerMovement("vanishing_door", new Movements.Vanishing());
		registerMovement("spinning_door", new Movements.Spinning());
		registerMovement("spinning_around_door", new Movements.SpinningAround());
		registerMovement("double_slide_left", new Movements.DoubleSlide(false));
		registerMovement("double_slide_right", new Movements.DoubleSlide(true));
		registerMovement("double_rotate_left", new Movements.DoubleRotate(false));
		registerMovement("double_rotate_right", new Movements.DoubleRotate(true));
		registerMovement("sliding_trapdoor", new Movements.SlidingTrapDoor());
		registerMovement("saloon_door", new Movements.SaloonDoor());
		registerMovement("vertical_hatch", new Movements.VerticalHatch());
		registerMovement("door3x3", new Movements.Door3x3());

		registerSound("silent_door", state -> null);
		registerSound("vanilla_door", IDoorSound.openClosed(() -> SoundEvents.WOODEN_DOOR_OPEN, () -> SoundEvents.WOODEN_DOOR_CLOSE));
		registerSound("iron_door", IDoorSound.openClosed(() -> SoundEvents.IRON_DOOR_OPEN, () -> SoundEvents.IRON_DOOR_CLOSE));
		registerSound("wooden_trapdoor", IDoorSound.openClosed(() -> SoundEvents.WOODEN_TRAPDOOR_OPEN, () -> SoundEvents.WOODEN_TRAPDOOR_CLOSE));
		registerSound("iron_trapdoor", IDoorSound.openClosed(() -> SoundEvents.IRON_TRAPDOOR_OPEN, () -> SoundEvents.IRON_TRAPDOOR_CLOSE));
		registerSound("glass_door", IDoorSound.openingClosing(MDSounds.SLIDING_DOOR, MDSounds.SLIDING_DOOR));
		registerSound("jail_door", IDoorSound.openingClosing(MDSounds.JAIL_DOOR, MDSounds.JAIL_DOOR));
		registerSound("pneumatic_door", IDoorSound.openingClosing(MDSounds.SPACE_DOOR_OPEN, MDSounds.SPACE_DOOR_CLOSE));
		registerSound("shoji_door", IDoorSound.openingClosing(MDSounds.SHOJI_DOOR, MDSounds.SHOJI_DOOR));
		registerSound("rusty_hatch", IDoorSound.openingClosing(MDSounds.RUSTY_HATCH_OPEN, MDSounds.RUSTY_HATCH_CLOSE));
		registerSound("carriage_door", IDoorSound.threeStates(MDSounds.CARRIAGE_OPENING, MDSounds.CARRIAGE_CLOSING, MDSounds.CARRIAGE_CLOSED));
		registerSound("fence_gate", IDoorSound.openClosed(() -> SoundEvents.FENCE_GATE_OPEN, () -> SoundEvents.FENCE_GATE_CLOSE));
		registerSound("rustyDoor", IDoorSound.threeStates(MDSounds.RUSTY_DOOR_OPENING, MDSounds.RUSTY_DOOR_CLOSING, MDSounds.RUSTY_DOOR_CLOSED));
		//1.20 wood types
		registerSound("cherry_door", IDoorSound.openClosed(() -> SoundEvents.CHERRY_WOOD_DOOR_OPEN, () -> SoundEvents.CHERRY_WOOD_DOOR_CLOSE));
		registerSound("bamboo_door", IDoorSound.openClosed(() -> SoundEvents.BAMBOO_WOOD_DOOR_OPEN, () -> SoundEvents.BAMBOO_WOOD_DOOR_CLOSE));
		registerSound("nether_wood_door", IDoorSound.openClosed(() -> SoundEvents.NETHER_WOOD_DOOR_OPEN, () -> SoundEvents.NETHER_WOOD_DOOR_CLOSE));
		registerSound("cherry_trapdoor",
				IDoorSound.openClosed(() -> SoundEvents.CHERRY_WOOD_TRAPDOOR_OPEN, () -> SoundEvents.CHERRY_WOOD_TRAPDOOR_CLOSE));
		registerSound("bamboo_trapdoor",
				IDoorSound.openClosed(() -> SoundEvents.BAMBOO_WOOD_TRAPDOOR_OPEN, () -> SoundEvents.BAMBOO_WOOD_TRAPDOOR_CLOSE));
		registerSound("nether_wood_trapdoor",
				IDoorSound.openClosed(() -> SoundEvents.NETHER_WOOD_TRAPDOOR_OPEN, () -> SoundEvents.NETHER_WOOD_TRAPDOOR_CLOSE));
		registerSound("cherry_fence_gate",
				IDoorSound.openClosed(() -> SoundEvents.CHERRY_WOOD_FENCE_GATE_OPEN, () -> SoundEvents.CHERRY_WOOD_FENCE_GATE_CLOSE));
		registerSound("bamboo_fence_gate",
				IDoorSound.openClosed(() -> SoundEvents.BAMBOO_WOOD_FENCE_GATE_OPEN, () -> SoundEvents.BAMBOO_WOOD_FENCE_GATE_CLOSE));
		registerSound("nether_wood_fence_gate",
				IDoorSound.openClosed(() -> SoundEvents.NETHER_WOOD_FENCE_GATE_OPEN, () -> SoundEvents.NETHER_WOOD_FENCE_GATE_CLOSE));
	}

	private DoorRegistry()
	{}

	public static void registerMovement(String id, IDoorMovement movement)
	{
		if (MOVEMENTS.containsKey(id))
			throw new IllegalArgumentException("Door movement " + id + " already registered");
		MOVEMENTS.put(id, movement);
	}

	public static void registerSound(String id, IDoorSound sound)
	{
		if (SOUNDS.containsKey(id))
			throw new IllegalArgumentException("Door sound " + id + " already registered");
		SOUNDS.put(id, sound);
	}

	public static IDoorMovement getMovement(String id)
	{
		return MOVEMENTS.get(id);
	}

	public static IDoorSound getSound(String id)
	{
		return SOUNDS.get(id);
	}

	public static String getId(IDoorMovement movement)
	{
		for (Entry<String, IDoorMovement> e : MOVEMENTS.entrySet())
			if (e.getValue() == movement)
				return e.getKey();
		return "rotating_door";
	}

	public static String getId(IDoorSound sound)
	{
		for (Entry<String, IDoorSound> e : SOUNDS.entrySet())
			if (e.getValue() == sound)
				return e.getKey();
		return "silent_door";
	}

	/** Movements available in the Door Factory. */
	public static List<String> listMovements()
	{
		return MOVEMENTS.entrySet().stream().filter(e -> !e.getValue().isSpecial()).map(Entry::getKey).collect(Collectors.toList());
	}

	/** Sounds available in the Door Factory. */
	public static List<String> listSounds()
	{
		return SOUNDS.keySet().stream().filter(s -> !s.equals("rusty_hatch")).collect(Collectors.toList());
	}
}
