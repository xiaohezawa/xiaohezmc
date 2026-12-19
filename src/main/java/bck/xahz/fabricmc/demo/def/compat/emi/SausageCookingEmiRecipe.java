package bck.xahz.fabricmc.demo.def.compat.emi;

import bck.xahz.fabricmc.demo.def.recipe.SausageCookingRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.List;

/** 把一条香肠制作台配方包成 EMI 能画的样子。 */
public class SausageCookingEmiRecipe implements EmiRecipe {
    private final SausageCookingRecipe recipe;
    private final List<EmiIngredient> inputs;
    private final List<EmiStack> outputs;

    public SausageCookingEmiRecipe(SausageCookingRecipe recipe, ItemStack output) {
        this.recipe = recipe;
        this.inputs = List.of(EmiIngredient.of(recipe.getIngredients().get(0)));
        this.outputs = List.of(EmiStack.of(output));
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return XiaohezEmiPlugin.CATEGORY;
    }

    @Override
    public Identifier getId() {
        return recipe.getId();
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 82;
    }

    @Override
    public int getDisplayHeight() {
        return 54;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(inputs.get(0), 1, 1);
        widgets.addSlot(outputs.get(0), 61, 19).recipeContext(this);
    }
}
