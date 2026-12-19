package bck.xahz.fabricmc.demo.def.compat.jei;

import bck.xahz.fabricmc.demo.def.recipe.SausageCookingRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** JEI 里的「香肠制作台」类别。 */
public class SausageCookingCategory implements IRecipeCategory<SausageCookingRecipe> {
    private static final Identifier TEXTURE = new Identifier("minecraft", "textures/gui/container/furnace.png");
    private final IDrawable background;
    private final IDrawable icon;
    private final RecipeType<SausageCookingRecipe> type;

    public SausageCookingCategory(IGuiHelper helper, RecipeType<SausageCookingRecipe> type, IDrawable icon) {
        this.type = type;
        this.background = helper.createDrawable(TEXTURE, 55, 16, 82, 54);
        this.icon = icon;
    }

    @Override
    public RecipeType<SausageCookingRecipe> getRecipeType() {
        return type;
    }

    @Override
    public Text getTitle() {
        return Text.translatable("block.xiaohez.sausage_table");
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
    public void setRecipe(IRecipeLayoutBuilder layout, SausageCookingRecipe recipe, IFocusGroup focus) {
        layout.addInputSlot(1, 1).addIngredients(recipe.getIngredients().get(0));
        if (MinecraftClient.getInstance().world != null) {
            layout.addOutputSlot(61, 19).addItemStack(
                    recipe.getOutput(MinecraftClient.getInstance().world.getRegistryManager()));
        }
    }
}
