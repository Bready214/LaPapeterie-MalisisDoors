package net.malisis.doors.blockentity;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.DoorRegistry;
import net.malisis.doors.block.MDoorBlock;
import net.malisis.doors.item.CustomDoorItem;
import net.malisis.doors.menu.DoorFactoryMenu;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDItems;
import net.malisis.doors.sound.IDoorSound;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Door Factory : creates custom doors (frame + materials) or edits the behavior of existing doors.
 */
public class DoorFactoryBlockEntity extends BlockEntity implements MenuProvider
{
	public static final int FRAME = 0, TOP = 1, BOTTOM = 2, EDIT = 3, OUTPUT = 4;

	public final SimpleContainer inventory = new SimpleContainer(5)
	{
		@Override
		public void setChanged()
		{
			super.setChanged();
			DoorFactoryBlockEntity.this.setChanged();
		}
	};

	private IDoorMovement doorMovement = DoorRegistry.getMovement("rotating_door");
	private IDoorSound doorSound = DoorRegistry.getSound("vanilla_door");
	private int openingTime = 6;
	private int autoCloseTime = 0;
	private RedstoneBehavior redstoneBehavior = RedstoneBehavior.STANDARD;
	private boolean doubleDoor = true;
	private boolean proximityDetection = false;
	private String code;
	private boolean isCreate = true;

	public DoorFactoryBlockEntity(BlockPos pos, BlockState state)
	{
		super(MDBlockEntities.DOOR_FACTORY.get(), pos, state);
	}

	//#region getters/setters
	public boolean isCreate()
	{
		return isCreate;
	}

	public IDoorMovement getDoorMovement()
	{
		return doorMovement;
	}

	public IDoorSound getDoorSound()
	{
		return doorSound;
	}

	public int getOpeningTime()
	{
		return openingTime;
	}

	public int getAutoCloseTime()
	{
		return autoCloseTime;
	}

	public RedstoneBehavior getRedstoneBehavior()
	{
		return redstoneBehavior;
	}

	public boolean isDoubleDoor()
	{
		return doubleDoor;
	}

	public boolean hasProximityDetection()
	{
		return proximityDetection;
	}

	public String getCode()
	{
		return code;
	}

	public void setInfos(boolean isCreate, String movement, String sound, int openingTime, int autoCloseTime, int redstone, boolean doubleDoor,
			boolean proximity, String code)
	{
		this.isCreate = isCreate;
		IDoorMovement m = DoorRegistry.getMovement(movement);
		if (m != null && !m.isSpecial())
			doorMovement = m;
		IDoorSound s = DoorRegistry.getSound(sound);
		if (s != null)
			doorSound = s;
		this.openingTime = Math.max(1, Math.min(1000, openingTime));
		this.autoCloseTime = Math.max(0, Math.min(100000, autoCloseTime));
		this.redstoneBehavior = RedstoneBehavior.values()[Math.floorMod(redstone, RedstoneBehavior.values().length)];
		this.doubleDoor = doubleDoor;
		this.proximityDetection = proximity;
		this.code = code == null || code.isEmpty() ? null : code.substring(0, Math.min(6, code.length()));
		sync();
	}
	//#end

	public static boolean isDoorItem(ItemStack stack)
	{
		return stack.getItem() instanceof DoubleHighBlockItem bi && bi.getBlock() instanceof DoorBlock
				&& stack.getItem() != MDItems.VERTICAL_HATCH.get();
	}

	public DoorDescriptor buildDescriptor()
	{
		DoorDescriptor desc = new DoorDescriptor();
		desc.setMovement(doorMovement);
		desc.setSound(doorSound);
		desc.setOpeningTime(openingTime);
		desc.setAutoCloseTime(autoCloseTime);
		desc.setDoubleDoor(doubleDoor);
		desc.setProximityDetection(proximityDetection);
		desc.setRedstoneBehavior(redstoneBehavior);
		desc.setCode(code);
		return desc;
	}

