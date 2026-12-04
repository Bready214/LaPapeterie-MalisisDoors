package net.malisis.doors.client.render;

import static net.malisis.doors.block.GarageDoorBlock.INSET;
import static net.malisis.doors.block.GarageDoorBlock.THICKNESS;

import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.block.GarageDoorBlock;
import net.malisis.doors.block.GarageDoorBlock.Style;
import net.malisis.doors.blockentity.GarageDoorBlockEntity;
import net.malisis.doors.client.render.RenderUtil.FaceTex;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/**
 * Garage doors : the top block draws the whole column, in a local frame where the column goes from y = 0 to y = height, x 0..1 across
 * the opening and +z towards the inside of the garage. The leaf sits against the inner side of the block.
 * <ul>
 * <li>sectional : panels of half a block, hinged together, run in a vertical track, a curve and a horizontal track under the ceiling ;</li>
 * <li>tilt : one rigid leaf, its top slides inside along a rail while its bottom swings out and up (canopy) ;</li>
 * <li>roller : steel slats rolling up into a box above the opening, between two guide rails.</li>
 * </ul>
 * Glazed doors draw their leaf faces in a translucent pass, after the opaque parts.
 */
public class GarageDoorRenderer implements BlockEntityRenderer<GarageDoorBlockEntity>
{
	/** Centre plane of the closed leaf. */
	private static final float ZD = 1 - INSET - THICKNESS / 2;
	private static final float HT = THICKNESS / 2;
	/** Radius of the sectional track curve. */
	private static final float R = 0.32F;
	private static final float ARC = (float) (Math.PI / 2 * R);
	/** Part of the tilt leaf that stays inside when opened. */
	private static final float TILT_IN = 0.78F;
	/** Height of the roller box. */
	private static final float BOX = 0.3F;

	public GarageDoorRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	/** Textures of one door. */
	private record Tex(TextureAtlasSprite front, TextureAtlasSprite back, TextureAtlasSprite frontTop, TextureAtlasSprite backTop,
			TextureAtlasSprite frame)
	{
		static Tex of(Style style)
		{
			TextureAtlasSprite f = RenderUtil.sprite(MalisisDoors.rl("block/" + style.id));
			TextureAtlasSprite b = RenderUtil.sprite(MalisisDoors.rl("block/" + style.id + "_inside"));
			TextureAtlasSprite ft = style.topVariant ? RenderUtil.sprite(MalisisDoors.rl("block/" + style.id + "_top")) : f;
			TextureAtlasSprite bt = style.topVariant ? RenderUtil.sprite(MalisisDoors.rl("block/" + style.id + "_top_inside")) : b;
			return new Tex(f, b, ft, bt, RenderUtil.sprite(MalisisDoors.rl("block/garage_door_frame")));
		}
	}

	/** One drawing pass : faces of the leaf and opaque parts (rails, edges, box) ; either may be null to skip it. */
	private record Pass(VertexConsumer leaf, VertexConsumer solid, int light)
	{}

	@Override
	public void render(GarageDoorBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		if (!te.isTop())
			return;
		Style style = te.style();
		Set<GarageDoorBlockEntity> doors = te.getDoors();
		int n = doors.size();
		float p = te.progress(partialTick);
		float e = p * p * (3 - 2 * p);

		int light = RenderUtil.light(te.getLevel(), te.getBlockPos().above());
		for (GarageDoorBlockEntity d : doors)
			light = RenderUtil.maxLight(light, RenderUtil.light(te.getLevel(), d.getBlockPos()));

		Direction inside = GarageDoorBlock.inside(te.getDirection());
		float angle = (float) Math.atan2(inside.getStepX(), inside.getStepZ());
		//local +x in the world, to find the neighbor columns (rails are only drawn on the sides of the whole door)
		Direction right = Direction.getNearest(Math.cos(angle), 0, -Math.sin(angle));
		boolean railLeft = te.getDoor(right.getOpposite()) == null, railRight = te.getDoor(right) == null;

		Tex tex = Tex.of(style);
		pose.pushPose();
		pose.translate(0.5, 0, 0.5);
		pose.mulPose(Axis.YP.rotation(angle));
		pose.translate(-0.5, -(n - 1), -0.5);

		//opaque parts first : switching buffers ends the previous batch
		VertexConsumer solid = buffers.getBuffer(DoorRenderer.renderType(false));
		draw(style, new Pass(style.glazed ? null : solid, solid, light), tex, pose, n, e, railLeft, railRight);
		if (style.glazed)
			draw(style, new Pass(buffers.getBuffer(DoorRenderer.renderType(true)), null, light), tex, pose, n, e, railLeft, railRight);
		pose.popPose();
	}

