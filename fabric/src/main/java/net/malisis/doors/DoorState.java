package net.malisis.doors;

public enum DoorState
{
	CLOSED,
	CLOSING,
	OPENED,
	OPENING;

	public boolean isClosingOrClosed()
	{
		return this == CLOSING || this == CLOSED;
	}

	public boolean isMoving()
	{
		return this == CLOSING || this == OPENING;
	}
}
