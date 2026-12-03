package net.malisis.doors.client.render;

import static net.malisis.doors.movement.IDoorMovement.DOOR_WIDTH;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.anim.Animation;
import net.malisis.doors.anim.Model;
import net.malisis.doors.anim.Part;
import net.malisis.doors.block.IDescriptorProvider;
import net.malisis.doors.block.SaloonDoorBlock;
import net.malisis.doors.blockentity.CustomDoorBlockEntity;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.client.render.RenderUtil.FaceTex;
import net.malisis.doors.registry.MDBlocks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders every two blocks high door : regular doors, curtains, custom doors, saloon doors and reinforced doors
 * (port of DoorRenderer, CustomDoorRenderer, SaloonDoorRenderer and VerticalHatchRenderer).
 */
public class DoorRenderer implements BlockEntityRenderer<DoorBlockEntity>
{
	private final Model model = new Model("bottom", "top");

	public DoorRenderer(BlockEntityRendererProvider.Context ctx)
	{}

	public static RenderType renderType(boolean translucent)
	{
		return translucent ? RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS)
				: RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
	}

	/** Same rotations as MalisisDoors DoorRenderer.setup(). */
	public static void setupDirection(Model model, Direction direction)
	{
		if (direction == Direction.NORTH)
			model.rotate(180, 0, 1, 0);
		if (direction == Direction.WEST)
			model.rotate(-90, 0, 1, 0);
		if (direction == Direction.EAST)
			model.rotate(90, 0, 1, 0);
	}

	@Override
	public void render(DoorBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay)
	{
		BlockState state = te.getBlockState();
		Block block = state.getBlock();
		if (!te.isLowerHalf(state))
			return;

		model.reset();
		setupDirection(model, te.getDirection());
		if (te.isCentered())
			model.translate(0, 0, 0.5F - DOOR_WIDTH / 2);
		if (block instanceof SaloonDoorBlock && !te.isHingeLeft())
			model.rotate(180, 0, 1, 0);

		boolean vertical = block == MDBlocks.VERTICAL_HATCH.get();
		boolean saloon = block instanceof SaloonDoorBlock;
		Model animated = model;
		Model objModel = null;
		if (vertical || saloon)
		{
			//OBJ doors : same setup applied to the obj parts
			objModel = vertical ? new Model("frame", "door", "handle") : new Model("door");
			Part ref = model.get("bottom");
			for (Part p : objModel.parts())
				p.matrix.set(ref.matrix);
			animated = objModel;
		}

		if (te.getMovement() != null)
		{
			Animation[] anims = te.getMovement().getAnimations(te, animated);
			Animation.animateAll(anims, te.isMoving() ? te.getElapsed(partialTick) : 10000);
		}
		if (vertical)
		{
			//the frame doesn't move
			objModel.get("frame").matrix.set(model.get("bottom").matrix);
		}

		int lightBottom = RenderUtil.light(te.getLevel(), te.getBlockPos());
		int lightTop = RenderUtil.light(te.getLevel(), te.getBlockPos().above());

		if (vertical)
		{
			renderObj(objModel, "vertical_hatch", ((IDescriptorProvider) block).getDescriptor(), pose, buffers, lightBottom, lightTop, false);
			return;
		}
		if (saloon)
		{
			renderObj(objModel, "saloon_door", ((IDescriptorProvider) block).getDescriptor(), pose, buffers, lightBottom, lightTop, true);
			return;
		}

		if (te instanceof CustomDoorBlockEntity custom)
		{
			renderCustom(pose, buffers, model, custom.getFrame(), custom.getTop(), custom.getBottom(), te, lightBottom, lightTop);
			return;
		}

		DoorDescriptor desc = ((IDescriptorProvider) block).getDescriptor();
		if (desc.model != null)
		{
			renderModel(pose, buffers, model, desc, te.isHingeLeft(), lightBottom, lightTop);
			return;
		}
		VertexConsumer vc = buffers.getBuffer(renderType(desc.isTranslucent() || model.get("bottom").alpha < 255));
		drawDoorPart(pose, vc, model.get("bottom"), desc, false, te.isHingeLeft(), lightBottom);
		drawDoorPart(pose, vc, model.get("top"), desc, true, te.isHingeLeft(), lightTop);
	}

	private void renderObj(Model obj, String name, DoorDescriptor desc, PoseStack pose, MultiBufferSource buffers, int lightBottom, int lightTop,
			boolean saloon)
	{
		ObjModel m = ObjModel.get(name);
		TextureAtlasSprite s = RenderUtil.sprite(desc.upperTexture);
		VertexConsumer vc = buffers.getBuffer(renderType(false));
		int light = RenderUtil.maxLight(lightBottom, lightTop);
		if (saloon)
		{
			Part p = obj.get("door");
			pose.pushPose();
			RenderUtil.applyPart(pose, p);
			for (ObjModel.Group g : m.groups())
				RenderUtil.obj(pose, vc, g, s, 0xFFFFFF, p.alpha, light);
			pose.popPose();
			return;
		}
		for (Part p : obj.parts())
		{
			if (p.hidden)
				continue;
			pose.pushPose();
			RenderUtil.applyPart(pose, p);
			RenderUtil.obj(pose, vc, m.group(p.name), s, 0xFFFFFF, p.alpha, light);
			pose.popPose();
		}
	}

	/**
	 * Draws a 3D door (both blocks) from its OBJ model : the "bottom" and "top" groups follow the matching parts, so every movement
	 * (split doors included) works. Models are built with the hinge on the right (x = 0) : they are mirrored for left hinged doors.
	 * No culling, so the mirrored faces stay visible ; translucent for the glass.
	 */
	public static void renderModel(PoseStack pose, MultiBufferSource buffers, Model model, DoorDescriptor desc, boolean hingeLeft, int lightBottom,
			int lightTop)
	{
		ObjModel m = ObjModel.get(desc.model);
		TextureAtlasSprite s = RenderUtil.sprite(desc.upperTexture);
		VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
		for (String half : new String[] { "bottom", "top" })
		{
			Part part = model.get(half);
			ObjModel.Group g = m.group(half);
			if (g == null || part.hidden || part.alpha <= 0)
				continue;
			pose.pushPose();
			RenderUtil.applyPart(pose, part);
			if (hingeLeft)
			{
				pose.translate(1, 0, 0);
				pose.scale(-1, 1, 1);
			}
			RenderUtil.obj(pose, vc, g, s, 0xFFFFFF, part.alpha, half.equals("top") ? lightTop : lightBottom);
			pose.popPose();
		}
	}

	/** Draws one half of a regular door, with MalisisDoors' DoorIconProvider texture layout. */
	public static void drawDoorPart(PoseStack pose, VertexConsumer vc, Part part, DoorDescriptor desc, boolean top, boolean hingeLeft, int light)
	{
		if (part.hidden || part.alpha <= 0)
			return;
		pose.pushPose();
		RenderUtil.applyPart(pose, part);
		float y = top ? 1 : 0;
		RenderUtil.box(pose, vc, 0, y, 0, 1, y + 1, DOOR_WIDTH * 0.995F, doorFaces(desc, top, hingeLeft), 0xFFFFFF, part.alpha, light);
		pose.popPose();
	}

	public static FaceTex[] doorFaces(DoorDescriptor desc, boolean top, boolean hingeLeft)
	{
		TextureAtlasSprite front = RenderUtil.sprite(top ? desc.upperTexture : desc.lowerTexture != null ? desc.lowerTexture : desc.upperTexture);
		TextureAtlasSprite side = desc.sideTexture != null ? RenderUtil.sprite(desc.sideTexture) : null;
		float w = 3F / 16F;

		FaceTex frontTex = FaceTex.full(front);
		FaceTex[] strips = new FaceTex[5];
		for (int i = 0; i < 5; i++)
			strips[i] = side != null ? new FaceTex(side, i * w, 0, (i + 1) * w, 1, 0, false, false)
					: new FaceTex(front, i == 0 ? 1 - w : 0, 0, i == 0 ? 1 : w, 1, 0, false, false);

		FaceTex upDown = strips[0].rotate(1);
		FaceTex west = top ? strips[1] : strips[3];
		FaceTex east = top ? strips[2] : strips[4];
		if (!hingeLeft)
		{
			FaceTex tmp = west;
			west = east;
			east = tmp;
		}
		FaceTex[] t = new FaceTex[6];
		t[Direction.DOWN.get3DDataValue()] = top ? null : upDown.flip(false, hingeLeft);
		t[Direction.UP.get3DDataValue()] = top ? upDown.flip(false, hingeLeft) : null;
		//box() maps u=0 to the viewer's left on each face, i.e. x1 on NORTH and x0 on SOUTH : the two faces need opposite flips
		//so that the hinge column of the texture stays on the hinge edge from both sides (like the vanilla door models)
		t[Direction.NORTH.get3DDataValue()] = frontTex.flip(!hingeLeft, false);
		t[Direction.SOUTH.get3DDataValue()] = frontTex.flip(hingeLeft, false);
		t[Direction.WEST.get3DDataValue()] = west;
		t[Direction.EAST.get3DDataValue()] = east;
		return t;
	}

	/** Custom door : frame + material panels (port of CustomDoorRenderer). */
	public static void renderCustom(PoseStack pose, MultiBufferSource buffers, Model model, BlockState frame, BlockState top, BlockState bottom,
			DoorBlockEntity te, int lightBottom, int lightTop)
	{
		VertexConsumer vc = buffers.getBuffer(renderType(true));
		TextureAtlasSprite fs = RenderUtil.sprite(frame);
		TextureAtlasSprite ts = RenderUtil.sprite(top);
		TextureAtlasSprite bs = RenderUtil.sprite(bottom);
		int fc = te != null ? RenderUtil.color(frame, te.getLevel(), te.getBlockPos()) : 0xFFFFFF;
		int tc = te != null ? RenderUtil.color(top, te.getLevel(), te.getBlockPos()) : 0xFFFFFF;
		int bc = te != null ? RenderUtil.color(bottom, te.getLevel(), te.getBlockPos()) : 0xFFFFFF;
		float w = 1 / 8F;
		float d = DOOR_WIDTH * 0.995F;

		for (int half = 0; half < 2; half++)
		{
			boolean isTop = half == 1;
			Part part = model.get(isTop ? "top" : "bottom");
			if (part.hidden || part.alpha <= 0)
				continue;
			int light = isTop ? lightTop : lightBottom;
			int a = part.alpha;
			float y = isTop ? 1 : 0;
			pose.pushPose();
			RenderUtil.applyPart(pose, part);
			//frame sides
			RenderUtil.box(pose, vc, 0, y, 0, w, y + 1, d, RenderUtil.autoUV(fs, 0, y, 0, w, y + 1, d), fc, a, light);
			RenderUtil.box(pose, vc, 1 - w, y, 0, 1, y + 1, d, RenderUtil.autoUV(fs, 1 - w, y, 0, 1, y + 1, d), fc, a, light);
			//horizontal frame (bottom for the lower half, top for the upper half)
			float hy0 = isTop ? y + 1 - w : y, hy1 = hy0 + w;
			FaceTex[] h = RenderUtil.autoUV(fs, w, hy0, 0, 1 - w, hy1, d);
			h[Direction.WEST.get3DDataValue()] = null;
			h[Direction.EAST.get3DDataValue()] = null;
			RenderUtil.box(pose, vc, w, hy0, 0, 1 - w, hy1, d, h, fc, a, light);
			//material
			float my0 = isTop ? y : y + w, my1 = isTop ? y + 1 - w : y + 1;
			float mz0 = DOOR_WIDTH * 0.2F, mz1 = DOOR_WIDTH * 0.8F;
			FaceTex[] m = RenderUtil.autoUV(isTop ? ts : bs, w, my0, mz0, 1 - w, my1, mz1);
			m[Direction.WEST.get3DDataValue()] = null;
			m[Direction.EAST.get3DDataValue()] = null;
			m[Direction.DOWN.get3DDataValue()] = null;
			if (isTop)
				m[Direction.UP.get3DDataValue()] = null;
			RenderUtil.box(pose, vc, w, my0, mz0, 1 - w, my1, mz1, m, isTop ? tc : bc, a, light);
			pose.popPose();
		}
	}

	@Override
	public int getViewDistance()
	{
		return 96;
	}
}
