package net.malisis.doors.client.render;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.anim.Part;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

/**
 * Small immediate-mode drawing helpers replacing MalisisCore's renderer (boxes with per face textures, OBJ meshes).
 */
public final class RenderUtil
{
	private RenderUtil()
	{}

	/** Texture of one face : sprite + uv rectangle (0..1 of the sprite) + rotation (quarter turns) + flips. */
	public record FaceTex(TextureAtlasSprite sprite, float u0, float v0, float u1, float v1, int rotation, boolean flipU, boolean flipV)
	{
		public static FaceTex full(TextureAtlasSprite s)
		{
			return new FaceTex(s, 0, 0, 1, 1, 0, false, false);
		}

		public FaceTex flip(boolean fu, boolean fv)
		{
			return new FaceTex(sprite, u0, v0, u1, v1, rotation, fu != flipU, fv != flipV);
		}

		public FaceTex rotate(int r)
		{
			return new FaceTex(sprite, u0, v0, u1, v1, (rotation + r) & 3, flipU, flipV);
		}

		public FaceTex region(float a0, float b0, float a1, float b1)
		{
			return new FaceTex(sprite, a0, b0, a1, b1, rotation, flipU, flipV);
		}
	}

	public static TextureAtlasSprite sprite(ResourceLocation rl)
	{
		return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(rl);
	}

	/** Texture used to draw a block state (its particle texture, like MalisisCore's Icon.from(state)). */
	public static TextureAtlasSprite sprite(BlockState state)
	{
		return Minecraft.getInstance().getBlockRenderer().getBlockModel(state).getParticleIcon(ModelData.EMPTY);
	}

