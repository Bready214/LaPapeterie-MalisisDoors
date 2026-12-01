package net.malisis.doors.movement;

import net.malisis.doors.anim.Animation;
import net.malisis.doors.anim.Model;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * How a door moves : bounding boxes when opened/closed, and the animations for the renderer.
 * Bounding boxes are expressed for a door facing SOUTH, and use MalisisCore's conventions.
 */
public interface IDoorMovement
{
	float DOOR_WIDTH = 0.1875F;

	AABB getOpenBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection);

	default AABB getClosedBoundingBox(DoorBlockEntity te, boolean topBlock, boolean selection)
	{
		return getFullBoundingBox(topBlock, selection);
	}

	Animation[] getAnimations(DoorBlockEntity te, Model model);

	/** Special movements can't be selected in the Door Factory. */
	default boolean isSpecial()
	{
		return false;
	}

	static AABB getFullBoundingBox(boolean topBlock, boolean selection)
	{
		return new AABB(0, topBlock && selection ? -1 : 0, 0, 1, !topBlock && selection ? 2 : 1, DOOR_WIDTH);
	}

	static AABB getHalfBoundingBox()
	{
		return new AABB(0, 0, 0, 1, 1, DOOR_WIDTH);
	}
}
