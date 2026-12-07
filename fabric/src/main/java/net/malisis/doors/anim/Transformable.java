package net.malisis.doors.anim;

/**
 * Something that can be moved by a {@link Transformation} (port of MalisisCore's ITransformable).
 * Coordinates are relative to the block center, like in MalisisCore.
 */
public interface Transformable
{
	void translate(float x, float y, float z);

	void rotate(float angle, float axisX, float axisY, float axisZ, float offsetX, float offsetY, float offsetZ);

	void scale(float x, float y, float z, float offsetX, float offsetY, float offsetZ);

	default void setAlpha(int alpha)
	{}
}
