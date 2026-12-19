package bck.xahz.fabricmc.demo.def.recipe;

import bck.xahz.fabricmc.demo.def.item.MeatSwordItem;
import bck.xahz.fabricmc.demo.def.item.ModItems;
import bck.xahz.fabricmc.demo.def.item.SausageItem;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/**
 * 需要传递「熟练度」的三条合成配方：金烤肠、下界合金肠、肉棒剑。
 *
 * <p>原版合成配方不会把原料的 NBT 带进产物，所以这里实现自己的 {@link CraftingRecipe}
 * （原版接口原样实现，不复制任何原版类的实现）。三种配方共用一个序列化器，靠 JSON 里的
 * {@code mode} 字段区分。</p>
 *
 * <ul>
 *   <li>{@code golden}：1 个烤肠 + 8 个金粒 → 金烤肠，等级延续原料；</li>
 *   <li>{@code netherite}：1 个烤肠 + 8 个下界合金锭 → 下界合金肠，等级延续原料；</li>
 *   <li>{@code end}：1 个烤肠 + 8 个末影珍珠 + 4 个末地石 → 末地香肠，等级延续原料
 *       （末地石只在末地生成，等于把这条配方锁在末地之后）；</li>
 *   <li>{@code meat_sword}：2 个烤肠竖排 + 1 根木棍（同钻石剑的形状）→ 肉棒剑，
 *       等级为两个烤肠熟练度之和。</li>
 * </ul>
 */
public class SausageCraftingRecipe implements CraftingRecipe {
    public enum Mode {
        GOLDEN,
        NETHERITE,
        END,
        MEAT_SWORD
    }

    private final Identifier id;
    private final Mode mode;

    public SausageCraftingRecipe(Identifier id, Mode mode) {
        this.id = id;
        this.mode = mode;
    }

    public Mode getMode() {
        return mode;
    }

