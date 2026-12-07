package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.recipe.BigDoorRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.malisis.doors.reg.DeferredRegister;
import net.malisis.doors.reg.RegistryObject;

public final class MDRecipes
{
	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.RECIPE_SERIALIZER,
			MalisisDoors.MODID);

	public static final RegistryObject<RecipeSerializer<BigDoorRecipe>> BIG_DOOR = SERIALIZERS.register("big_door", BigDoorRecipe.Serializer::new);

	private MDRecipes()
	{}
}
