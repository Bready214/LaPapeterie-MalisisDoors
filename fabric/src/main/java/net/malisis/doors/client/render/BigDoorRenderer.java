package net.malisis.doors.client.render;

import static net.malisis.doors.movement.IDoorMovement.DOOR_WIDTH;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.anim.Animation;
import net.malisis.doors.anim.Model;
import net.malisis.doors.anim.Part;
import net.malisis.doors.block.BigDoorBlock;
import net.malisis.doors.blockentity.BigDoorBlockEntity;
import net.malisis.doors.client.render.RenderUtil.FaceTex;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Ports of BigDoorRenderer (carriage / medieval doors, OBJ model) and Door3x3Renderer. */
public class BigDoorRenderer implements BlockEntityRenderer<BigDoorBlockEntity>
{
	private final Model model = new Model("frame", "left", "right");

	public BigDoorRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	@Override
	public void render(BigDoorBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		BigDoorBlock.Type type = te.getDoorType();
		model.reset();
		DoorRenderer.setupDirection(model, te.getDirection());
		Part frame = model.get("frame");
		org.joml.Matrix4f frameMatrix = new org.joml.Matrix4f(frame.matrix);

		if (te.getMovement() != null)
			Animation.animateAll(te.getMovement().getAnimations(te, model), te.isMoving() ? te.getElapsed(partialTick) : 10000);
		frame.matrix.set(frameMatrix);

		BlockPos p = te.getBlockPos();
		int light = RenderUtil.maxLight(RenderUtil.light(te.getLevel(), p), RenderUtil.light(te.getLevel(), p.above()));
		TextureAtlasSprite door = RenderUtil.sprite(type.texture());
		VertexConsumer vc = buffers.getBuffer(DoorRenderer.renderType(false));

		if (!type.is3x3())
		{
			ObjModel obj = ObjModel.get("big_door");
			TextureAtlasSprite fs = RenderUtil.sprite(te.getFrameState());
			int fc = RenderUtil.color(te.getFrameState(), te.getLevel(), p);
			pose.pushPose();
			RenderUtil.applyPart(pose, frame);
			RenderUtil.obj(pose, vc, obj.group("frame"), fs, fc, 255, light);
			pose.popPose();
			for (String side : new String[] { "left", "right" })
			{
				Part part = model.get(side);
				pose.pushPose();
				RenderUtil.applyPart(pose, part);
				RenderUtil.obj(pose, vc, obj.group(side), door, 0xFFFFFF, 255, light);
				pose.popPose();
			}
			return;
		}

		//3x3 doors : two 1.5 blocks wide leaves, the texture covers the whole double door
		float z0 = 1 - DOOR_WIDTH, z1 = 1;
		float e = 1 / 48F;
		for (int i = 0; i < 2; i++)
		{
			boolean left = i == 0;
			Part part = model.get(left ? "left" : "right");
			float x0 = left ? -1 : 0.5F, x1 = left ? 0.5F : 2;
			float u0 = left ? 0 : 0.5F, u1 = left ? 0.5F : 1;
			FaceTex[] f = new FaceTex[6];
			FaceTex front = new FaceTex(door, u0, 0, u1, 1, 0, false, false);
			f[Direction.SOUTH.get3DDataValue()] = front;
			f[Direction.NORTH.get3DDataValue()] = front.flip(true, false);
			f[Direction.UP.get3DDataValue()] = new FaceTex(door, u0, 0, u1, e * 3, 0, false, false);
			f[Direction.DOWN.get3DDataValue()] = new FaceTex(door, u0, 1 - e * 3, u1, 1, 0, false, false);
			f[Direction.WEST.get3DDataValue()] = new FaceTex(door, u0, 0, u0 + e * 3, 1, 0, false, false);
			f[Direction.EAST.get3DDataValue()] = new FaceTex(door, u1 - e * 3, 0, u1, 1, 0, false, false);
			pose.pushPose();
			RenderUtil.applyPart(pose, part);
			RenderUtil.box(pose, vc, x0, 0, z0, x1, 3, z1, f, 0xFFFFFF, 255, light);
			pose.popPose();
		}
	}

	@Override
	public boolean shouldRenderOffScreen(BigDoorBlockEntity te)
	{
		return true;
	}

	@Override
	public int getViewDistance()
	{
		return 128;
	}
}