	public static int color(BlockState state, BlockAndTintGetter level, BlockPos pos)
	{
		if (state.is(Blocks.GRASS_BLOCK))
			return 0xFFFFFF;
		int c = Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0);
		return c == -1 ? 0xFFFFFF : c;
	}

	public static int light(BlockAndTintGetter level, BlockPos pos)
	{
		return level != null ? LevelRenderer.getLightColor(level, pos) : 0xF000F0;
	}

	public static int maxLight(int a, int b)
	{
		int block = Math.max(a & 0xFFFF, b & 0xFFFF);
		int sky = Math.max(a >>> 16, b >>> 16);
		return block | sky << 16;
	}

	/** Applies a part matrix (expressed around the block center) to the pose stack. */
	public static void applyPart(PoseStack pose, Part part)
	{
		pose.translate(0.5, 0.5, 0.5);
		pose.mulPoseMatrix(part.matrix);
		pose.translate(-0.5, -0.5, -0.5);
	}

	/** UVs computed from the vertex positions (MalisisCore's interpolateUV / vanilla auto UV). */
	public static FaceTex autoUV(TextureAtlasSprite s, Direction face, float x0, float y0, float z0, float x1, float y1, float z1)
	{
		float fy0 = frac(y0, y1, true), fy1 = frac(y0, y1, false);
		return switch (face)
		{
			case NORTH -> new FaceTex(s, 1 - frac(x0, x1, false), 1 - fy1, 1 - frac(x0, x1, true), 1 - fy0, 0, false, false);
			case SOUTH -> new FaceTex(s, frac(x0, x1, true), 1 - fy1, frac(x0, x1, false), 1 - fy0, 0, false, false);
			case WEST -> new FaceTex(s, frac(z0, z1, true), 1 - fy1, frac(z0, z1, false), 1 - fy0, 0, false, false);
			case EAST -> new FaceTex(s, 1 - frac(z0, z1, false), 1 - fy1, 1 - frac(z0, z1, true), 1 - fy0, 0, false, false);
			case UP -> new FaceTex(s, frac(x0, x1, true), frac(z0, z1, true), frac(x0, x1, false), frac(z0, z1, false), 0, false, false);
			case DOWN -> new FaceTex(s, frac(x0, x1, true), 1 - frac(z0, z1, false), frac(x0, x1, false), 1 - frac(z0, z1, true), 0, false, false);
		};
	}

	/** Position of a coordinate inside its block, keeping 1 for the max side of a full block. */
	private static float frac(float a, float b, boolean min)
	{
		float base = (float) Math.floor(Math.min(a, b) + 1.0E-4);
		float v = (min ? a : b) - base;
		return Math.max(0, Math.min(1, v));
	}

	public static FaceTex[] autoUV(TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1, float z1)
	{
		FaceTex[] t = new FaceTex[6];
		for (Direction d : Direction.values())
			t[d.get3DDataValue()] = autoUV(s, d, x0, y0, z0, x1, y1, z1);
		return t;
	}

	/**
	 * Draws a box. faces is indexed by {@link Direction#get3DDataValue()} (DOWN, UP, NORTH, SOUTH, WEST, EAST); null faces are skipped.
	 */
	public static void box(PoseStack pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, FaceTex[] faces,
			int rgb, int alpha, int light)
	{
		for (Direction d : Direction.values())
		{
			FaceTex t = faces[d.get3DDataValue()];
			if (t == null)
				continue;
			float[][] c = corners(d, x0, y0, z0, x1, y1, z1);
			quad(pose, vc, c, t, d.getStepX(), d.getStepY(), d.getStepZ(), rgb, alpha, light);
		}
	}

	/** Corners of a face, ordered top-left, bottom-left, bottom-right, top-right as seen from outside. */
	private static float[][] corners(Direction d, float x0, float y0, float z0, float x1, float y1, float z1)
	{
		return switch (d)
		{
			case NORTH -> new float[][] { { x1, y1, z0 }, { x1, y0, z0 }, { x0, y0, z0 }, { x0, y1, z0 } };
			case SOUTH -> new float[][] { { x0, y1, z1 }, { x0, y0, z1 }, { x1, y0, z1 }, { x1, y1, z1 } };
			case WEST -> new float[][] { { x0, y1, z0 }, { x0, y0, z0 }, { x0, y0, z1 }, { x0, y1, z1 } };
			case EAST -> new float[][] { { x1, y1, z1 }, { x1, y0, z1 }, { x1, y0, z0 }, { x1, y1, z0 } };
			case UP -> new float[][] { { x0, y1, z0 }, { x0, y1, z1 }, { x1, y1, z1 }, { x1, y1, z0 } };
			case DOWN -> new float[][] { { x0, y0, z1 }, { x0, y0, z0 }, { x1, y0, z0 }, { x1, y0, z1 } };
		};
	}

	private static void quad(PoseStack pose, VertexConsumer vc, float[][] c, FaceTex t, float nx, float ny, float nz, int rgb, int alpha,
			int light)
	{
		float u0 = t.flipU() ? t.u1() : t.u0(), u1 = t.flipU() ? t.u0() : t.u1();
		float v0 = t.flipV() ? t.v1() : t.v0(), v1 = t.flipV() ? t.v0() : t.v1();
		float[][] uv = { { u0, v0 }, { u0, v1 }, { u1, v1 }, { u1, v0 } };
		int r = t.rotation() & 3;
		Matrix4f m = pose.last().pose();
		Matrix3f n = pose.last().normal();
		for (int i = 0; i < 4; i++)
		{
			float[] p = c[i];
			float[] tc = uv[(i + r) & 3];
			vertex(vc, m, n, p[0], p[1], p[2], t.sprite().getU(tc[0] * 16), t.sprite().getV(tc[1] * 16), nx, ny, nz, rgb, alpha, light);
		}
	}

	public static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z, float u, float v, float nx, float ny, float nz,
			int rgb, int alpha, int light)
	{
		vc.vertex(m, x, y, z).color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
				.uv2(light).normal(n, nx, ny, nz).endVertex();
	}

	/** Draws an OBJ group with the given sprite. */
	public static void obj(PoseStack pose, VertexConsumer vc, ObjModel.Group group, TextureAtlasSprite s, int rgb, int alpha, int light)
	{
		if (group == null)
			return;
		Matrix4f m = pose.last().pose();
		Matrix3f n = pose.last().normal();
		for (ObjModel.Face f : group.faces())
		{
			float[][] v = f.vertices();
			Vector3f normal = f.normal();
			int count = v.length;
			//fan triangulation into quads (triangles are degenerate quads)
			for (int i = 1; i + 1 < count; i += 2)
			{
				int a = 0, b = i, c = i + 1, d = Math.min(i + 2, count - 1);
				for (int idx : new int[] { a, b, c, d })
				{
					float[] p = v[idx];
					vertex(vc, m, n, p[0], p[1], p[2], s.getU(p[3] * 16), s.getV(p[4] * 16), normal.x, normal.y, normal.z, rgb, alpha, light);
				}
			}
		}
	}
}
