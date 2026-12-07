package net.malisis.doors.anim;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A named piece of a model. Accumulates transformations in a matrix expressed around the block center
 * (same convention as MalisisCore's Shape: ops are post-multiplied, so the first op is the outermost).
 */
public class Part implements Transformable
{
	public final String name;
	public final Matrix4f matrix = new Matrix4f();
	public int alpha = 255;
	public boolean hidden = false;

	public Part(String name)
	{
		this.name = name;
	}

	public void reset()
	{
		matrix.identity();
		alpha = 255;
		hidden = false;
	}

	@Override
	public void translate(float x, float y, float z)
	{
		matrix.translate(x, y, z);
	}

	@Override
	public void rotate(float angle, float ax, float ay, float az, float ox, float oy, float oz)
	{
		if (angle == 0)
			return;
		Vector3f axis = new Vector3f(ax, ay, az);
		if (axis.lengthSquared() == 0)
			return;
		axis.normalize();
		matrix.translate(ox, oy, oz);
		matrix.rotate((float) Math.toRadians(angle), axis);
		matrix.translate(-ox, -oy, -oz);
	}

	@Override
	public void scale(float x, float y, float z, float ox, float oy, float oz)
	{
		matrix.translate(ox, oy, oz);
		matrix.scale(Math.max(x, 1.0E-4F), Math.max(y, 1.0E-4F), Math.max(z, 1.0E-4F));
		matrix.translate(-ox, -oy, -oz);
	}

	@Override
	public void setAlpha(int alpha)
	{
		this.alpha = Math.max(0, Math.min(255, alpha));
	}
}
