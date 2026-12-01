package net.malisis.doors.anim;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A set of named {@link Part parts}. Transforming the model transforms every part.
 */
public class Model implements Transformable
{
	private final Map<String, Part> parts = new LinkedHashMap<>();

	public Model(String... names)
	{
		for (String n : names)
			add(n);
	}

	public Part add(String name)
	{
		return parts.computeIfAbsent(name, Part::new);
	}

	public Part get(String name)
	{
		Part p = parts.get(name);
		return p != null ? p : add(name);
	}

	public Collection<Part> parts()
	{
		return parts.values();
	}

	public void reset()
	{
		parts.values().forEach(Part::reset);
	}

	@Override
	public void translate(float x, float y, float z)
	{
		parts.values().forEach(p -> p.translate(x, y, z));
	}

	@Override
	public void rotate(float angle, float ax, float ay, float az, float ox, float oy, float oz)
	{
		parts.values().forEach(p -> p.rotate(angle, ax, ay, az, ox, oy, oz));
	}

	public void rotate(float angle, float ax, float ay, float az)
	{
		rotate(angle, ax, ay, az, 0, 0, 0);
	}

	@Override
	public void scale(float x, float y, float z, float ox, float oy, float oz)
	{
		parts.values().forEach(p -> p.scale(x, y, z, ox, oy, oz));
	}

	@Override
	public void setAlpha(int alpha)
	{
		parts.values().forEach(p -> p.setAlpha(alpha));
	}
}
