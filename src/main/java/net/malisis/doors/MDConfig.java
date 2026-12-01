package net.malisis.doors;

import net.minecraftforge.common.ForgeConfigSpec;

public final class MDConfig
{
	public static final ForgeConfigSpec SPEC;
	public static final ForgeConfigSpec.BooleanValue MODIFY_VANILLA_DOORS;

	static
	{
		ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
		MODIFY_VANILLA_DOORS = b.comment("Enables the animations for vanilla doors, trapdoors and fence gates.",
				"Placed vanilla blocks are swapped with animated copies that still drop the vanilla items.")
				.define("modifyVanillaDoors", true);
		SPEC = b.build();
	}

	private MDConfig()
	{}
}
