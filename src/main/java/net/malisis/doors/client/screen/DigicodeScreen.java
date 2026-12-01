package net.malisis.doors.client.screen;

import org.lwjgl.glfw.GLFW;

import net.malisis.doors.network.MDNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Keypad shown when a player clicks a door protected by a code. */
public class DigicodeScreen extends Screen
{
	private final BlockPos pos;
	private DigicodePad pad;

	public DigicodeScreen(BlockPos pos)
	{
		super(Component.translatable("gui.malisisdoors.digicode"));
		this.pos = pos;
	}

	@Override
	protected void init()
	{
		int x = (width - DigicodePad.WIDTH) / 2, y = (height - DigicodePad.HEIGHT) / 2;
		pad = new DigicodePad(x, y, pad != null ? pad.getCode() : "", null, this::validate);
		pad.buttons().forEach(this::addRenderableWidget);
	}

	private void validate()
	{
		MDNetwork.CHANNEL.sendToServer(new MDNetwork.Digicode(pos, pad.getCode()));
		onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(g);
		int x = (width - DigicodePad.WIDTH) / 2 - 6, y = (height - DigicodePad.HEIGHT) / 2 - 6;
		g.fill(x, y, x + DigicodePad.WIDTH + 12, y + DigicodePad.HEIGHT + 12, 0xFF3C3C3C);
		g.fill(x + 1, y + 1, x + DigicodePad.WIDTH + 11, y + DigicodePad.HEIGHT + 11, 0xFF8B8B8B);
		super.render(g, mouseX, mouseY, partialTick);
		pad.render(g, font);
	}

	@Override
	public boolean charTyped(char c, int modifiers)
	{
		return pad.charTyped(c) || super.charTyped(c, modifiers);
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers)
	{
		if (key == GLFW.GLFW_KEY_BACKSPACE && pad.backspace())
			return true;
		if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)
		{
			validate();
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}

	@Override
	public boolean isPauseScreen()
	{
		return false;
	}
}
