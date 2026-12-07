package net.malisis.doors;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.malisis.doors.registry.MDBlocks;
import net.malisis.doors.registry.MDItems;
import net.malisis.doors.registry.Wood;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Replaces vanilla doors, trapdoors and fence gates with their animated versions (MalisisDoors used to replace the vanilla blocks).
 * <ul>
 * <li>placing a vanilla item places the animated block (the vanilla item is consumed)</li>
 * <li>right clicking an existing vanilla block converts it, then toggles it</li>
 * <li>animated blocks drop the vanilla items</li>
 * </ul>
 */
public final class VanillaDoors
{
	private static Map<Item, Supplier<Item>> itemMap;
	private static Map<Block, Supplier<? extends Block>> blockMap;

	private VanillaDoors()
	{}

	private static void init()
	{
		if (itemMap != null)
			return;
		itemMap = new HashMap<>();
		blockMap = new HashMap<>();
		for (Wood w : Wood.values())
		{
			itemMap.put(w.door.asItem(), MDItems.WOOD_DOORS.get(w));
			itemMap.put(w.trapdoor.asItem(), MDItems.WOOD_TRAPDOORS.get(w));
			itemMap.put(w.fenceGate.asItem(), MDItems.WOOD_FENCE_GATES.get(w));
			blockMap.put(w.door, MDBlocks.WOOD_DOORS.get(w));
			blockMap.put(w.trapdoor, MDBlocks.WOOD_TRAPDOORS.get(w));
			blockMap.put(w.fenceGate, MDBlocks.WOOD_FENCE_GATES.get(w));
		}
		itemMap.put(Items.IRON_DOOR, MDItems.IRON_DOOR);
		itemMap.put(Items.IRON_TRAPDOOR, MDItems.IRON_TRAPDOOR);
		blockMap.put(Blocks.IRON_DOOR, MDBlocks.IRON_DOOR);
		blockMap.put(Blocks.IRON_TRAPDOOR, MDBlocks.IRON_TRAPDOOR);
	}

	static void init0()
	{
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((p, l, h, hit) -> onRightClickBlock(p, l, h, hit));
	}

	public static InteractionResult onRightClickBlock(Player player, Level level, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hitVec)
	{
		if (!MDConfig.MODIFY_VANILLA_DOORS.get() || player.isSpectator())
			return InteractionResult.PASS;
		init();
		BlockPos pos = hitVec.getBlockPos();
		BlockState state = level.getBlockState(pos);

		//right click on a vanilla door : convert it, then let the animated block handle the click
		Supplier<? extends Block> animated = blockMap.get(state.getBlock());
		if (animated != null && !(player.isSecondaryUseActive() && !player.getMainHandItem().isEmpty()))
		{
			if (!level.isClientSide)
			{
				convert(level, pos, state, animated.get());
				BlockState converted = level.getBlockState(pos);
				if (converted.getBlock() == animated.get())
					converted.use(level, player, hand, hitVec);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		//placing a vanilla item : use the animated item instead, with the same stack
		ItemStack stack = player.getItemInHand(hand);
		Supplier<Item> replacement = itemMap.get(stack.getItem());
		if (replacement == null)
			return InteractionResult.PASS;
		//let the clicked block react first (e.g. opening a chest) unless sneaking
		BlockState clicked = level.getBlockState(pos);
		if (!player.isSecondaryUseActive() && clicked.getMenuProvider(level, pos) != null)
			return InteractionResult.PASS;
		InteractionResult result = replacement.get().useOn(new UseOnContext(player, hand, hitVec));
		return result.consumesAction() ? result : InteractionResult.PASS;
	}

	public static void convert(Level level, BlockPos pos, BlockState state, Block animated)
	{
		if (state.getBlock() instanceof DoorBlock)
		{
			BlockPos lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
			BlockState lowerState = level.getBlockState(lower);
			BlockState upperState = level.getBlockState(lower.above());
			if (!(lowerState.getBlock() instanceof DoorBlock) || !(upperState.getBlock() instanceof DoorBlock))
				return;
			int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
			level.setBlock(lower.above(), copy(upperState, animated.defaultBlockState()), flags);
			level.setBlock(lower, copy(lowerState, animated.defaultBlockState()), flags);
		}
		else
			level.setBlock(pos, copy(state, animated.defaultBlockState()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static BlockState copy(BlockState from, BlockState to)
	{
		for (Property p : from.getProperties())
			if (to.hasProperty(p))
				to = to.setValue(p, from.getValue(p));
		return to;
	}
}
