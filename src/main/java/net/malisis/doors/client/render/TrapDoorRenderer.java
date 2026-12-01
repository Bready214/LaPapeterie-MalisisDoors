package net.malisis.doors.client.render;

import static net.malisis.doors.movement.IDoorMovement.DOOR_WIDTH;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.anim.Animation;
import net.malisis.doors.anim.Model;
import net.malisis.doors.anim.Part;
import net.malisis.doors.block.MTrapDoorBlock;
import net.malisis.doors.blockentity.TrapDoorBlockEntity;
import net.malisis.doors.registry.MDBlocks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/** Port of TrapDoorRenderer. */
public class TrapDoorRenderer implements BlockEntityRenderer<TrapDoorBlockEntity>
{
	private final Model model = new Model("shape");

	public TrapDoorRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	@Override
	public void render(TrapDoorBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		if (!(te.getBlockState().getBlock() instanceof MTrapDoorBlock block))
			return;
		boolean sliding = block == MDBlocks.SLIDING_TRAPDOOR.get();

		model.reset();
		Direction direction = te.getDirection();
		float angle = 0;
		if (direction == Direction.SOUTH)
			angle = 180;
		else if (direction == Direction.WEST)
			angle = 90;
		else if (direction == Direction.EAST)
			angle = 270;
		model.rotate(angle, 0, 1, 0);
		if (te.isTop())
			model.translate(0, 1 - DOOR_WIDTH, 0);

		if (te.getMovement() != null)
			Animation.animateAll(te.getMovement().getAnimations(te, model), te.isMoving() ? te.getElapsed(partialTick) : 10000);

		Part part = model.get("shape");
		TextureAtlasSprite s = RenderUtil.sprite(block.getDescriptor().upperTexture);
		float h = sliding ? DOOR_WIDTH / 2 : DOOR_WIDTH;
		VertexConsumer vc = buffers.getBuffer(DoorRenderer.renderType(false));
		pose.pushPose();
		RenderUtil.applyPart(pose, part);
		RenderUtil.box(pose, vc, 0, 0, 0, 1, h, 1, RenderUtil.autoUV(s, 0, 0, 0, 1, h, 1), 0xFFFFFF, part.alpha, packedLight);
		pose.popPose();
	}
}
