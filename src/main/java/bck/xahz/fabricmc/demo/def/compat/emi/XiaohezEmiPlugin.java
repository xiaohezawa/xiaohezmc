package bck.xahz.fabricmc.demo.def.compat.emi;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.recipe.ModRecipes;
import bck.xahz.fabricmc.demo.def.recipe.SausageCookingRecipe;
import bck.xahz.fabricmc.demo.def.recipe.SausageCraftingRecipe;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/** EMI 插件：注册香肠制作台类别、工作站和全部配方。 */
public class XiaohezEmiPlugin implements EmiPlugin {
    public static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
            XiaohezMod.id("sausage_making"),
            new EmiTexture(new Identifier("minecraft", "textures/gui/container/furnace.png"), 55, 16, 16, 16));

    /** 自定义「香肠合成」配方（金烤肠、下界合金肠、末地香肠、肉棒剑）。 */
    public static final EmiRecipeCategory CRAFTING_CATEGORY = new EmiRecipeCategory(
            XiaohezMod.id("sausage_crafting"),
            new EmiTexture(new Identifier("minecraft", "textures/gui/container/crafting_table.png"), 29, 16, 16, 16));

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addCategory(CRAFTING_CATEGORY);
        registry.addWorkstation(CATEGORY, EmiStack.of(new ItemStack(ModBlocks.SAUSAGE_TABLE)));
        registry.addWorkstation(CRAFTING_CATEGORY, EmiStack.of(new ItemStack(ModBlocks.SAUSAGE_TABLE)));
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return;
        }
        for (SausageCookingRecipe recipe : client.world.getRecipeManager().listAllOfType(ModRecipes.SAUSAGE_MAKING)) {
            registry.addRecipe(new SausageCookingEmiRecipe(recipe,
                    recipe.getOutput(client.world.getRegistryManager())));
        }
        for (Object recipe : client.world.getRecipeManager().values()) {
            if (recipe instanceof SausageCraftingRecipe special) {
                registry.addRecipe(new SausageCraftingEmiRecipe(special,
                        special.getOutput(client.world.getRegistryManager())));
            }
        }
    }
}
