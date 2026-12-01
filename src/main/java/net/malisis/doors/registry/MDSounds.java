package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MDSounds
{
	public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MalisisDoors.MODID);

	public static final RegistryObject<SoundEvent> SLIDING_DOOR = register("slidingdooro");
	public static final RegistryObject<SoundEvent> JAIL_DOOR = register("jaildoor");
	public static final RegistryObject<SoundEvent> SPACE_DOOR_OPEN = register("space_door_open");
	public static final RegistryObject<SoundEvent> SPACE_DOOR_CLOSE = register("space_door_close");
	public static final RegistryObject<SoundEvent> SHOJI_DOOR = register("shoji_door");
	public static final RegistryObject<SoundEvent> RUSTY_HATCH_OPEN = register("rustyhatch_open");
	public static final RegistryObject<SoundEvent> RUSTY_HATCH_CLOSE = register("rustyhatch_close");
	public static final RegistryObject<SoundEvent> CARRIAGE_OPENING = register("carriage_opening");
	public static final RegistryObject<SoundEvent> CARRIAGE_CLOSING = register("carriage_closing");
	public static final RegistryObject<SoundEvent> CARRIAGE_CLOSED = register("carriage_closed");
	public static final RegistryObject<SoundEvent> RUSTY_DOOR_OPENING = register("rustydoor_opening");
	public static final RegistryObject<SoundEvent> RUSTY_DOOR_CLOSING = register("rustydoor_closing");
	public static final RegistryObject<SoundEvent> RUSTY_DOOR_CLOSED = register("rustydoor_closed");

	private MDSounds()
	{}

	private static RegistryObject<SoundEvent> register(String name)
	{
		return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(MalisisDoors.rl(name)));
	}
}
