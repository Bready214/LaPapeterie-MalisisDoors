package net.malisis.doors.block;

import net.malisis.doors.DoorDescriptor;

/** A block that has a default {@link DoorDescriptor}. */
public interface IDescriptorProvider
{
	DoorDescriptor getDescriptor();
}
