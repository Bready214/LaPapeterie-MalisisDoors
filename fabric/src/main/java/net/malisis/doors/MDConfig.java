package net.malisis.doors;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Fabric : simple fichier config/malisisdoors.properties à la place de ForgeConfigSpec. */
public final class MDConfig
{
	public record BooleanValue(boolean value)
	{
		public boolean get()
		{
			return value;
		}
	}

	public static final BooleanValue MODIFY_VANILLA_DOORS;

	static
	{
		Path file = Plat.config().resolve("malisisdoors.properties");
		Properties p = new Properties();
		p.setProperty("modifyVanillaDoors", "true");
		try
		{
			if (Files.exists(file))
				try (Reader r = Files.newBufferedReader(file)) { p.load(r); }
			else
				try (Writer w = Files.newBufferedWriter(file)) { p.store(w, "Enables the animations for vanilla doors, trapdoors and fence gates."); }
		}
		catch (IOException e)
		{
			MalisisDoors.LOGGER.warn("Config malisisdoors illisible", e);
		}
		MODIFY_VANILLA_DOORS = new BooleanValue(Boolean.parseBoolean(p.getProperty("modifyVanillaDoors", "true").trim()));
	}

	private MDConfig()
	{}
}
