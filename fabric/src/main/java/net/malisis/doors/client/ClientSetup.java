package net.malisis.doors.client;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.client.render.BigDoorRenderer;
import net.malisis.doors.client.render.DoorRenderer;
import net.malisis.doors.client.render.FenceGateRenderer;
import net.malisis.doors.client.render.ForcefieldRenderer;
import net.malisis.doors.client.render.GarageDoorRenderer;
import net.malisis.doors.client.render.HitechDoorRenderer;
import net.malisis.doors.client.render.ObjModel;
import net.malisis.doors.client.render.RustyHatchRenderer;
import net.malisis.doors.client.render.RustyLadderRenderer;
import net.malisis.doors.client.render.TrapDoorRenderer;
import net.malisis.doors.client.screen.DoorFactoryScreen;
import net.malisis.doors.item.ForcefieldItem;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDItems;
import net.malisis.doors.registry.MDMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class ClientSetup implements net.fabricmc.api.ClientModInitializer
{
	@Override
	public void onInitializeClient()
	{
		registerRenderers();
		DoorKeys.init();
		ClientHooks.registerItemRenderers();
		net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES).registerReloadListener(new net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener()
		{
			@Override
			public net.minecraft.resources.ResourceLocation getFabricId()
			{
				return MalisisDoors.rl("obj_cache");
			}

			@Override
			public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager rm)
			{
				ObjModel.clearCache();
			}
		});
		{
			MenuScreens.register(MDMenus.DOOR_FACTORY.get(), DoorFactoryScreen::new);
			//forcefield controller icon : 0 normal, 0.25 waiting for second corner, 0.5 invalid, 0.75 valid
			ItemProperties.register(MDItems.FORCEFIELD_CONTROLLER.get(), MalisisDoors.rl("state"), (stack, level, entity, seed) -> {
				if (!ForcefieldItem.isStartSet(stack))
					return 0;
				HitResult hit = Minecraft.getInstance().hitResult;
				if (!(hit instanceof BlockHitResult bhr) || hit.getType() != HitResult.Type.BLOCK)
					return 0.25F;
				BlockPos pos = bhr.getBlockPos().relative(bhr.getDirection());
				AABB aabb = ForcefieldItem.getBoundingBox(ForcefieldItem.getStartPosition(stack), pos);
				int size = ForcefieldItem.getDoorSize(aabb);
				if (size <= 0 || ForcefieldItem.getEnergy(stack) < size * 20)
					return 0.5F;
				return 0.75F;
			});
		}
	}

	private static void registerRenderers()
	{
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.DOOR.get(), DoorRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.SALOON_DOOR.get(), DoorRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.CUSTOM_DOOR.get(), DoorRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.TRAPDOOR.get(), TrapDoorRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.FENCE_GATE.get(), FenceGateRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.GARAGE_DOOR.get(), GarageDoorRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.BIG_DOOR.get(), BigDoorRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.RUSTY_HATCH.get(), RustyHatchRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.RUSTY_LADDER.get(), RustyLadderRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.HITECH_DOOR.get(), HitechDoorRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(MDBlockEntities.FORCEFIELD.get(), ForcefieldRenderer::new);
	}

}
