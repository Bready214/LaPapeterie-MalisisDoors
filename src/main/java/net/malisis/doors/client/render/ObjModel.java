package net.malisis.doors.client.render;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.joml.Vector3f;

import net.malisis.doors.MalisisDoors;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

/**
 * Minimal Wavefront OBJ loader for the MalisisDoors models (same conventions as MalisisCore's ObjFileImporter : v = 1 - vt.v).
 * Group names are normalized : lowercase, text before the first '_', trailing digits removed ("Handle4_Plane.003" -> "handle").
 */
public final class ObjModel
{
	/** Vertices are {x, y, z, u, v}. */
	public record Face(float[][] vertices, Vector3f normal)
	{}

	public record Group(String name, List<Face> faces)
	{}

	private static final Map<String, ObjModel> CACHE = new HashMap<>();
	private final Map<String, Group> groups = new LinkedHashMap<>();

	public static ObjModel get(String name)
	{
		return CACHE.computeIfAbsent(name, n -> new ObjModel(MalisisDoors.rl("obj/" + n + ".obj")));
	}

	public static void clearCache()
	{
		CACHE.clear();
	}

	public Group group(String name)
	{
		return groups.get(name);
	}

	public Iterable<Group> groups()
	{
		return groups.values();
	}

	public static String normalize(String name)
	{
		String n = name.toLowerCase(Locale.ROOT);
		int i = n.indexOf('_');
		if (i > 0)
			n = n.substring(0, i);
		return n.replaceAll("\\d+$", "");
	}

	private ObjModel(ResourceLocation rl)
	{
		Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(rl);
		if (res.isEmpty())
		{
			MalisisDoors.LOGGER.error("Missing OBJ model {}", rl);
			return;
		}
		List<float[]> pos = new ArrayList<>();
		List<float[]> uvs = new ArrayList<>();
		Group current = null;
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)))
		{
			String line;
			while ((line = reader.readLine()) != null)
			{
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#"))
					continue;
				String[] p = line.split("\\s+");
				switch (p[0])
				{
					case "v" -> pos.add(new float[] { Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3]) });
					case "vt" -> uvs.add(new float[] { Float.parseFloat(p[1]), 1 - Float.parseFloat(p[2]) });
					case "o", "g" -> {
						String n = normalize(p.length > 1 ? p[1] : "default");
						current = groups.computeIfAbsent(n, k -> new Group(k, new ArrayList<>()));
					}
					case "f" -> {
						if (current == null)
							current = groups.computeIfAbsent("default", k -> new Group(k, new ArrayList<>()));
						float[][] verts = new float[p.length - 1][];
						for (int i = 1; i < p.length; i++)
						{
							String[] idx = p[i].split("/");
							float[] v = pos.get(index(idx[0], pos.size()));
							float[] t = idx.length > 1 && !idx[1].isEmpty() ? uvs.get(index(idx[1], uvs.size())) : new float[] { 0, 0 };
							verts[i - 1] = new float[] { v[0], v[1], v[2], t[0], t[1] };
						}
						current.faces().add(new Face(verts, normal(verts)));
					}
					default -> {}
				}
			}
		}
		catch (Exception e)
		{
			MalisisDoors.LOGGER.error("Could not load OBJ model {}", rl, e);
		}
	}

	private static int index(String s, int size)
	{
		int i = Integer.parseInt(s);
		return i > 0 ? i - 1 : size + i;
	}

	private static Vector3f normal(float[][] v)
	{
		Vector3f a = new Vector3f(v[1][0] - v[0][0], v[1][1] - v[0][1], v[1][2] - v[0][2]);
		Vector3f b = new Vector3f(v[2][0] - v[0][0], v[2][1] - v[0][1], v[2][2] - v[0][2]);
		Vector3f n = a.cross(b);
		if (n.lengthSquared() < 1.0E-12)
			return new Vector3f(0, 1, 0);
		return n.normalize();
	}
}
