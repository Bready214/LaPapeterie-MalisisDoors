package net.malisis.doors.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.anim.Animation;
import net.malisis.doors.anim.Model;
import net.malisis.doors.anim.Part;
import net.malisis.doors.block.MFenceGateBlock;
import net.malisis.doors.blockentity.FenceGateBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Port of FenceGateRenderer (including the camo fence gate that copies the texture of the blocks next to it). */
public class FenceGateRenderer implements BlockEntityRenderer<FenceGateBlockEntity>
{
	private static final float W = 0.125F, W2 = 0.1875F;
	/** Boxes of the right half of the gate : hinge, vertical bar, bottom and top bars. */
	private static final float[][] RIGHT = {
			{ 0, 0.3125F, 0.5F - W / 2, W, 1, 0.5F + W / 2 },
			{ 0.5F - W, 0.375F, 0.5F - W / 2, 0.5F, 0.375F + 3 * W2, 0.5F + W / 2 },
			{ W, 0.375F, 0.5F - W / 2, 3 * W, 0.375F + W2, 0.5F + W / 2 },
			{ W, 0.375F + 2 * W2, 0.5F - W / 2, 3 * W, 0.375F + 3 * W2, 0.5F + W / 2 } };

	private final Model model = new Model("right", "left");

	public FenceGateRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	@Override
	public void render(FenceGateBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		if (!(te.getBlockState().getBlock() instanceof MFenceGateBlock block))
			return;

		model.reset();
		if (te.getDirection().getAxis() == Direction.Axis.X)
			model.rotate(90, 0, 1, 0);
		if (te.isWall())
			model.translate(0, -.19F, 0);

		if (te.getMovement() != null)
			Animation.animateAll(te.getMovement().getAnimations(te, model), te.isMoving() ? te.getElapsed(partialTick) : 10000);

		TextureAtlasSprite sprite = RenderUtil.sprite(block.texture);
		int color = 0xFFFFFF;
		if (block.camo)
		{
			BlockState camo = getCamoState(te);
			if (camo != null)
			{
				sprite = RenderUtil.sprite(camo);
				color = RenderUtil.color(camo, te.getLevel(), te.getBlockPos());
			}
		}

		VertexConsumer vc = buffers.getBuffer(DoorRenderer.renderType(false));
		for (Part p : model.parts())
		{
			pose.pushPose();
			RenderUtil.applyPart(pose, p);
			boolean left = p.name.equals("left");
			for (float[] r : RIGHT)
			{
				//the left half is the right half rotated by 180° around the block center
				float[] b = left ? new float[] { 1 - r[3], r[1], 1 - r[5], 1 - r[0], r[4], 1 - r[2] } : r;
				RenderUtil.box(pose, vc, b[0], b[1], b[2], b[3], b[4], b[5], RenderUtil.autoUV(sprite, b[0], b[1], b[2], b[3], b[4], b[5]), color,
						p.alpha, packedLight);
			}
			pose.popPose();
		}
	}

	/** Port of FenceGateTileEntity.updateCamo() : same block on both sides. */
	private static BlockState getCamoState(FenceGateBlockEntity te)
	{
		Level level = te.getLevel();
		if (level == null)
			return null;
		Direction dir = te.getDirection().getClockWise();
		BlockPos p1 = te.getBlockPos().relative(dir);
		if (level.getBlockEntity(p1) instanceof FenceGateBlockEntity o && te.isMatchingDoubleDoor(o))
			p1 = p1.relative(dir);
		BlockPos p2 = te.getBlockPos().relative(dir.getOpposite());
		if (level.getBlockEntity(p2) instanceof FenceGateBlockEntity o && te.isMatchingDoubleDoor(o))
			p2 = p2.relative(dir.getOpposite());
		BlockState s1 = level.getBlockState(p1);
		BlockState s2 = level.getBlockState(p2);
		if (s1.isAir() || s2.isAir() || !s1.equals(s2))
			return null;
		if (RenderUtil.color(s1, level, p1) != RenderUtil.color(s2, level, p2))
			return null;
		return s1;
	}
}