	private void draw(Style style, Pass pass, Tex tex, PoseStack pose, int n, float e, boolean railLeft, boolean railRight)
	{
		switch (style.kind)
		{
			case SECTIONAL -> sectional(pass, tex, pose, n, e, railLeft, railRight);
			case TILT -> tilt(pass, tex, pose, n, e, railLeft, railRight);
			case ROLLER -> roller(pass, tex, pose, n, e, railLeft, railRight);
		}
	}

	//#region sectional
	/** Point of the sectional track at distance s from the floor : {y, z}. */
	private static float[] path(float s, int n)
	{
		float h = n;
		if (s <= h)
			return new float[] { s, ZD };
		if (s <= h + ARC)
		{
			float phi = (s - h) / R;
			return new float[] { h + R * (float) Math.sin(phi), ZD + R * (1 - (float) Math.cos(phi)) };
		}
		return new float[] { h + R, ZD + R + (s - h - ARC) };
	}

	/** Moves the pose to the chord of the track between s0 and s1 ; local +y follows the chord. Returns the chord length. */
	private static float chord(PoseStack pose, float s0, float s1, int n)
	{
		float[] a = path(s0, n), b = path(s1, n);
		float dy = b[0] - a[0], dz = b[1] - a[1];
		pose.translate(0, a[0], a[1]);
		pose.mulPose(Axis.XP.rotation((float) Math.atan2(dz, dy)));
		return (float) Math.sqrt(dy * dy + dz * dz);
	}

	private void sectional(Pass pass, Tex tex, PoseStack pose, int n, float e, boolean railLeft, boolean railRight)
	{
		float h = 0.5F;
		float travel = n + ARC + 0.04F;
		float d = e * travel;
		for (int i = 0; i < n * 2; i++)
		{
			int block = i / 2;
			boolean top = block == n - 1;
			float v0 = i % 2 == 0 ? 0.5F : 0, v1 = v0 + 0.5F;
			pose.pushPose();
			float len = chord(pose, i * h + d, (i + 1) * h + d, n);
			leafBox(pose, pass, 0, 0, 1, len, region(top ? tex.frontTop : tex.front, v0, v1), region(top ? tex.backTop : tex.back, v0, v1),
					tex.frame);
			pose.popPose();
		}
		if (pass.solid == null)
			return;
		//tracks : vertical, curve in 4 parts, horizontal as long as the door
		float end = 2 * n + ARC + 0.15F;
		float[] cuts = { 0, n, n + ARC / 4, n + ARC / 2, n + ARC * 3 / 4, n + ARC, end };
		for (int side = 0; side < 2; side++)
		{
			if (side == 0 ? !railLeft : !railRight)
				continue;
			float x0 = side == 0 ? 0 : 0.955F, x1 = x0 + 0.045F;
			for (int k = 0; k + 1 < cuts.length; k++)
			{
				pose.pushPose();
				float len = chord(pose, cuts[k], cuts[k + 1], n);
				solidBox(pose, pass, tex.frame, x0, -0.01F, HT + 0.005F, x1, len + 0.01F, HT + 0.06F);
				pose.popPose();
			}
			//rollers and hinge plates on the side of each panel
			for (int i = 0; i < n * 2; i++)
			{
				pose.pushPose();
				chord(pose, i * 0.5F + e * (n + ARC + 0.04F), (i + 1) * 0.5F + e * (n + ARC + 0.04F), n);
				float rx0 = side == 0 ? 0.045F : 0.905F;
				solidBox(pose, pass, tex.frame, rx0, 0.02F, HT, rx0 + 0.05F, 0.1F, HT + 0.03F);
				pose.popPose();
			}
		}
	}
	//#end

	//#region tilt
	private void tilt(Pass pass, Tex tex, PoseStack pose, int n, float e, boolean railLeft, boolean railRight)
	{
		double th = e * Math.PI / 2;
		float sin = (float) Math.sin(th), cos = (float) Math.cos(th);
		float drop = (HT + 0.02F) * sin;
		float by = n - n * cos - drop, bz = ZD - (1 - TILT_IN) * n * sin;
		pose.pushPose();
		pose.translate(0, by, bz);
		pose.mulPose(Axis.XP.rotation((float) th));
		for (int j = 0; j < n; j++)
		{
			boolean top = j == n - 1;
			leafBox(pose, pass, 0, j, 1, j + 1, FaceTex.full(top ? tex.frontTop : tex.front), FaceTex.full(top ? tex.backTop : tex.back),
					tex.frame);
		}
		pose.popPose();
		if (pass.solid == null)
			return;
		//top rail under the ceiling, and the arm linking the leaf (at a third of its height) to a pivot on the frame
		float armY = n * 2 / 3F;
		float ly = by + (n - n / 3F) * cos, lz = bz + (n - n / 3F) * sin;
		for (int side = 0; side < 2; side++)
		{
			if (side == 0 ? !railLeft : !railRight)
				continue;
			float x0 = side == 0 ? 0 : 0.955F, x1 = x0 + 0.045F;
			solidBox(pose, pass, tex.frame, x0, n - 0.06F, ZD - HT, x1, n - 0.01F, ZD + TILT_IN * n + 0.1F);
			//fixed pivot plate
			solidBox(pose, pass, tex.frame, x0, armY - 0.06F, ZD + HT, x1, armY + 0.06F, ZD + HT + 0.08F);
			//arm from the pivot to the leaf
			float py = armY, pz = ZD + HT + 0.04F;
			float dy = ly - py, dz = (lz + HT * cos) - pz;
			float len = (float) Math.sqrt(dy * dy + dz * dz);
			pose.pushPose();
			pose.translate(0, py, pz);
			pose.mulPose(Axis.XP.rotation((float) Math.atan2(dz, dy)));
			float ax0 = side == 0 ? 0.05F : 0.91F;
			solidBox(pose, pass, tex.frame, ax0, 0, -0.02F, ax0 + 0.04F, len, 0.02F);
			pose.popPose();
		}
	}
	//#end

