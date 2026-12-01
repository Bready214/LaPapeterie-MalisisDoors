package net.malisis.doors.client.render;

import static net.malisis.doors.movement.IDoorMovement.DOOR_WIDTH;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.anim.Model;
import net.malisis.doors.item.CustomDoorItem;
import net.malisis.doors.registry.MDItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** 3D items : custom door, reinforced door, hi-tech door, rusty ladder and rusty handle. */
public class MDItemRenderer extends BlockEntityWithoutLevelRenderer
{
	private final Model doorModel = new Model("bottom", "top");

	public MDItemRenderer()
	{
		super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
	{
		Item item = stack.getItem();
		VertexConsumer vc = buffers.getBuffer(DoorRenderer.renderType(false));
		pose.pushPose();
		if (item == MDItems.CUSTOM_DOOR.get())
		{
			BlockState[] mats = CustomDoorItem.readMaterials(stack.getTag());
			doorModel.reset();
			pose.translate(0.5, 0, 0.5);
			pose.scale(0.5F, 0.5F, 0.5F);
			pose.translate(-0.5, 0, -DOOR_WIDTH / 2);
			DoorRenderer.renderCustom(pose, buffers, doorModel, mats[0], mats[1], mats[2], null, light, light);
		}
		else if (item == MDItems.VERTICAL_HATCH.get())
		{
			ObjModel obj = ObjModel.get("vertical_hatch");
			TextureAtlasSprite s = RenderUtil.sprite(MalisisDoors.rl("block/vertical_hatch"));
			pose.translate(0.5, 0, 0.5);
			pose.scale(0.5F, 0.5F, 0.5F);
			pose.translate(-0.5, 0, -DOOR_WIDTH / 2);
			RenderUtil.obj(pose, vc, obj.group("frame"), s, 0xFFFFFF, 255, light);
			RenderUtil.obj(pose, vc, obj.group("door"), s, 0xFFFFFF, 255, light);
			RenderUtil.obj(pose, vc, obj.group("handle"), s, 0xFFFFFF, 255, light);
		}
		else if (item == MDItems.HITECH_DOOR.get())
		{
			ObjModel obj = ObjModel.get("hitechdoor");
			TextureAtlasSprite s = RenderUtil.sprite(MalisisDoors.rl("block/hitechdoor"));
			pose.translate(0.5, 0.2, 0.5);
			pose.scale(0.3F, 0.3F, 0.3F);
			pose.translate(-0.5, 0, -0.5);
			for (ObjModel.Group g : obj.groups())
				RenderUtil.obj(pose, vc, g, s, 0xFFFFFF, 255, light);
		}
		else if (item == MDItems.RUSTY_LADDER.get())
		{
			ObjModel obj = ObjModel.get("rusty_hatch");
			TextureAtlasSprite s = RenderUtil.sprite(MalisisDoors.rl("block/rusty_hatch_handle"));
			pose.translate(-1.4375, 0, 0);
			RenderUtil.obj(pose, vc, obj.group("ladder"), s, 0xFFFFFF, 255, light);
		}
		else if (item == MDItems.RUSTY_HANDLE.get())
		{
			ObjModel obj = ObjModel.get("rusty_hatch");
			TextureAtlasSprite s = RenderUtil.sprite(MalisisDoors.rl("block/rusty_hatch_handle"));
			pose.translate(0.5, 0.5, 0.5);
			pose.scale(1.5F, 1.5F, 1.5F);
			pose.translate(-1, -0.06, -0.99);
			RenderUtil.obj(pose, vc, obj.group("handle"), s, 0xFFFFFF, 255, light);
		}
		pose.popPose();
	}
}
