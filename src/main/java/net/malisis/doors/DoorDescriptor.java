package net.malisis.doors;

import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.sound.IDoorSound;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * Behavior of a door (port of MalisisDoors DoorDescriptor). Serializable in NBT so that doors made or
 * modified in the Door Factory keep their settings.
 */
public class DoorDescriptor
{
	public enum RedstoneBehavior
	{
		STANDARD,
		REDSTONE_ONLY,
		REDSTONE_LOCK,
		HAND_ONLY
	}

	/** Textures : front upper/lower, side strips (nullable = vanilla style edges). */
	public ResourceLocation upperTexture, lowerTexture, sideTexture;
	/** 3D model (obj/<model>.obj textured with block/<model>) drawn instead of the flat door, null for a flat door. */
	public String model;

	protected IDoorMovement movement;
	protected IDoorSound sound;
	protected int openingTime = 6;
	protected int autoCloseTime = 0;
	protected boolean doubleDoor = true;
	protected boolean proximityDetection = false;
	protected RedstoneBehavior redstoneBehavior = RedstoneBehavior.STANDARD;
	protected String code = null;
	protected boolean translucent = false;

	public DoorDescriptor()
	{
		movement = DoorRegistry.getMovement("rotating_door");
		sound = DoorRegistry.getSound("vanilla_door");
	}

	public DoorDescriptor(CompoundTag nbt)
	{
		this();
		if (nbt != null)
			readNBT(nbt);
	}

	public DoorDescriptor copy()
	{
		DoorDescriptor d = new DoorDescriptor();
		d.upperTexture = upperTexture;
		d.lowerTexture = lowerTexture;
		d.sideTexture = sideTexture;
		d.model = model;
		d.translucent = translucent;
		CompoundTag tag = new CompoundTag();
		writeNBT(tag);
		d.readNBT(tag);
		return d;
	}

	//#region builder style setters
	public DoorDescriptor textures(ResourceLocation upper, ResourceLocation lower, ResourceLocation side)
	{
		upperTexture = upper;
		lowerTexture = lower;
		sideTexture = side;
		return this;
	}

	public DoorDescriptor textures(String name)
	{
		return textures(MalisisDoors.rl("block/" + name + "_upper"), MalisisDoors.rl("block/" + name + "_lower"),
				MalisisDoors.rl("block/" + name + "_side"));
	}

	/** 3D door : obj/<name>.obj textured with block/<name> (the texture is also used for the break particles). */
	public DoorDescriptor model(String name)
	{
		return model(name, "block/" + name);
	}

	/** 3D door : obj/<obj>.obj textured with <texture> (path in the block atlas, e.g. block/curtain_3d/red). */
	public DoorDescriptor model(String obj, String texture)
	{
		model = obj;
		return textures(MalisisDoors.rl(texture), MalisisDoors.rl(texture), null);
	}

	public DoorDescriptor movement(String id)
	{
		movement = DoorRegistry.getMovement(id);
		return this;
	}

	public DoorDescriptor sound(String id)
	{
		sound = DoorRegistry.getSound(id);
		return this;
	}

	public DoorDescriptor openingTime(int t)
	{
		openingTime = t;
		return this;
	}

	public DoorDescriptor doubleDoor(boolean b)
	{
		doubleDoor = b;
		return this;
	}

	public DoorDescriptor redstone(RedstoneBehavior b)
	{
		redstoneBehavior = b;
		return this;
	}

	public DoorDescriptor proximity()
	{
		proximityDetection = true;
		return this;
	}

	public DoorDescriptor autoClose(int ticks)
	{
		setAutoCloseTime(ticks);
		return this;
	}

	public DoorDescriptor translucent()
	{
		translucent = true;
		return this;
	}
	//#end

	public IDoorMovement getMovement()
	{
		return movement;
	}

	public void setMovement(IDoorMovement movement)
	{
		this.movement = movement;
	}

	public IDoorSound getSound()
	{
		return sound;
	}

	public void setSound(IDoorSound sound)
	{
		this.sound = sound;
	}

	public int getOpeningTime()
	{
		return openingTime;
	}

	public void setOpeningTime(int openingTime)
	{
		this.openingTime = Math.max(1, openingTime);
	}

	public int getAutoCloseTime()
	{
		return autoCloseTime;
	}

	public void setAutoCloseTime(int autoCloseTime)
	{
		this.autoCloseTime = Math.max(0, autoCloseTime);
	}

	public boolean isDoubleDoor()
	{
		return doubleDoor;
	}

	public void setDoubleDoor(boolean doubleDoor)
	{
		this.doubleDoor = doubleDoor;
	}

	public boolean hasProximityDetection()
	{
		return proximityDetection;
	}

	public void setProximityDetection(boolean proximityDetection)
	{
		this.proximityDetection = proximityDetection;
	}

	public RedstoneBehavior getRedstoneBehavior()
	{
		return redstoneBehavior;
	}

	public void setRedstoneBehavior(RedstoneBehavior redstoneBehavior)
	{
		this.redstoneBehavior = redstoneBehavior;
	}

	public String getCode()
	{
		return code;
	}

	public void setCode(String code)
	{
		this.code = code == null || code.isEmpty() ? null : code;
	}

	public boolean hasCode()
	{
		return code != null && !code.isEmpty();
	}

	public boolean isTranslucent()
	{
		return translucent;
	}

	public void readNBT(CompoundTag nbt)
	{
		if (nbt.contains("movement"))
		{
			IDoorMovement m = DoorRegistry.getMovement(nbt.getString("movement"));
			if (m != null)
				movement = m;
		}
		if (nbt.contains("sound"))
		{
			IDoorSound s = DoorRegistry.getSound(nbt.getString("sound"));
			if (s != null)
				sound = s;
		}
		if (nbt.contains("openingTime"))
			setOpeningTime(nbt.getInt("openingTime"));
		if (nbt.contains("redstoneBehavior"))
			redstoneBehavior = RedstoneBehavior.values()[Math.floorMod(nbt.getInt("redstoneBehavior"), RedstoneBehavior.values().length)];
		if (nbt.contains("doubleDoor"))
			doubleDoor = nbt.getBoolean("doubleDoor");
		if (nbt.contains("proximityDetection"))
			proximityDetection = nbt.getBoolean("proximityDetection");
		if (nbt.contains("autoCloseTime"))
			setAutoCloseTime(nbt.getInt("autoCloseTime"));
		setCode(nbt.contains("code") ? nbt.getString("code") : null);
	}

	public void writeNBT(CompoundTag nbt)
	{
		if (movement != null)
			nbt.putString("movement", DoorRegistry.getId(movement));
		if (sound != null)
			nbt.putString("sound", DoorRegistry.getId(sound));
		nbt.putInt("openingTime", openingTime);
		nbt.putInt("redstoneBehavior", redstoneBehavior.ordinal());
		nbt.putBoolean("doubleDoor", doubleDoor);
		nbt.putBoolean("proximityDetection", proximityDetection);
		nbt.putInt("autoCloseTime", autoCloseTime);
		if (hasCode())
			nbt.putString("code", code);
		else
			nbt.remove("code");
	}

	/** Same behavior (used to know whether an item stack needs to carry the descriptor). */
	public boolean sameBehavior(DoorDescriptor other)
	{
		CompoundTag a = new CompoundTag(), b = new CompoundTag();
		writeNBT(a);
		other.writeNBT(b);
		return a.equals(b);
	}
}
