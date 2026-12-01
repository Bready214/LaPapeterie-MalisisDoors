package net.malisis.doors.client.render;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.blockentity.ForcefieldBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/** Port of ForcefieldRenderer : animated additive plane, the texture repeats every 3 blocks. */
public class ForcefieldRenderer implements BlockEntityRenderer<ForcefieldBlockEntity>
{
	private static final ResourceLocation[] FRAMES = new ResourceLocation[50];

	static
	{
		for (int i = 0; i < 50; i++)
			FRAMES[i] = MalisisDoors.rl(String.format("textures/block/forcefield/forcefield%02d.png", i));
	}

	public ForcefieldRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	@Override
	public void render(ForcefieldBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		if (te.isOpened() || te.getLevel() == null)
			return;
		AABB box = te.getBox();
		int frame = (int) (te.getLevel().getGameTime() % 50);
		VertexConsumer vc = buffers.getBuffer(RenderType.eyes(FRAMES[frame]));
		Matrix4f m = pose.last().pose();
		Matrix3f n = pose.last().normal();
		int rgb = 0x9999AA;

		int sx = (int) Math.round(box.getXsize()), sy = (int) Math.round(box.getYsize()), sz = (int) Math.round(box.getZsize());
		if (sy == 1)
		{
			//horizontal
			float y = (float) box.minY + 0.5F;
			for (int i = 0; i < sx; i++)
				for (int k = 0; k < sz; k++)
				{
					float x0 = (float) box.minX + i, z0 = (float) box.minZ + k;
					float u0 = (i % 3) / 3F, v0 = (k % 3) / 3F;
					quad(vc, m, n, new float[][] { { x0, y, z0 }, { x0, y, z0 + 1 }, { x0 + 1, y, z0 + 1 }, { x0 + 1, y, z0 } }, u0, v0, rgb);
				}
		}
		else if (sx == 1)
		{
			float x = (float) box.minX + 0.5F;
			for (int k = 0; k < sz; k++)
				for (int j = 0; j < sy; j++)
				{
					float z0 = (float) box.minZ + k, y0 = (float) box.minY + j;
					float u0 = (k % 3) / 3F, v0 = ((sy - 1 - j) % 3) / 3F;
					quad(vc, m, n, new float[][] { { x, y0 + 1, z0 }, { x, y0, z0 }, { x, y0, z0 + 1 }, { x, y0 + 1, z0 + 1 } }, u0, v0, rgb);
				}
		}
		else
		{
			float z = (float) box.minZ + 0.5F;
			for (int i = 0; i < sx; i++)
				for (int j = 0; j < sy; j++)
				{
					float x0 = (float) box.minX + i, y0 = (float) box.minY + j;
					float u0 = (i % 3) / 3F, v0 = ((sy - 1 - j) % 3) / 3F;
					quad(vc, m, n, new float[][] { { x0, y0 + 1, z }, { x0, y0, z }, { x0 + 1, y0, z }, { x0 + 1, y0 + 1, z } }, u0, v0, rgb);
				}
		}
	}

	/** Draws both sides of a quad. */
	private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, float[][] c, float u0, float v0, int rgb)
	{
		float d = 1 / 3F;
		float[][] uv = { { u0, v0 }, { u0, v0 + d }, { u0 + d, v0 + d }, { u0 + d, v0 } };
		for (int i = 0; i < 4; i++)
			RenderUtil.vertex(vc, m, n, c[i][0], c[i][1], c[i][2], uv[i][0], uv[i][1], 0, 1, 0, rgb, 255, 0xF000F0);
		for (int i = 3; i >= 0; i--)
			RenderUtil.vertex(vc, m, n, c[i][0], c[i][1], c[i][2], uv[i][0], uv[i][1], 0, 1, 0, rgb, 255, 0xF000F0);
	}

	@Override
	public boolean shouldRenderOffScreen(ForcefieldBlockEntity te)
	{
		return true;
	}

	@Override
	public int getViewDistance()
	{
		return 128;
	}
}