    @Override
    public boolean matches(RecipeInputInventory inventory, World world) {
        int sausages = 0;
        int goldNuggets = 0;
        int netheriteIngots = 0;
        int enderPearls = 0;
        int endStones = 0;
        int sticks = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.isOf(ModItems.SAUSAGE)) {
                sausages++;
            } else if (stack.isOf(Items.GOLD_NUGGET)) {
                goldNuggets += stack.getCount();
            } else if (stack.isOf(Items.NETHERITE_INGOT)) {
                netheriteIngots += stack.getCount();
            } else if (stack.isOf(Items.ENDER_PEARL)) {
                enderPearls += stack.getCount();
            } else if (stack.isOf(Items.END_STONE)) {
                endStones += stack.getCount();
            } else if (stack.isOf(Items.STICK)) {
                sticks++;
            } else {
                return false;
            }
        }

        return switch (mode) {
            case GOLDEN -> sausages == 1 && goldNuggets == 8
                    && netheriteIngots == 0 && enderPearls == 0 && endStones == 0 && sticks == 0;
            case NETHERITE -> sausages == 1 && netheriteIngots == 8
                    && goldNuggets == 0 && enderPearls == 0 && endStones == 0 && sticks == 0;
            // 末地石只在末地生成，加进配方之后「到末地之前」就凑不出末地香肠了。
            case END -> sausages == 1 && enderPearls == 8 && endStones == 4
                    && goldNuggets == 0 && netheriteIngots == 0 && sticks == 0;
            case MEAT_SWORD -> sausages == 2 && sticks == 1
                    && goldNuggets == 0 && netheriteIngots == 0 && enderPearls == 0 && endStones == 0
                    && hasSwordShape(inventory);
        };
    }

    /** 肉棒剑要求两个烤肠竖排、木棍接在下面一格（和钻石剑一样）。 */
    private static boolean hasSwordShape(RecipeInputInventory inventory) {
        int width = inventory.getWidth();
        int height = inventory.getHeight();
        for (int column = 0; column < width; column++) {
            for (int row = 0; row + 2 < height; row++) {
                boolean top = inventory.getStack(row * width + column).isOf(ModItems.SAUSAGE);
                boolean middle = inventory.getStack((row + 1) * width + column).isOf(ModItems.SAUSAGE);
                boolean bottom = inventory.getStack((row + 2) * width + column).isOf(Items.STICK);
                if (top && middle && bottom) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public ItemStack craft(RecipeInputInventory inventory, DynamicRegistryManager registries) {
        return switch (mode) {
            case GOLDEN -> SausageItem.withProficiency(new ItemStack(ModItems.GOLDEN_SAUSAGE), highestProficiency(inventory));
            case NETHERITE -> SausageItem.withProficiency(new ItemStack(ModItems.NETHERITE_SAUSAGE), highestProficiency(inventory));
            case END -> SausageItem.withProficiency(new ItemStack(ModItems.END_SAUSAGE), highestProficiency(inventory));
            case MEAT_SWORD -> MeatSwordItem.withLevel(new ItemStack(ModItems.MEAT_SWORD), sumProficiency(inventory));
        };
    }

    /** 原料里最高的那个熟练度。 */
    private static int highestProficiency(RecipeInputInventory inventory) {
        int highest = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isOf(ModItems.SAUSAGE)) {
                highest = Math.max(highest, SausageItem.getProficiency(stack));
            }
        }
        return highest;
    }

    /** 两个烤肠熟练度之和。 */
    private static int sumProficiency(RecipeInputInventory inventory) {
        int sum = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isOf(ModItems.SAUSAGE)) {
                sum += SausageItem.getProficiency(stack);
            }
        }
        return sum;
    }

    @Override
    public ItemStack getOutput(DynamicRegistryManager registries) {
        return switch (mode) {
            case GOLDEN -> new ItemStack(ModItems.GOLDEN_SAUSAGE);
            case NETHERITE -> new ItemStack(ModItems.NETHERITE_SAUSAGE);
            case END -> new ItemStack(ModItems.END_SAUSAGE);
            case MEAT_SWORD -> new ItemStack(ModItems.MEAT_SWORD);
        };
    }


    /**
     * 给 JEI / EMI 用的 3×3 摆法（索引 = row * 3 + col，空位是空栈）。
     *
     * <p>这几条配方是按材料数量判定的（{@link #matches}），自身没有格子结构，
     * 所以展示用的摆法在这里单独给一份，避免配方查看器里出现空网格。</p>
     */
    public java.util.List<ItemStack> displayGrid() {
        java.util.List<ItemStack> grid = new java.util.ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        switch (mode) {
            case GOLDEN -> {
                for (int slot = 0; slot < 9; slot++) {
                    grid.set(slot, slot == 4 ? new ItemStack(ModItems.SAUSAGE) : new ItemStack(Items.GOLD_NUGGET));
                }
            }
            case NETHERITE -> {
                for (int slot = 0; slot < 9; slot++) {
                    grid.set(slot, slot == 4 ? new ItemStack(ModItems.SAUSAGE) : new ItemStack(Items.NETHERITE_INGOT));
                }
            }
            case END -> {
                for (int slot = 0; slot < 9; slot++) {
                    grid.set(slot, slot == 4 ? new ItemStack(ModItems.SAUSAGE) : new ItemStack(Items.ENDER_PEARL));
                }
            }
            case MEAT_SWORD -> {
                grid.set(1, new ItemStack(ModItems.SAUSAGE));
                grid.set(4, new ItemStack(ModItems.SAUSAGE));
                grid.set(7, new ItemStack(Items.STICK));
            }
        }
        return grid;
    }

    /** 3×3 之外还要的材料（末地香肠的 4 个末地石）；没有就是空栈。 */
    public ItemStack displayExtra() {
        if (mode == Mode.END) {
            ItemStack stones = new ItemStack(Items.END_STONE, 4);
            return stones;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean fits(int width, int height) {
        return true;
    }

    @Override
    public Identifier getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModCraftingRecipes.SAUSAGE_CRAFTING;
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeType.CRAFTING;
    }

    @Override
    public CraftingRecipeCategory getCategory() {
        return CraftingRecipeCategory.MISC;
    }

    /** 这三条不走配方书。 */
    @Override
    public boolean isIgnoredInRecipeBook() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }
}