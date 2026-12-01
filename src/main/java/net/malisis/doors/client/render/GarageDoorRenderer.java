package net.malisis.doors.client.render;

import static net.malisis.doors.movement.IDoorMovement.DOOR_WIDTH;

import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.anim.Part;
import net.malisis.doors.anim.Transformations.Chained;
import net.malisis.doors.anim.Transformations.Parallel;
import net.malisis.doors.anim.Transformations.Rotation;
import net.malisis.doors.anim.Transformations.Translation;
import net.malisis.doors.blockentity.GarageDoorBlockEntity;
import net.malisis.doors.client.render.RenderUtil.FaceTex;
import net.malisis.doors.util.AABBUtils;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Port of GarageDoorRenderer : the top door draws the whole column. */
public class GarageDoorRenderer implements BlockEntityRenderer<GarageDoorBlockEntity>
{
	private final Part shape = new Part("shape");

	public GarageDoorRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	@Override
	public void render(GarageDoorBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		if (!te.isTop())
			return;
		int t = GarageDoorBlockEntity.MAX_OPEN_TIME;
		float elapsed = te.isMoving() ? te.getElapsed(partialTick) : 100000;
		Set<GarageDoorBlockEntity> doors = te.getDoors();
		TextureAtlasSprite base = RenderUtil.sprite(MalisisDoors.rl("block/garage_door"));
		TextureAtlasSprite topIcon = RenderUtil.sprite(MalisisDoors.rl("block/garage_door_top"));
		VertexConsumer vc = buffers.getBuffer(DoorRenderer.renderType(false));
		float z0 = 0.5F - DOOR_WIDTH / 2, z1 = 0.5F + DOOR_WIDTH / 2;

		for (GarageDoorBlockEntity door : doors)
		{
			BlockPos pos = door.getBlockPos();
			int delta = te.getBlockPos().getY() - pos.getY();
			int delta2 = doors.size() - (delta + 1);

			shape.reset();
			shape.rotate(AABBUtils.getRotationCount(te.getDirection()) * 90, 0, 1, 0, 0, 0, 0);
			Translation vertical = new Translation(0, -delta, 0, 0, 0, 0).forTicks(t * delta, 0);
			Parallel topRotate = new Parallel(new Translation(0, 1, 0).forTicks(t, 0),
					new Rotation(0, -90).aroundAxis(1, 0, 0).offset(-0.5F, -0.5F, 0).forTicks(t, 0));
			Translation horizontal = new Translation(0, 0, 0, 0, delta2, 0).forTicks(t * delta2, 0);
			Chained chained = new Chained(vertical, topRotate, horizontal);
			if (te.getState().isClosingOrClosed())
				chained.reversed(true);
			chained.transform(shape, elapsed);

			FaceTex[] faces = new FaceTex[6];
			for (Direction d : Direction.values())
				faces[d.get3DDataValue()] = FaceTex.full(delta == 0 && d.getAxis() == Direction.Axis.Z ? topIcon : base);

			int light = RenderUtil.light(te.getLevel(), pos);
			pose.pushPose();
			RenderUtil.applyPart(pose, shape);
			RenderUtil.box(pose, vc, 0, 0, z0, 1, 1, z1, faces, 0xFFFFFF, 255, light);
			pose.popPose();
		}
	}

	@Override
	public boolean shouldRenderOffScreen(GarageDoorBlockEntity te)
	{
		return true;
	}
}
