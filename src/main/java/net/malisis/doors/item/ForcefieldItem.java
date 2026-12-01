package net.malisis.doors.item;

import java.util.List;

import net.malisis.doors.blockentity.ForcefieldBlockEntity;
import net.malisis.doors.multiblock.MultiblockHelper;
import net.malisis.doors.registry.MDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

/**
 * Forcefield controller : click two corners to create a forcefield. Right click a forcefield to toggle it, sneak + right click to
 * remove it. Uses energy that slowly recharges.
 */
public class ForcefieldItem extends Item
{
	public static final int MAX_ENERGY = 2000;

	public ForcefieldItem(Properties props)
	{
		super(props.stacksTo(1));
	}

	public static int getEnergy(ItemStack stack)
	{
		return stack.getTag() != null ? stack.getTag().getInt("energy") : 0;
	}

	public static void setEnergy(ItemStack stack, int energy)
	{
		stack.getOrCreateTag().putInt("energy", Math.max(0, Math.min(MAX_ENERGY, energy)));
	}

	public static void drainEnergy(ItemStack stack, int energy)
	{
		setEnergy(stack, getEnergy(stack) - energy);
	}

	public static boolean isStartSet(ItemStack stack)
	{
		return stack.getTag() != null && stack.getTag().contains("start");
	}

	public static BlockPos getStartPosition(ItemStack stack)
	{
		return BlockPos.of(stack.getOrCreateTag().getLong("start"));
	}

	private static InteractionResult clearStart(ItemStack stack)
	{
		CompoundTag tag = stack.getOrCreateTag();
		tag.remove("start");
		tag.remove("time");
		return InteractionResult.SUCCESS;
	}

	public static AABB getBoundingBox(BlockPos start, BlockPos end)
	{
		return new AABB(Math.min(start.getX(), end.getX()), Math.min(start.getY(), end.getY()), Math.min(start.getZ(), end.getZ()),
				Math.max(start.getX(), end.getX()) + 1, Math.max(start.getY(), end.getY()) + 1, Math.max(start.getZ(), end.getZ()) + 1);
	}

	public static int getDoorSize(AABB aabb)
	{
		int dx = (int) aabb.getXsize(), dy = (int) aabb.getYsize(), dz = (int) aabb.getZsize();
		if (dx == 1 && dz != 1)
			return dy * dz;
		else if (dy == 1)
			return dx * dz;
		else if (dz == 1 && dx != 1)
			return dx * dy;
		return -1;
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx)
	{
		Level level = ctx.getLevel();
		ItemStack stack = ctx.getItemInHand();
		Player player = ctx.getPlayer();
		BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
		if (level.isClientSide)
			return InteractionResult.SUCCESS;

		if (!isStartSet(stack))
		{
			stack.getOrCreateTag().putLong("start", pos.asLong());
			stack.getOrCreateTag().putLong("time", level.getGameTime());
			return InteractionResult.SUCCESS;
		}

		AABB aabb = getBoundingBox(getStartPosition(stack), pos);
		BlockPos origin = BlockPos.containing(aabb.minX, aabb.minY, aabb.minZ);
		int size = getDoorSize(aabb);
		if (size <= 0 || getEnergy(stack) < size * 20)
			return clearStart(stack);
		if (player != null && !player.mayUseItemAt(origin, ctx.getClickedFace(), stack))
			return clearStart(stack);

		AABB rel = aabb.move(-origin.getX(), -origin.getY(), -origin.getZ());
		List<BlockPos> cells = new java.util.ArrayList<>();
		for (int x = 0; x < rel.maxX; x++)
			for (int y = 0; y < rel.maxY; y++)
				for (int z = 0; z < rel.maxZ; z++)
					cells.add(origin.offset(x, y, z));
		if (!MultiblockHelper.canPlace(level, cells, null))
			return clearStart(stack);

		level.setBlock(origin, MDBlocks.FORCEFIELD.get().defaultBlockState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(origin) instanceof ForcefieldBlockEntity te)
			te.setBox(rel);
		MultiblockHelper.placeParts(level, origin, cells);
		drainEnergy(stack, size * 20);
		return clearStart(stack);
	}

	public boolean toggleForcefield(ItemStack stack, AABB aabb)
	{
		int size = getDoorSize(aabb);
		if (getEnergy(stack) < size * 5)
			return false;
		drainEnergy(stack, size * 5);
		return true;
	}

	public boolean destroyForcefield(ItemStack stack, AABB aabb)
	{
		int size = getDoorSize(aabb);
		if (getEnergy(stack) < size * 20)
			return false;
		drainEnergy(stack, size * 20);
		return true;
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected)
	{
		if (level.isClientSide)
			return;
		if (isStartSet(stack) && level.getGameTime() - stack.getOrCreateTag().getLong("time") > 100)
			clearStart(stack);
		if (getEnergy(stack) >= MAX_ENERGY)
			return;
		int energy = getEnergy(stack) + 5;
		if (entity instanceof Player p && p.isCreative())
			energy += 15;
		setEnergy(stack, energy);
	}

	@Override
	public boolean isBarVisible(ItemStack stack)
	{
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack)
	{
		return Math.round(13F * getEnergy(stack) / MAX_ENERGY);
	}

	@Override
	public int getBarColor(ItemStack stack)
	{
		return 0x33CCFF;
	}

	@Override
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged)
	{
		return slotChanged || oldStack.getItem() != newStack.getItem();
	}

	@Override
	public boolean doesSneakBypassUse(ItemStack stack, net.minecraft.world.level.LevelReader level, BlockPos pos, Player player)
	{
		return true;
	}
}
