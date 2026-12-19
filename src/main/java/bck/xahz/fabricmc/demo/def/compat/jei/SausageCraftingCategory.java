package bck.xahz.fabricmc.demo.def.compat.jei;

import bck.xahz.fabricmc.demo.def.recipe.SausageCraftingRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * JEI 里的「香肠合成」类别。
 *
 * <p>这四条配方（金烤肠 / 下界合金肠 / 末地香肠 / 肉棒剑）按材料数量判定，自身没有格子，
 * 所以摆法从 {@link SausageCraftingRecipe#displayGrid()} 取，保证不会画成空网格。</p>
 */
public class SausageCraftingCategory implements IRecipeCategory<SausageCraftingRecipe> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/gui/container/crafting_table.png");
    private final IDrawable background;
    private final IDrawable icon;
    private final RecipeType<SausageCraftingRecipe> type;

    public SausageCraftingCategory(IGuiHelper helper, RecipeType<SausageCraftingRecipe> type, IDrawable icon) {
        this.type = type;
        this.background = helper.createDrawable(TEXTURE, 29, 16, 116, 72);
        this.icon = icon;
    }

    @Override
    public RecipeType<SausageCraftingRecipe> getRecipeType() {
        return type;
    }

    @Override
    public Text getTitle() {
        return Text.translatable("xiaohez.jei.category.sausage_crafting");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder layout, SausageCraftingRecipe recipe, IFocusGroup focus) {
        List<ItemStack> grid = recipe.displayGrid();
        for (int slot = 0; slot < grid.size(); slot++) {
            ItemStack stack = grid.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            layout.addInputSlot(1 + (slot % 3) * 18, 1 + (slot / 3) * 18).addItemStack(stack);
        }
        ItemStack extra = recipe.displayExtra();
        if (!extra.isEmpty()) {
            layout.addInputSlot(1, 55).addItemStack(extra);
        }
        if (MinecraftClient.getInstance().world != null) {
            layout.addOutputSlot(95, 19).addItemStack(
                    recipe.getOutput(MinecraftClient.getInstance().world.getRegistryManager()));
        }
    }
}
