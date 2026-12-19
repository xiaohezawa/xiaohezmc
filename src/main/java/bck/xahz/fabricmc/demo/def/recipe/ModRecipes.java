package bck.xahz.fabricmc.demo.def.recipe;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/**
 * 模组自己的配方类型 {@code xiaohez:sausage_making}。
 *
 * <p>单独开一个类型而不是直接往原版熔炼表里塞，是为了不污染原版熔炉：只有香肠制作台会认这些配方。
 */
public final class ModRecipes {
    public static final RecipeType<SausageCookingRecipe> SAUSAGE_MAKING = RecipeType.register("xiaohez:sausage_making");

    public static final RecipeSerializer<SausageCookingRecipe> SAUSAGE_MAKING_SERIALIZER =
            Registry.register(Registries.RECIPE_SERIALIZER, XiaohezMod.id("sausage_making"),
                    new SausageCookingRecipe.Serializer());

    private ModRecipes() {
    }

    /** 触发类加载，保证配方类型与序列化器在配方表加载前注册好。 */
    public static void init() {
        XiaohezMod.LOGGER.debug("recipe type {} ready", SAUSAGE_MAKING);
    }
}
