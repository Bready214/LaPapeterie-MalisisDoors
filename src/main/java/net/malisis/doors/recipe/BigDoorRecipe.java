package net.malisis.doors.recipe;

import com.google.gson.JsonObject;

import net.malisis.doors.block.BigDoorBlock;
import net.malisis.doors.registry.MDRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;

/**
 * Big door recipe : one door + 5 identical blocks for the frame (in any position). The frame block is stored on the result.
 */
public class BigDoorRecipe extends CustomRecipe
{
	private final Ingredient door;
	private final ItemStack result;

	public BigDoorRecipe(ResourceLocation id, Ingredient door, ItemStack result)
	{
		super(id, CraftingBookCategory.BUILDING);
		this.door = door;
		this.result = result;
	}

	private ItemStack getFrame(CraftingContainer inv)
	{
		boolean doorMatch = false;
		ItemStack frame = ItemStack.EMPTY;
		int frameSize = 0;
		for (int i = 0; i < inv.getContainerSize(); i++)
		{
			ItemStack stack = inv.getItem(i);
			if (stack.isEmpty())
				continue;
			if (door.test(stack))
			{
				if (doorMatch)
					return ItemStack.EMPTY;
				doorMatch = true;
				continue;
			}
			if (!(stack.getItem() instanceof BlockItem bi) || bi.getBlock().defaultBlockState().getRenderShape() != RenderShape.MODEL)
				return ItemStack.EMPTY;
			if (!frame.isEmpty() && !ItemStack.isSameItemSameTags(frame, stack))
				return ItemStack.EMPTY;
			frame = stack;
			frameSize++;
		}
		return doorMatch && frameSize == 5 ? frame : ItemStack.EMPTY;
	}

	@Override
	public boolean matches(CraftingContainer inv, Level level)
	{
		return !getFrame(inv).isEmpty();
	}

	@Override
	public ItemStack assemble(CraftingContainer inv, RegistryAccess access)
	{
		ItemStack frame = getFrame(inv);
		if (frame.isEmpty())
			return ItemStack.EMPTY;
		ItemStack stack = result.copy();
		stack.getOrCreateTag().put(BigDoorBlock.FRAME_TAG, NbtUtils.writeBlockState(((BlockItem) frame.getItem()).getBlock().defaultBlockState()));
		return stack;
	}

	@Override
	public ItemStack getResultItem(RegistryAccess access)
	{
		return result.copy();
	}

	@Override
	public NonNullList<Ingredient> getIngredients()
	{
		return NonNullList.of(Ingredient.EMPTY, door);
	}

	@Override
	public boolean canCraftInDimensions(int width, int height)
	{
		return width * height >= 6;
	}

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return MDRecipes.BIG_DOOR.get();
	}

	public static class Serializer implements RecipeSerializer<BigDoorRecipe>
	{
		@Override
		public BigDoorRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			Ingredient door = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "door"));
			ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
			return new BigDoorRecipe(id, door, result);
		}

		@Override
		public BigDoorRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf)
		{
			return new BigDoorRecipe(id, Ingredient.fromNetwork(buf), buf.readItem());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buf, BigDoorRecipe recipe)
		{
			recipe.door.toNetwork(buf);
			buf.writeItem(recipe.result);
		}
	}
}
