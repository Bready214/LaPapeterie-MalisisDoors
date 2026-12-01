package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.recipe.BigDoorRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MDRecipes
{
	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,
			MalisisDoors.MODID);

	public static final RegistryObject<RecipeSerializer<BigDoorRecipe>> BIG_DOOR = SERIALIZERS.register("big_door", BigDoorRecipe.Serializer::new);

	private MDRecipes()
	{}
}
