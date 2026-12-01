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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = MalisisDoors.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup
{
	private ClientSetup()
	{}

	@SubscribeEvent
	public static void clientSetup(FMLClientSetupEvent event)
	{
		event.enqueueWork(() -> {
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
		});
	}

	@SubscribeEvent
	public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
	{
		event.registerBlockEntityRenderer(MDBlockEntities.DOOR.get(), DoorRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.SALOON_DOOR.get(), DoorRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.CUSTOM_DOOR.get(), DoorRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.TRAPDOOR.get(), TrapDoorRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.FENCE_GATE.get(), FenceGateRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.GARAGE_DOOR.get(), GarageDoorRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.BIG_DOOR.get(), BigDoorRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.RUSTY_HATCH.get(), RustyHatchRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.RUSTY_LADDER.get(), RustyLadderRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.HITECH_DOOR.get(), HitechDoorRenderer::new);
		event.registerBlockEntityRenderer(MDBlockEntities.FORCEFIELD.get(), ForcefieldRenderer::new);
	}

	@SubscribeEvent
	public static void reloadListeners(RegisterClientReloadListenersEvent event)
	{
		event.registerReloadListener((ResourceManagerReloadListener) rm -> ObjModel.clearCache());
	}
}
