package net.malisis.doors.client.screen;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.DoorRegistry;
import net.malisis.doors.block.IDescriptorProvider;
import net.malisis.doors.block.MDoorBlock;
import net.malisis.doors.blockentity.DoorFactoryBlockEntity;
import net.malisis.doors.menu.DoorFactoryMenu;
import net.malisis.doors.network.MDNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * Door Factory screen (port of DoorFactoryGui) : properties and digicode on the left, materials on the right.
 */
public class DoorFactoryScreen extends AbstractContainerScreen<DoorFactoryMenu>
{
	private static final int LABEL_X = 8, WIDGET_X = 92, WIDGET_W = 76, ROW_Y = 34, ROW_H = 16;
	private static boolean digicodeTab = false;

	private boolean isCreate = true;
	private String movement, sound, code;
	private int openTime, autoCloseTime;
	private RedstoneBehavior redstone;
	private boolean doubleDoor, proximity;

	private final List<AbstractWidget> propWidgets = new ArrayList<>();
	private EditBox tfOpenTime, tfAutoClose;
	private Button btnCreate, btnMode, tabProps, tabDigicode;
	private DigicodePad pad;
	/** Door currently in the edit slot : its own settings are loaded when it changes. */
	private ItemStack lastEdited = ItemStack.EMPTY;

	public DoorFactoryScreen(DoorFactoryMenu menu, Inventory inv, Component title)
	{
		super(menu, inv, title);
		imageWidth = DoorFactoryMenu.WIDTH;
		imageHeight = DoorFactoryMenu.HEIGHT;
		inventoryLabelY = DoorFactoryMenu.INV_Y - 11;
		inventoryLabelX = DoorFactoryMenu.INV_X;
		DoorFactoryBlockEntity te = menu.blockEntity;
		if (te != null)
		{
			isCreate = te.isCreate();
			movement = DoorRegistry.getId(te.getDoorMovement());
			sound = DoorRegistry.getId(te.getDoorSound());
			openTime = te.getOpeningTime();
			autoCloseTime = te.getAutoCloseTime();
			redstone = te.getRedstoneBehavior();
			doubleDoor = te.isDoubleDoor();
			proximity = te.hasProximityDetection();
			code = te.getCode();
		}
		else
		{
			movement = "rotating_door";
			sound = "vanilla_door";
			openTime = 6;
			redstone = RedstoneBehavior.STANDARD;
			doubleDoor = true;
		}
	}

	private void send()
	{
		MDNetwork.CHANNEL.sendToServer(new MDNetwork.DoorFactoryInfos(menu.pos, isCreate, movement, sound, openTime, autoCloseTime,
				redstone.ordinal(), doubleDoor, proximity, code == null ? "" : code));
		if (menu.blockEntity != null)
			menu.blockEntity.setInfos(isCreate, movement, sound, openTime, autoCloseTime, redstone.ordinal(), doubleDoor, proximity, code);
	}