	//#region roller
	private void roller(Pass pass, Tex tex, PoseStack pose, int n, float e, boolean railLeft, boolean railRight)
	{
		float top = n - BOX;
		float bar = 0.07F;
		float yb = e * (top - bar - 0.02F);
		float zt = HT * 0.7F;
		//slats : the texture moves with the curtain, cut where the curtain enters the box
		for (int k = 0; yb + k < top; k++)
		{
			float y0 = yb + k, y1 = Math.min(yb + k + 1, top);
			FaceTex f = new FaceTex(tex.front, 0, 1 - (y1 - y0), 1, 1, 0, false, false);
			FaceTex b = new FaceTex(tex.back, 0, 1 - (y1 - y0), 1, 1, 0, false, false);
			if (pass.leaf != null)
			{
				FaceTex[] faces = new FaceTex[6];
				faces[Direction.NORTH.get3DDataValue()] = f;
				faces[Direction.SOUTH.get3DDataValue()] = b;
				RenderUtil.box(pose, pass.leaf, 0, y0, ZD - zt, 1, y1, ZD + zt, faces, 0xFFFFFF, 255, pass.light);
			}
		}
		if (pass.solid == null)
			return;
		//bottom bar with its rubber seal, box, guide rails
		solidBox(pose, pass, tex.frame, 0.002F, yb, ZD - zt - 0.015F, 0.998F, yb + bar, ZD + zt + 0.015F);
		solidBox(pose, pass, tex.frame, 0, top, ZD - HT - 0.01F, 1, n, ZD + 0.42F);
		for (int side = 0; side < 2; side++)
		{
			if (side == 0 ? !railLeft : !railRight)
				continue;
			float x0 = side == 0 ? 0 : 0.94F, x1 = x0 + 0.06F;
			solidBox(pose, pass, tex.frame, x0, 0, ZD - zt - 0.035F, x1, top, ZD + zt + 0.035F);
		}
	}
	//#end

	//#region drawing
	private static FaceTex region(TextureAtlasSprite s, float v0, float v1)
	{
		return new FaceTex(s, 0, v0, 1, v1, 0, false, false);
	}

	/** Leaf part : outside face (-z) and inside face (+z) with the door textures, edges with the frame texture. */
	private static void leafBox(PoseStack pose, Pass pass, float x0, float y0, float x1, float y1, FaceTex front, FaceTex back,
			TextureAtlasSprite frame)
	{
		if (pass.leaf != null)
		{
			FaceTex[] faces = new FaceTex[6];
			faces[Direction.NORTH.get3DDataValue()] = front;
			faces[Direction.SOUTH.get3DDataValue()] = back;
			RenderUtil.box(pose, pass.leaf, x0, y0, -HT, x1, y1, HT, faces, 0xFFFFFF, 255, pass.light);
		}
		if (pass.solid != null)
		{
			FaceTex[] faces = RenderUtil.autoUV(frame, x0, y0, -HT, x1, y1, HT);
			faces[Direction.NORTH.get3DDataValue()] = null;
			faces[Direction.SOUTH.get3DDataValue()] = null;
			RenderUtil.box(pose, pass.solid, x0, y0, -HT, x1, y1, HT, faces, 0xFFFFFF, 255, pass.light);
		}
	}

	private static void solidBox(PoseStack pose, Pass pass, TextureAtlasSprite frame, float x0, float y0, float z0, float x1, float y1, float z1)
	{
		RenderUtil.box(pose, pass.solid, x0, y0, z0, x1, y1, z1, RenderUtil.autoUV(frame, x0, y0, z0, x1, y1, z1), 0xFFFFFF, 255, pass.light);
	}
	//#end

	@Override
	public boolean shouldRenderOffScreen(GarageDoorBlockEntity te)
	{
		return true;
	}

	@Override
	public int getViewDistance()
	{
		return 96;
	}
}
