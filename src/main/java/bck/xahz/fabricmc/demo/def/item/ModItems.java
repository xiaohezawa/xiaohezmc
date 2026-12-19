package bck.xahz.fabricmc.demo.def.item;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.wand.WandMaterial;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModItems {
    public static final Item QI_ITEM = new QiItem(new Item.Settings());

    /** 烤肠：长按右键吃，4 秒吃完，饱食度按熟练度分级（见 SausageItem）。 */
    public static final Item SAUSAGE = new SausageItem(new Item.Settings().food(SausageItem.SAUSAGE_FOOD));

    /** 金烤肠：8 个金粒 + 任意等级烤肠合成，固定 5 点饱食度，吃后按等级从对应效果池随机抽一个。 */
    public static final Item GOLDEN_SAUSAGE = new GoldenSausageItem(
            new Item.Settings().food(GoldenSausageItem.GOLDEN_SAUSAGE_FOOD));

    /** 下界合金肠：8 个下界合金锭 + 1 个烤肠合成，可重复食用 64 次。 */
    public static final Item NETHERITE_SAUSAGE = new NetheriteSausageItem(
            new Item.Settings().food(NetheriteSausageItem.NETHERITE_SAUSAGE_FOOD)
                    .maxDamage(NetheriteSausageItem.MAX_USES));

    /** 末地香肠：1 个烤肠 + 8 个末影珍珠，末地线的主食，吃完随机闪现并给夜视、抗性、缓慢坠落。 */
    public static final Item END_SAUSAGE = new EndSausageItem(
            new Item.Settings().food(EndSausageItem.END_SAUSAGE_FOOD));

    /** 肉棒剑：两个烤肠竖排 + 木棍，两个烤肠熟练度之和即武器等级。 */
    public static final Item MEAT_SWORD = new MeatSwordItem(new Item.Settings().maxDamage(MeatSwordItem.MAX_DAMAGE));

    /** 生命宝石：背包里每多 1 个，玩家最大生命 +1 点（保底 2 点）。 */
    public static final Item LIFE_GEM = new LifeGemItem(new Item.Settings().maxCount(20));

    /** 灵碎之物：1 个生命之石碎成 9 个，不能逆向合成。贴图借用原版火药。 */
    public static final Item LIFE_SHARD = new Item(new Item.Settings().maxCount(64));

    /** 萤晶：1 灵碎之物 + 1 萤石粉 → 2 个，模组魔法药水的「萤石」强化剂。贴图借用原版红石。 */
    public static final Item GLOW_CRYSTAL = new Item(new Item.Settings().maxCount(64));

    /** Fruit：9 个下界合金块合成的范围攻击武器，右键对前方所有生物造成 50 点无视护甲伤害。 */
    public static final Item FRUIT = new FruitItem(new Item.Settings().maxCount(1));

    /** 路标石：潜行右键记录脚下坐标，右键传送回选中的点，一块能存多个点。 */
    public static final Item WAYSTONE = new WaystoneItem(new Item.Settings().maxCount(1));

    /** 风扇断电器：投掷物，砸中玩家就全服广播并让对方「闷热」。贴图借用原版煤炭。 */
    public static final Item MHC = new MhcItem(new Item.Settings().maxCount(16));

    /** 热带水果：1 个 Fruit + 8 个沙子，效果和 Fruit 一样但每个目标 500 点。 */
    public static final Item BEACH_FRUIT = new BeachFruitItem(new Item.Settings().maxCount(1));

    /** 空魔法书：书与笔 + 生命宝石合成，带附魔光效的书，是魔法书的原材料。 */
    public static final Item EMPTY_MAGIC_BOOK = new EmptyMagicBookItem(new Item.Settings().maxCount(64));

    public static final Item WOOD_WAND = new WandItem(WandMaterial.WOOD, new Item.Settings());
    public static final Item COPPER_WAND = new WandItem(WandMaterial.COPPER, new Item.Settings());
    public static final Item IRON_WAND = new WandItem(WandMaterial.IRON, new Item.Settings());
    public static final Item GOLDEN_WAND = new WandItem(WandMaterial.GOLDEN, new Item.Settings());
    public static final Item DIAMOND_WAND = new WandItem(WandMaterial.DIAMOND, new Item.Settings());
    public static final Item NETHERITE_WAND = new WandItem(WandMaterial.NETHERITE, new Item.Settings());

    /** 「桨借石」船：两块脱水石块夹一个木碗，水里会往下沉。 */
    public static final Item DRIED_STONE_BOAT = new DriedStoneBoatItem(new Item.Settings().maxCount(1));

    /** 圆石套：护甲值合计 13（皮革 7、铁 15），穿上任意一件就防水。 */
    public static final Item STONE_HELMET = new StoneArmorItem(
            StoneArmorMaterial.INSTANCE, ArmorItem.Type.HELMET, new Item.Settings());
    public static final Item STONE_CHESTPLATE = new StoneArmorItem(
            StoneArmorMaterial.INSTANCE, ArmorItem.Type.CHESTPLATE, new Item.Settings());
    public static final Item STONE_LEGGINGS = new StoneArmorItem(
            StoneArmorMaterial.INSTANCE, ArmorItem.Type.LEGGINGS, new Item.Settings());
    public static final Item STONE_BOOTS = new StoneArmorItem(
            StoneArmorMaterial.INSTANCE, ArmorItem.Type.BOOTS, new Item.Settings());

    /** 魔法书：一系列靠 NBT 区分的物品。 */
    public static final Item MAGIC_BOOK = new MagicBookItem(new Item.Settings());

    private ModItems() {
    }

    public static void init() {
        Registry.register(Registries.ITEM, XiaohezMod.id("qi_item"), QI_ITEM);
        Registry.register(Registries.ITEM, XiaohezMod.id("sausage"), SAUSAGE);
        Registry.register(Registries.ITEM, XiaohezMod.id("golden_sausage"), GOLDEN_SAUSAGE);
        Registry.register(Registries.ITEM, XiaohezMod.id("netherite_sausage"), NETHERITE_SAUSAGE);
        Registry.register(Registries.ITEM, XiaohezMod.id("end_sausage"), END_SAUSAGE);
        Registry.register(Registries.ITEM, XiaohezMod.id("meat_sword"), MEAT_SWORD);
        Registry.register(Registries.ITEM, XiaohezMod.id("life_gem"), LIFE_GEM);
        Registry.register(Registries.ITEM, XiaohezMod.id("life_shard"), LIFE_SHARD);
        Registry.register(Registries.ITEM, XiaohezMod.id("glow_crystal"), GLOW_CRYSTAL);
        Registry.register(Registries.ITEM, XiaohezMod.id("fruit"), FRUIT);
        Registry.register(Registries.ITEM, XiaohezMod.id("waystone"), WAYSTONE);
        Registry.register(Registries.ITEM, XiaohezMod.id("mhc"), MHC);
        Registry.register(Registries.ITEM, XiaohezMod.id("beach_fruit"), BEACH_FRUIT);
        Registry.register(Registries.ITEM, XiaohezMod.id("empty_magicbook"), EMPTY_MAGIC_BOOK);
        Registry.register(Registries.ITEM, XiaohezMod.id("wood_wand"), WOOD_WAND);
        Registry.register(Registries.ITEM, XiaohezMod.id("copper_wand"), COPPER_WAND);
        Registry.register(Registries.ITEM, XiaohezMod.id("iron_wand"), IRON_WAND);
        Registry.register(Registries.ITEM, XiaohezMod.id("golden_wand"), GOLDEN_WAND);
        Registry.register(Registries.ITEM, XiaohezMod.id("diamond_wand"), DIAMOND_WAND);
        Registry.register(Registries.ITEM, XiaohezMod.id("netherite_wand"), NETHERITE_WAND);
        Registry.register(Registries.ITEM, XiaohezMod.id("magicbook"), MAGIC_BOOK);
        Registry.register(Registries.ITEM, XiaohezMod.id("dried_stone_boat"), DRIED_STONE_BOAT);
        Registry.register(Registries.ITEM, XiaohezMod.id("stone_helmet"), STONE_HELMET);
        Registry.register(Registries.ITEM, XiaohezMod.id("stone_chestplate"), STONE_CHESTPLATE);
        Registry.register(Registries.ITEM, XiaohezMod.id("stone_leggings"), STONE_LEGGINGS);
        Registry.register(Registries.ITEM, XiaohezMod.id("stone_boots"), STONE_BOOTS);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> entries.add(QI_ITEM));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK).register(entries -> {
            entries.add(SAUSAGE);
            entries.add(GOLDEN_SAUSAGE);
            entries.add(NETHERITE_SAUSAGE);
            entries.add(END_SAUSAGE);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(DRIED_STONE_BOAT));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(STONE_HELMET);
            entries.add(STONE_CHESTPLATE);
            entries.add(STONE_LEGGINGS);
            entries.add(STONE_BOOTS);
            entries.add(MEAT_SWORD);
            entries.add(FRUIT);
            entries.add(BEACH_FRUIT);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(WAYSTONE);
            entries.add(MHC);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.add(LIFE_GEM);
            entries.add(LIFE_SHARD);
            entries.add(GLOW_CRYSTAL);
            entries.add(EMPTY_MAGIC_BOOK);
        });
    }
}