	public boolean canCreateDoor()
	{
		if (doorMovement == null || doorSound == null || openingTime == 0)
			return false;
		if (isCreate)
			return !inventory.getItem(FRAME).isEmpty() && !inventory.getItem(TOP).isEmpty() && !inventory.getItem(BOTTOM).isEmpty();
		return !inventory.getItem(EDIT).isEmpty();
	}

	public void createDoor()
	{
		if (level == null || level.isClientSide || !canCreateDoor())
			return;

		ItemStack output = inventory.getItem(OUTPUT);
		if (isCreate)
		{
			ItemStack expected = CustomDoorItem.fromDoorFactory(this);
			if (expected.isEmpty())
				return;
			if (!output.isEmpty() && (!ItemStack.isSameItemSameTags(expected, output) || output.getCount() >= output.getMaxStackSize()))
				return;
			inventory.removeItem(FRAME, 1);
			inventory.removeItem(TOP, 1);
			inventory.removeItem(BOTTOM, 1);
			if (output.isEmpty())
				inventory.setItem(OUTPUT, expected);
			else
				output.grow(1);
		}
		else
		{
			if (!output.isEmpty())
				return;
			ItemStack doors = inventory.removeItemNoUpdate(EDIT);
			CompoundTag nbt = new CompoundTag();
			buildDescriptor().writeNBT(nbt);
			doors.getOrCreateTag().put(MDoorBlock.DOOR_TAG, nbt);
			inventory.setItem(OUTPUT, doors);
		}
		inventory.setChanged();
	}

	public void dropContents()
	{
		if (level != null)
			Containers.dropContents(level, worldPosition, inventory);
	}

	private void sync()
	{
		setChanged();
		if (level != null && !level.isClientSide)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
	}

	@Override
	public void load(CompoundTag nbt)
	{
		super.load(nbt);
		isCreate = !nbt.contains("isCreate") || nbt.getBoolean("isCreate");
		IDoorMovement m = DoorRegistry.getMovement(nbt.getString("doorMovement"));
		if (m != null)
			doorMovement = m;
		IDoorSound s = DoorRegistry.getSound(nbt.getString("doorSound"));
		if (s != null)
			doorSound = s;
		if (nbt.contains("openingTime"))
			openingTime = nbt.getInt("openingTime");
		autoCloseTime = nbt.getInt("autoCloseTime");
		redstoneBehavior = RedstoneBehavior.values()[Math.floorMod(nbt.getInt("redstoneBehavior"), RedstoneBehavior.values().length)];
		doubleDoor = !nbt.contains("doubleDoor") || nbt.getBoolean("doubleDoor");
		proximityDetection = nbt.getBoolean("proximityDetection");
		code = nbt.contains("code") ? nbt.getString("code") : null;
		if (nbt.contains("Items"))
			inventory.fromTag(nbt.getList("Items", 10));
	}

	@Override
	protected void saveAdditional(CompoundTag nbt)
	{
		super.saveAdditional(nbt);
		nbt.putBoolean("isCreate", isCreate);
		nbt.putString("doorMovement", DoorRegistry.getId(doorMovement));
		nbt.putString("doorSound", DoorRegistry.getId(doorSound));
		nbt.putInt("openingTime", openingTime);
		nbt.putInt("autoCloseTime", autoCloseTime);
		nbt.putInt("redstoneBehavior", redstoneBehavior.ordinal());
		nbt.putBoolean("doubleDoor", doubleDoor);
		nbt.putBoolean("proximityDetection", proximityDetection);
		if (code != null)
			nbt.putString("code", code);
		nbt.put("Items", inventory.createTag());
	}

	@Override
	public CompoundTag getUpdateTag()
	{
		CompoundTag tag = saveWithoutMetadata();
		tag.remove("Items");
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket()
	{
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public Component getDisplayName()
	{
		return Component.translatable("block.malisisdoors.door_factory");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player)
	{
		return new DoorFactoryMenu(id, playerInv, this);
	}
}
