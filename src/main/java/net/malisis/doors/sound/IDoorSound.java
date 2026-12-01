package net.malisis.doors.sound;

import java.util.function.Supplier;

import net.malisis.doors.DoorState;
import net.minecraft.sounds.SoundEvent;

/**
 * Sound played by a door when its state changes (port of IDoorSound).
 */
@FunctionalInterface
public interface IDoorSound
{
	SoundEvent getSound(DoorState state);

	/** Sound on OPENING and on CLOSED (vanilla style). */
	static IDoorSound openClosed(Supplier<SoundEvent> open, Supplier<SoundEvent> close)
	{
		return state -> state == DoorState.OPENING ? open.get() : state == DoorState.CLOSED ? close.get() : null;
	}

	/** Sound on OPENING and on CLOSING. */
	static IDoorSound openingClosing(Supplier<SoundEvent> open, Supplier<SoundEvent> close)
	{
		return state -> state == DoorState.OPENING ? open.get() : state == DoorState.CLOSING ? close.get() : null;
	}

	/** Sound on OPENING, CLOSING and CLOSED. */
	static IDoorSound threeStates(Supplier<SoundEvent> opening, Supplier<SoundEvent> closing, Supplier<SoundEvent> closed)
	{
		return state -> switch (state)
		{
			case OPENING -> opening.get();
			case CLOSING -> closing.get();
			case CLOSED -> closed.get();
			default -> null;
		};
	}
}
