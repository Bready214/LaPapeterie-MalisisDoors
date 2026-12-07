package net.malisis.doors.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.anim.Part;
import net.malisis.doors.blockentity.SimpleRenderBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Port of RustyLadderRenderer. */
public class RustyLadderRenderer implements BlockEntityRenderer<SimpleRenderBlockEntity>
{
	private final Part ladder = new Part("ladder");

	public RustyLadderRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	public static float angle(Direction dir)
	{
		return switch (dir)
		{
			case NORTH -> -90;
			case SOUTH -> 90;
			case EAST -> 180;
			default -> 0;
		};
	}

	@Override
	public void render(SimpleRenderBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		BlockState state = te.getBlockState();
		if (!state.hasProperty(LadderBlock.FACING))
			return;
		ladder.reset();
		ladder.rotate(angle(state.getValue(LadderBlock.FACING)), 0, 1, 0, 0, 0, 0);
		ladder.translate(-1, 0, 0);
		pose.pushPose();
		RenderUtil.applyPart(pose, ladder);
		RenderUtil.obj(pose, buffers.getBuffer(DoorRenderer.renderType(false)), ObjModel.get("rusty_hatch").group("ladder"),
				RenderUtil.sprite(MalisisDoors.rl("block/rusty_hatch_handle")), 0xFFFFFF, 255, packedLight);
		pose.popPose();
	}
}
