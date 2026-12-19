package bck.xahz.fabricmc.demo.def.compat.jei;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.recipe.ModRecipes;
import bck.xahz.fabricmc.demo.def.recipe.SausageCookingRecipe;
import bck.xahz.fabricmc.demo.def.recipe.SausageCraftingRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** JEI 插件：把香肠制作台的配方作为一种独立配方类型显示出来。 */
@JeiPlugin
public class XiaohezJeiPlugin implements IModPlugin {
    private RecipeType<SausageCookingRecipe> type;
    private RecipeType<SausageCraftingRecipe> craftingType;

    @Override
    public Identifier getPluginUid() {
        return XiaohezMod.id("jei");
    }

    private RecipeType<SausageCookingRecipe> type() {
        if (type == null) {
            type = new RecipeType<>(XiaohezMod.id("sausage_making"), SausageCookingRecipe.class);
        }
        return type;
    }

    /** 自定义合成配方的类别；这类配方没有注册过的 RecipeType，所以只在这里用作展示键。 */
    private RecipeType<SausageCraftingRecipe> craftingType() {
        if (craftingType == null) {
            craftingType = new RecipeType<>(XiaohezMod.id("sausage_crafting"), SausageCraftingRecipe.class);
        }
        return craftingType;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new SausageCookingCategory(helper, type(),
                        helper.createDrawableItemStack(new ItemStack(ModBlocks.SAUSAGE_TABLE))),
                new SausageCraftingCategory(helper, craftingType(),
                        helper.createDrawableItemStack(new ItemStack(ModBlocks.SAUSAGE_TABLE))));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return;
        }
        RecipeManager manager = client.world.getRecipeManager();
        List<SausageCookingRecipe> recipes = manager.listAllOfType(ModRecipes.SAUSAGE_MAKING);
        registration.addRecipes(type(), recipes);

        List<SausageCraftingRecipe> crafting = new ArrayList<>();
        for (Object recipe : manager.values()) {
            if (recipe instanceof SausageCraftingRecipe special) {
                crafting.add(special);
            }
        }
        registration.addRecipes(craftingType(), crafting);
    }
}