	@Override
	protected void init()
	{
		super.init();
		propWidgets.clear();
		int x = leftPos, y = topPos;

		tabProps = addRenderableWidget(Button.builder(Component.translatable("gui.door_factory.tab_properties"), b -> setTab(false))
				.bounds(x + 8, y + 15, 78, 14).build());
		tabDigicode = addRenderableWidget(Button.builder(Component.translatable("gui.door_factory.tab_digicode"), b -> setTab(true))
				.bounds(x + 88, y + 15, 78, 14).build());

		int row = 0;
		List<String> movements = new ArrayList<>(DoorRegistry.listMovements());
		movements.sort((a, b) -> I18n.get("door_movement." + a).compareTo(I18n.get("door_movement." + b)));
		propWidgets.add(addRenderableWidget(CycleButton.<String> builder(s -> Component.translatable("door_movement." + s))
				.withValues(movements).withInitialValue(movements.contains(movement) ? movement : movements.get(0)).displayOnlyValue()
				.create(x + WIDGET_X, y + ROW_Y + row++ * ROW_H, WIDGET_W, 14, Component.empty(), (b, v) -> {
					movement = v;
					send();
				})));

		tfOpenTime = new EditBox(font, x + WIDGET_X + 1, y + ROW_Y + row++ * ROW_H + 1, 40, 12, Component.empty());
		tfOpenTime.setValue(Integer.toString(openTime));
		tfOpenTime.setFilter(s -> s.matches("\\d{0,4}"));
		tfOpenTime.setResponder(s -> {
			if (!s.isEmpty())
			{
				openTime = Math.max(1, Integer.parseInt(s));
				send();
			}
		});
		propWidgets.add(addRenderableWidget(tfOpenTime));

		tfAutoClose = new EditBox(font, x + WIDGET_X + 1, y + ROW_Y + row++ * ROW_H + 1, 40, 12, Component.empty());
		tfAutoClose.setValue(Integer.toString(autoCloseTime));
		tfAutoClose.setFilter(s -> s.matches("\\d{0,5}"));
		tfAutoClose.setResponder(s -> {
			autoCloseTime = s.isEmpty() ? 0 : Integer.parseInt(s);
			send();
		});
		propWidgets.add(addRenderableWidget(tfAutoClose));

		propWidgets.add(addRenderableWidget(CycleButton.onOffBuilder(doubleDoor).displayOnlyValue()
				.create(x + WIDGET_X, y + ROW_Y + row++ * ROW_H, 40, 14, Component.empty(), (b, v) -> {
					doubleDoor = v;
					send();
				})));
		propWidgets.add(addRenderableWidget(CycleButton.onOffBuilder(proximity).displayOnlyValue()
				.create(x + WIDGET_X, y + ROW_Y + row++ * ROW_H, 40, 14, Component.empty(), (b, v) -> {
					proximity = v;
					send();
				})));
		propWidgets.add(addRenderableWidget(
				CycleButton.<RedstoneBehavior> builder(r -> Component.translatable("gui.door_factory.redstone_behavior." + r.name()))
						.withValues(RedstoneBehavior.values()).withInitialValue(redstone).displayOnlyValue()
						.create(x + WIDGET_X, y + ROW_Y + row++ * ROW_H, WIDGET_W, 14, Component.empty(), (b, v) -> {
							redstone = v;
							send();
						})));
		List<String> sounds = new ArrayList<>(DoorRegistry.listSounds());
		sounds.sort((a, b) -> I18n.get("gui.door_factory.door_sound." + a).compareTo(I18n.get("gui.door_factory.door_sound." + b)));
		propWidgets.add(addRenderableWidget(CycleButton.<String> builder(s -> Component.translatable("gui.door_factory.door_sound." + s))
				.withValues(sounds).withInitialValue(sounds.contains(sound) ? sound : sounds.get(0)).displayOnlyValue()
				.create(x + WIDGET_X, y + ROW_Y + row++ * ROW_H, WIDGET_W, 14, Component.empty(), (b, v) -> {
					sound = v;
					send();
				})));

		pad = new DigicodePad(x + 60, y + 40, code, c -> {
			code = c;
			send();
		}, null);
		pad.buttons().forEach(this::addRenderableWidget);

		btnMode = addRenderableWidget(Button.builder(modeText(), b -> {
			isCreate = !isCreate;
			lastEdited = ItemStack.EMPTY;
			b.setMessage(modeText());
			btnCreate.setMessage(createText());
			send();
		}).bounds(x + 176, y + 15, 72, 14).build());

		btnCreate = addRenderableWidget(Button.builder(createText(), b -> MDNetwork.CHANNEL.sendToServer(new MDNetwork.CreateDoor(menu.pos)))
				.bounds(x + 8, y + DoorFactoryMenu.OUT_Y - 1, 90, 18).build());

		setTab(digicodeTab);
	}

	@Override
	protected void containerTick()
	{
		super.containerTick();
		ItemStack stack = menu.slots.get(DoorFactoryBlockEntity.EDIT).getItem();
		if (ItemStack.isSameItemSameTags(stack, lastEdited))
			return;
		lastEdited = stack.copy();
		if (isCreate || stack.isEmpty())
			return;
		//edit mode : start from the settings of the door being edited instead of the last ones used in the factory
		DoorDescriptor desc = null;
		if (stack.getTag() != null && stack.getTag().contains(MDoorBlock.DOOR_TAG))
			desc = new DoorDescriptor(stack.getTag().getCompound(MDoorBlock.DOOR_TAG));
		else if (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof IDescriptorProvider p)
			desc = p.getDescriptor();
		if (desc == null)
			return;
		if (desc.getMovement() != null && !desc.getMovement().isSpecial())
			movement = DoorRegistry.getId(desc.getMovement());
		if (desc.getSound() != null)
			sound = DoorRegistry.getId(desc.getSound());
		openTime = desc.getOpeningTime();
		autoCloseTime = desc.getAutoCloseTime();
		redstone = desc.getRedstoneBehavior();
		doubleDoor = desc.isDoubleDoor();
		proximity = desc.hasProximityDetection();
		code = desc.getCode();
		send();
		rebuildWidgets();
	}

