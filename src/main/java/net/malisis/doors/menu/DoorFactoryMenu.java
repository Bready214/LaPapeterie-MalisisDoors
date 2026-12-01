package net.malisis.doors.menu;

import net.malisis.doors.blockentity.DoorFactoryBlockEntity;
import net.malisis.doors.item.CustomDoorItem;
import net.malisis.doors.registry.MDMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container of the Door Factory. Slot positions match {@link net.malisis.doors.client.screen.DoorFactoryScreen}.
 */
public class DoorFactoryMenu extends AbstractContainerMenu
{
	public static final int WIDTH = 256, HEIGHT = 256;
	public static final int MAT_X = 222, MAT_Y = 40;
	public static final int OUT_X = 104, OUT_Y = 152;
	public static final int INV_X = 48, INV_Y = 174;

	private final Container container;
	public final DoorFactoryBlockEntity blockEntity;
	public final BlockPos pos;
	private final Slot[] matSlots = new Slot[3];
	private final Slot editSlot;

	public DoorFactoryMenu(int id, Inventory playerInv, FriendlyByteBuf buf)
	{
		this(id, playerInv, getBE(playerInv, buf.readBlockPos()));
	}

	private static DoorFactoryBlockEntity getBE(Inventory inv, BlockPos pos)
	{
		return inv.player.level().getBlockEntity(pos) instanceof DoorFactoryBlockEntity be ? be : null;
	}

	public DoorFactoryMenu(int id, Inventory playerInv, DoorFactoryBlockEntity be)
	{
		super(MDMenus.DOOR_FACTORY.get(), id);
		this.blockEntity = be;
		this.pos = be != null ? be.getBlockPos() : BlockPos.ZERO;
		this.container = be != null ? be.inventory : new SimpleContainer(5);

		for (int i = 0; i < 3; i++)
		{
			final boolean frame = i == 0;
			matSlots[i] = addSlot(new Slot(container, i, MAT_X, MAT_Y + i * 18)
			{
				@Override
				public boolean mayPlace(ItemStack stack)
				{
					return CustomDoorItem.canBeUsedForDoor(stack, frame);
				}

				@Override
				public boolean isActive()
				{
					return blockEntity == null || blockEntity.isCreate();
				}
			});
		}
		editSlot = addSlot(new Slot(container, DoorFactoryBlockEntity.EDIT, MAT_X, MAT_Y + 18)
		{
			@Override
			public boolean mayPlace(ItemStack stack)
			{
				return DoorFactoryBlockEntity.isDoorItem(stack);
			}

			@Override
			public boolean isActive()
			{
				return blockEntity != null && !blockEntity.isCreate();
			}
		});
		addSlot(new Slot(container, DoorFactoryBlockEntity.OUTPUT, OUT_X, OUT_Y)
		{
			@Override
			public boolean mayPlace(ItemStack stack)
			{
				return false;
			}
		});

		for (int row = 0; row < 3; row++)
			for (int col = 0; col < 9; col++)
				addSlot(new Slot(playerInv, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
		for (int col = 0; col < 9; col++)
			addSlot(new Slot(playerInv, col, INV_X + col * 18, INV_Y + 58));
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index)
	{
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();
		if (index < 5)
		{
			if (!moveItemStackTo(stack, 5, slots.size(), true))
				return ItemStack.EMPTY;
		}
		else
		{
			boolean moved = false;
			if (blockEntity != null && !blockEntity.isCreate())
				moved = editSlot.mayPlace(stack) && moveItemStackTo(stack, 3, 4, false);
			else
				for (int i = 0; i < 3 && !moved; i++)
					moved = matSlots[i].mayPlace(stack) && moveItemStackTo(stack, i, i + 1, false);
			if (!moved)
				return ItemStack.EMPTY;
		}
		if (stack.isEmpty())
			slot.set(ItemStack.EMPTY);
		else
			slot.setChanged();
		return copy;
	}

	@Override
	public boolean stillValid(Player player)
	{
		return blockEntity != null && !blockEntity.isRemoved() && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) < 64;
	}
}
