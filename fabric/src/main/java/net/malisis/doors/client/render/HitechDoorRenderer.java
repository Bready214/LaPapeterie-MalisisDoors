package net.malisis.doors.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.anim.Model;
import net.malisis.doors.anim.Part;
import net.malisis.doors.anim.Transformation;
import net.malisis.doors.anim.Transformations.Parallel;
import net.malisis.doors.anim.Transformations.Rotation;
import net.malisis.doors.anim.Transformations.Translation;
import net.malisis.doors.blockentity.HitechDoorBlockEntity;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/**
 * Hi-tech door, animations of hitechdoor.obj.anim (MalisisCore AnimatedModelComponent) written in code.
 */
public class HitechDoorRenderer implements BlockEntityRenderer<HitechDoorBlockEntity>
{
	private static final String[] GROUPS = { "doorleft", "doorright", "glassleft", "glassright", "latchtop", "latchbottom" };
	private final Model model = new Model(GROUPS);

	public HitechDoorRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	private static Translation openLeft()
	{
		return new Translation(-1.3125F, 0, 0).forTicks(15).delay(6);
	}

	private static Translation openRight()
	{
		return new Translation(1.3125F, 0, 0).forTicks(15).delay(6);
	}

	private static Translation closeLeft()
	{
		return new Translation(-1.3125F, 0, 0, 0, 0, 0).forTicks(15);
	}

	private static Translation closeRight()
	{
		return new Translation(1.3125F, 0, 0, 0, 0, 0).forTicks(15);
	}

	private static Rotation rotateLatch()
	{
		return new Rotation(90).aroundAxis(0, 0, 1).offset(0, 0.5F, 0).forTicks(6);
	}

	private static Rotation rotateLatchClose()
	{
		return new Rotation(90, 0).aroundAxis(0, 0, 1).offset(0, 0.5F, 0).forTicks(6).delay(15);
	}

	private static Transformation<?> get(String group, boolean open)
	{
		return switch (group)
		{
			case "doorleft", "glassleft" -> open ? openLeft() : closeLeft();
			case "doorright", "glassright" -> open ? openRight() : closeRight();
			case "latchtop" -> open ? new Parallel(openLeft(), rotateLatch()) : new Parallel(closeLeft(), rotateLatchClose());
			default -> open ? new Parallel(openRight(), rotateLatch()) : new Parallel(closeRight(), rotateLatchClose());
		};
	}

	@Override
	public void render(HitechDoorBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		Direction dir = te.getDirection();
		boolean open = !te.getState().isClosingOrClosed();
		float elapsed = te.isMoving() ? te.getElapsed(partialTick) : 10000;
		model.reset();
		model.rotate(AABBUtils.getRotationCount(dir) * 90, 0, 1, 0);

		ObjModel obj = ObjModel.get("hitechdoor");
		TextureAtlasSprite s = RenderUtil.sprite(MalisisDoors.rl("block/hitechdoor"));
		VertexConsumer vc = buffers.getBuffer(DoorRenderer.renderType(false));
		int light = RenderUtil.maxLight(packedLight, RenderUtil.light(te.getLevel(), te.getBlockPos().above()));
		for (String g : GROUPS)
		{
			Part p = model.get(g);
			get(g, open).transform(p, elapsed);
			pose.pushPose();
			RenderUtil.applyPart(pose, p);
			RenderUtil.obj(pose, vc, obj.group(g), s, 0xFFFFFF, 255, light);
			pose.popPose();
		}
	}

	@Override
	public boolean shouldRenderOffScreen(HitechDoorBlockEntity te)
	{
		return true;
	}
}
