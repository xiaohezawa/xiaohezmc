package bck.xahz.fabricmc.demo.def.recipe;

import bck.xahz.fabricmc.demo.def.item.SausageItem;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.AbstractCookingRecipe;
import net.minecraft.recipe.CookingRecipeSerializer;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.book.CookingRecipeCategory;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.Identifier;

/**
 * 香肠制作台的烘烤配方，继承原版 {@link AbstractCookingRecipe}。
 *
 * <p>配方本身和熔炼一模一样（原料 + 时间 + 经验），区别只在产物：出炉的香肠统一带
 * 0 级熟练度，也就是玩家自己烤出来的那一档。
 */
public class SausageCookingRecipe extends AbstractCookingRecipe {
    public SausageCookingRecipe(Identifier id, String group, CookingRecipeCategory category,
                                Ingredient input, ItemStack output, float experience, int cookTime) {
        super(ModRecipes.SAUSAGE_MAKING, id, group, category, input, output, experience, cookTime);
    }

    /** 产物在写出配方结果时就写上 0 级熟练度。 */
    @Override
    public ItemStack getOutput(DynamicRegistryManager registryManager) {
        return SausageItem.withProficiency(super.getOutput(registryManager).copy(), SausageItem.MIN_PROFICIENCY);
    }

    /** 出餐时按原版节奏消耗 1 个原料，并把带熟练度的产物交出去。 */
    @Override
    public ItemStack craft(Inventory inventory, DynamicRegistryManager registryManager) {
        ItemStack result = this.getOutput(registryManager).copy();
        inventory.removeStack(0, 1);
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SAUSAGE_MAKING_SERIALIZER;
    }

    /** 复用餐一类配方的序列化器：JSON 里 reading 的字段（ingredient/result/experience/cookingtime）完全一致。 */
    public static class Serializer extends CookingRecipeSerializer<SausageCookingRecipe> {
        public Serializer() {
            super(SausageCookingRecipe::new, 120);
        }
    }
}
