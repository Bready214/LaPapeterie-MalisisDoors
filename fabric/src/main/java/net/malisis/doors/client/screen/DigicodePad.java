package net.malisis.doors.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.malisis.doors.MalisisDoors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * Digicode keypad (port of MalisisDoors' Digicode) : 6 digits display + 0-9, C and V (validate) buttons.
 */
public class DigicodePad
{
	public static final ResourceLocation DIGITAL_FONT = MalisisDoors.rl("digital");
	public static final int WIDTH = 50, HEIGHT = 80;

	private String code = "";
	private final int x, y;
	private final Consumer<String> onChange;
	private final Runnable onValidate;
	private final List<Button> buttons = new ArrayList<>();

	public DigicodePad(int x, int y, String initial, Consumer<String> onChange, Runnable onValidate)
	{
		this.x = x;
		this.y = y;
		this.code = initial == null ? "" : initial;
		this.onChange = onChange;
		this.onValidate = onValidate;
		int oy = 16, h = 14;
		for (int i = 1; i <= 9; i++)
		{
			int bx = ((i - 1) % 3) * 17;
			int by = (i - 1) / 3 * (h + 2);
			String d = Integer.toString(i);
			buttons.add(Button.builder(Component.literal(d), b -> type(d)).bounds(x + bx, y + oy + by, 16, h).build());
		}
		int last = y + oy + 3 * (h + 2);
		buttons.add(Button.builder(Component.literal("C"), b -> setCode("")).bounds(x, last, 16, h).build());
		buttons.add(Button.builder(Component.literal("0"), b -> type("0")).bounds(x + 17, last, 16, h).build());
		if (onValidate != null)
			buttons.add(Button.builder(Component.literal("V"), b -> onValidate.run()).bounds(x + 34, last, 16, h).build());
	}

	public List<Button> buttons()
	{
		return buttons;
	}

	public String getCode()
	{
		return code;
	}

	public void setCode(String code)
	{
		this.code = code.length() > 6 ? code.substring(0, 6) : code;
		if (onChange != null)
			onChange.accept(this.code);
	}

	private void type(String d)
	{
		if (code.length() < 6)
			setCode(code + d);
	}

	public boolean charTyped(char c)
	{
		if (c >= '0' && c <= '9')
		{
			type(Character.toString(c));
			return true;
		}
		return false;
	}

	public boolean backspace()
	{
		if (code.isEmpty())
			return false;
		setCode(code.substring(0, code.length() - 1));
		return true;
	}

	public void setVisible(boolean visible)
	{
		for (Button b : buttons)
			b.visible = visible;
	}

	public void render(GuiGraphics g, Font font)
	{
		g.fill(x, y, x + WIDTH, y + 15, 0xFF191919);
		Style style = Style.EMPTY.withFont(DIGITAL_FONT);
		String shown = " ".repeat(6 - code.length()) + code;
		g.pose().pushPose();
		g.pose().translate(x + 2, y + 2, 0);
		g.pose().scale(1.5F, 1.5F, 1);
		g.drawString(font, Component.literal("888888").withStyle(style), 0, 0, 0x003300, false);
		g.drawString(font, Component.literal(shown).withStyle(style), 0, 0, 0x00CC00, false);
		g.pose().popPose();
	}
}
