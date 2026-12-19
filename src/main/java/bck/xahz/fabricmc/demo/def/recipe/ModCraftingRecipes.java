package bck.xahz.fabricmc.demo.def.recipe;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** 新增合成配方的登记处（和炉子那套 {@link ModRecipes} 分开，避免互相干扰）。 */
public final class ModCraftingRecipes {
    public static final RecipeSerializer<SausageCraftingRecipe> SAUSAGE_CRAFTING =
            new SausageCraftingRecipeSerializer();

    private ModCraftingRecipes() {
    }

    public static void init() {
        Registry.register(Registries.RECIPE_SERIALIZER, XiaohezMod.id("sausage_crafting"), SAUSAGE_CRAFTING);
        XiaohezMod.LOGGER.info("registered recipe serializer xiaohez:sausage_crafting");
    }
}
