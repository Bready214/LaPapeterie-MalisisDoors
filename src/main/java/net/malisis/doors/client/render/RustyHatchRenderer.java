package net.malisis.doors.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.anim.Animation;
import net.malisis.doors.anim.Model;
import net.malisis.doors.anim.Part;
import net.malisis.doors.blockentity.RustyHatchBlockEntity;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Port of RustyHatchRenderer (frame, hatch, handle and the ladders of the shaft). */
public class RustyHatchRenderer implements BlockEntityRenderer<RustyHatchBlockEntity>
{
	private final Model model = new Model("frame", "door", "handle");
	private final Part ladder = new Part("ladder");

	public RustyHatchRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	/** Rotation of the rusty hatch model for a direction. */
	public static float angle(Direction direction)
	{
		return switch (direction)
		{
			case SOUTH -> -90;
			case NORTH -> 90;
			case WEST -> 180;
			default -> 0;
		};
	}

	@Override
	public void render(RustyHatchBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		Direction dir = te.getDirection();
		boolean top = te.isTop();
		model.reset();
		for (Part p : model.parts())
		{
			if (top)
				p.translate(0, 1 - 0.125F, 0);
			p.rotate(angle(dir), 0, 1, 0, 0, 0, 0);
		}
		if (te.getMovement() != null)
			Animation.animateAll(te.getMovement().getAnimations(te, model), te.isMoving() ? te.getElapsed(partialTick) : 10000);
		//the frame doesn't move
		Part frame = model.get("frame");
		frame.reset();
		if (top)
			frame.translate(0, 1 - 0.125F, 0);
		frame.rotate(angle(dir), 0, 1, 0, 0, 0, 0);

		ObjModel obj = ObjModel.get("rusty_hatch");
		TextureAtlasSprite hatch = RenderUtil.sprite(MalisisDoors.rl("block/rusty_hatch"));
		TextureAtlasSprite handle = RenderUtil.sprite(MalisisDoors.rl("block/rusty_hatch_handle"));
		TextureAtlasSprite furnace = RenderUtil.sprite(new ResourceLocation("minecraft", "block/furnace_side"));
		VertexConsumer vc = buffers.getBuffer(DoorRenderer.renderType(false));
		int light = packedLight;

		draw(pose, vc, frame, obj.group("frame"), furnace, light);
		draw(pose, vc, model.get("door"), obj.group("door"), hatch, light);
		draw(pose, vc, model.get("handle"), obj.group("handle"), handle, light);

		//ladders in the shaft
		for (BlockPos rel : te.getRelativeCells())
		{
			BlockPos cell = te.getBlockPos().offset(MultiblockHelper.rotateCell(rel, dir));
			if (cell.equals(te.getBlockPos()) || !te.shouldLadder(cell))
				continue;
			BlockPos off = cell.subtract(te.getBlockPos());
			ladder.reset();
			ladder.rotate(angle(dir), 0, 1, 0, 0, 0, 0);
			ladder.translate(-1, 0, 0);
			pose.pushPose();
			pose.translate(off.getX(), off.getY(), off.getZ());
			draw(pose, vc, ladder, obj.group("ladder"), handle, RenderUtil.light(te.getLevel(), cell));
			pose.popPose();
		}
	}

	private static void draw(PoseStack pose, VertexConsumer vc, Part part, ObjModel.Group group, TextureAtlasSprite s, int light)
	{
		pose.pushPose();
		RenderUtil.applyPart(pose, part);
		RenderUtil.obj(pose, vc, group, s, 0xFFFFFF, 255, light);
		pose.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen(RustyHatchBlockEntity te)
	{
		return true;
	}
}
