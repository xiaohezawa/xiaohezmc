package bck.xahz.fabricmc.demo.def.compat.emi;

import bck.xahz.fabricmc.demo.def.recipe.SausageCraftingRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * 自定义「香肠合成」配方在 EMI 里的展示形式。
 *
 * <p>摆法来自 {@link SausageCraftingRecipe#displayGrid()}，所以材料一定画得出来，
 * 不会出现空格子。</p>
 */
public class SausageCraftingEmiRecipe implements EmiRecipe {
    private final SausageCraftingRecipe recipe;
    private final List<EmiIngredient> inputs = new ArrayList<>();
    private final List<Integer> slots = new ArrayList<>();
    private final List<EmiStack> outputs;

    public SausageCraftingEmiRecipe(SausageCraftingRecipe recipe, ItemStack output) {
        this.recipe = recipe;
        this.outputs = List.of(EmiStack.of(output));
        List<ItemStack> grid = recipe.displayGrid();
        for (int slot = 0; slot < grid.size(); slot++) {
            if (!grid.get(slot).isEmpty()) {
                this.inputs.add(EmiStack.of(grid.get(slot).copy()));
                this.slots.add(slot);
            }
        }
        ItemStack extra = recipe.displayExtra();
        if (!extra.isEmpty()) {
            this.inputs.add(EmiStack.of(extra.copy()));
            this.slots.add(9);
        }
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return XiaohezEmiPlugin.CRAFTING_CATEGORY;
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
        return 116;
    }

    @Override
    public int getDisplayHeight() {
        return 72;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int i = 0; i < inputs.size(); i++) {
            int slot = slots.get(i);
            if (slot == 9) {
                widgets.addSlot(inputs.get(i), 1, 55);
            } else {
                widgets.addSlot(inputs.get(i), 1 + (slot % 3) * 18, 1 + (slot / 3) * 18);
            }
        }
        widgets.addSlot(outputs.get(0), 95, 19).recipeContext(this);
    }
}
