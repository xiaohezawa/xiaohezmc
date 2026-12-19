package bck.xahz.fabricmc.demo.def.potion;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.item.ModItems;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistry;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.recipe.Ingredient;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import net.minecraft.entity.effect.StatusEffectInstance;

/**
 * 药水注册。
 *
 * <p>只有一支新药水：<b>瞬间死亡药水</b>，使用后立刻死亡，死亡提示沿用原版瞬间伤害药水的
 * 「被魔法击败了」。普通 / 喷溅 / 滞留三种形态齐全：普通形态由「水瓶 + 启」酿造得到，
 * 之后「火药」把它变成喷溅型、「龙息」再把它变成滞留型——这两步是原版注册在
 * {@code BrewingRecipeRegistry} 里的物品级配方，对所有药水一视同仁，所以不需要额外注册，
 * 也不会有漏配的可能。</p>
 *
 * <p>原版把 {@code registerPotionRecipe} 设成了私有方法，模组的正规入口是 Fabric API 的
 * {@link FabricBrewingRecipeRegistry}，这里就走它。</p>
 *
 * <p>按用户要求不做萤石粉强化版（瞬间死亡没有持续时间可延长）。</p>
 */
public final class ModPotions {
    /** 瞬间死亡药水。 */
    public static final Potion INSTANT_DEATH = new InstantDeathPotion();

    /** 法术提升药水：普通 / 延长 / 强化三形态。 */
    public static final Potion SPELL_POWER = new Potion(
            new StatusEffectInstance(ModEffects.SPELL_POWER, 3600, 0));
    public static final Potion LONG_SPELL_POWER = new Potion(
            new StatusEffectInstance(ModEffects.SPELL_POWER, 9600, 0));
    public static final Potion STRONG_SPELL_POWER = new Potion(
            new StatusEffectInstance(ModEffects.SPELL_POWER, 1800, 1));

    /** 死而不生药水：喝过之后那一次死亡不再发放生命之石。 */
    public static final Potion DEATHLESS = new Potion(
            new StatusEffectInstance(ModEffects.DEATHLESS, 9600, 0));

    /** 重生药水：喝下、被喷溅或在滞留云里都会获得 30 秒「无畏」。 */
    public static final Potion RESPAWN = new RespawnPotion();

    private ModPotions() {
    }

    public static void init() {
        Registry.register(Registries.POTION, XiaohezMod.id("instant_death"), INSTANT_DEATH);
        Registry.register(Registries.POTION, XiaohezMod.id("respawn_potion"), RESPAWN);
        Registry.register(Registries.POTION, XiaohezMod.id("spell_power"), SPELL_POWER);
        Registry.register(Registries.POTION, XiaohezMod.id("long_spell_power"), LONG_SPELL_POWER);
        Registry.register(Registries.POTION, XiaohezMod.id("strong_spell_power"), STRONG_SPELL_POWER);
        Registry.register(Registries.POTION, XiaohezMod.id("deathless"), DEATHLESS);
        registerBrewingRecipes();
    }

    private static void registerBrewingRecipes() {
        // 水瓶 + 启 → 瞬间死亡药水
        FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.WATER, Ingredient.ofItems(ModItems.QI_ITEM), INSTANT_DEATH);
        XiaohezMod.LOGGER.info("brewing recipe registered: water + xiaohez:qi_item -> xiaohez:instant_death");

        // 任意形态的瞬间死亡药水 + 发酵蜘蛛眼 → 重生药水。
        // 原版酿造台认的是「药水种类」而不是瓶子形态（形态由放进去的瓶子决定），
        // 所以这一条配方同时覆盖普通 / 喷溅 / 滞留三种形态。
        FabricBrewingRecipeRegistry.registerPotionRecipe(INSTANT_DEATH,
                Ingredient.ofItems(Items.FERMENTED_SPIDER_EYE), RESPAWN);
        XiaohezMod.LOGGER.info("brewing recipe registered: xiaohez:instant_death + fermented_spider_eye -> xiaohez:respawn_potion");

        // 粗制药水 + 生命之石 → 法术提升药水
        FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.AWKWARD,
                Ingredient.ofItems(ModItems.LIFE_GEM), SPELL_POWER);
        // 延长：红石；强化：萤石粉（原版规则），萤晶同样可以强化模组的魔法药水
        FabricBrewingRecipeRegistry.registerPotionRecipe(SPELL_POWER,
                Ingredient.ofItems(Items.REDSTONE), LONG_SPELL_POWER);
        FabricBrewingRecipeRegistry.registerPotionRecipe(SPELL_POWER,
                Ingredient.ofItems(Items.GLOWSTONE_DUST), STRONG_SPELL_POWER);
        FabricBrewingRecipeRegistry.registerPotionRecipe(SPELL_POWER,
                Ingredient.ofItems(ModItems.GLOW_CRYSTAL), STRONG_SPELL_POWER);
        // 任意形态的瞬间伤害药水 + 萤晶 → 死而不生药水
        FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.HARMING,
                Ingredient.ofItems(ModItems.GLOW_CRYSTAL), DEATHLESS);
        FabricBrewingRecipeRegistry.registerPotionRecipe(Potions.STRONG_HARMING,
                Ingredient.ofItems(ModItems.GLOW_CRYSTAL), DEATHLESS);
        XiaohezMod.LOGGER.info("brewing recipes registered for spell_power / deathless");
    }
}