	private Component modeText()
	{
		return Component.translatable(isCreate ? "gui.door_factory.rb_create" : "gui.door_factory.rb_edit");
	}

	private Component createText()
	{
		return Component.translatable(isCreate ? "gui.door_factory.create_door" : "gui.door_factory.edit_door");
	}

	private void setTab(boolean digicode)
	{
		digicodeTab = digicode;
		propWidgets.forEach(w -> w.visible = !digicode);
		pad.setVisible(digicode);
		tabProps.active = digicode;
		tabDigicode.active = !digicode;
	}

	@Override
	protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY)
	{
		int x = leftPos, y = topPos;
		//window
		g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF000000);
		g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFFFFFFF);
		g.fill(x + 2, y + 2, x + imageWidth - 1, y + imageHeight - 1, 0xFF555555);
		g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFC6C6C6);
		//separator between properties and materials
		g.fill(x + 171, y + 14, x + 172, y + 146, 0xFF8B8B8B);
		//slots
		for (Slot slot : menu.slots)
		{
			if (!slot.isActive())
				continue;
			int sx = x + slot.x - 1, sy = y + slot.y - 1;
			g.fill(sx, sy, sx + 18, sy + 18, 0xFF373737);
			g.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
			g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
		}
		if (digicodeTab)
			pad.render(g, font);
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mouseX, int mouseY)
	{
		g.drawString(font, title, 8, 4, 0x404040, false);
		g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
		if (!digicodeTab)
		{
			String[] labels = { "door_movement", "door_open_time", "door_auto_close_time", "door_double_door", "proximity_detection",
					"redstone_behavior", "door_sound" };
			for (int i = 0; i < labels.length; i++)
				drawFit(g, Component.translatable("gui.door_factory." + labels[i]), LABEL_X, ROW_Y + i * ROW_H + 3, WIDGET_X - LABEL_X - 3);
		}
		int lx = 176, my = DoorFactoryMenu.MAT_Y + 5, w = DoorFactoryMenu.MAT_X - lx - 2;
		if (isCreate)
		{
			drawFit(g, Component.translatable("gui.door_factory.short_frame"), lx, my, w);
			drawFit(g, Component.translatable("gui.door_factory.short_top"), lx, my + 18, w);
			drawFit(g, Component.translatable("gui.door_factory.short_bottom"), lx, my + 36, w);
		}
		else
			drawFit(g, Component.translatable("gui.door_factory.short_door"), lx, my + 18, w);
	}

	/** Draws a label, scaled down if it is wider than maxWidth. */
	private void drawFit(GuiGraphics g, Component text, int x, int y, int maxWidth)
	{
		int width = font.width(text);
		if (width <= maxWidth)
		{
			g.drawString(font, text, x, y, 0x404040, false);
			return;
		}
		float scale = (float) maxWidth / width;
		g.pose().pushPose();
		g.pose().translate(x, y + (1 - scale) * 4, 0);
		g.pose().scale(scale, scale, 1);
		g.drawString(font, text, 0, 0, 0x404040, false);
		g.pose().popPose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(g);
		super.render(g, mouseX, mouseY, partialTick);
		renderTooltip(g, mouseX, mouseY);
	}

	@Override
	public boolean charTyped(char c, int modifiers)
	{
		if (digicodeTab && getFocused() == null && pad.charTyped(c))
			return true;
		return super.charTyped(c, modifiers);
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers)
	{
		if (tfOpenTime.isFocused() || tfAutoClose.isFocused())
		{
			if (key == GLFW.GLFW_KEY_ESCAPE)
				return super.keyPressed(key, scan, modifiers);
			return getFocused().keyPressed(key, scan, modifiers) || true;
		}
		if (digicodeTab && key == GLFW.GLFW_KEY_BACKSPACE && pad.backspace())
			return true;
		return super.keyPressed(key, scan, modifiers);
	}
}
