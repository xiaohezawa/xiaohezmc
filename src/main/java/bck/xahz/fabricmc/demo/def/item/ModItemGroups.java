package bck.xahz.fabricmc.demo.def.item;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.wand.ModSpells;
import bck.xahz.fabricmc.demo.def.wand.Spell;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

/**
 * 模组专属创造模式标签页：名字固定显示为 {@code XiaohezMC}，图标用烤肠。
 *
 * <p>烤肠、金烤肠按熟练度 0-5、肉棒剑按等级 1-10 逐条铺开，等于把「一个物品的所有等级变体」
 * 摊成多条条目展示（创造栏本身不支持折叠分组，这是最接近的呈现方式）。</p>
 */
public final class ModItemGroups {
    public static final ItemGroup XIAOHEZMC = FabricItemGroup.builder()
            .displayName(Text.literal("XiaohezMC"))
            .icon(() -> new ItemStack(ModItems.SAUSAGE))
            .entries((context, entries) -> {
                entries.add(ModItems.QI_ITEM);
                entries.add(ModItems.LIFE_GEM);

                for (int level = SausageItem.MIN_PROFICIENCY; level <= SausageItem.MAX_PROFICIENCY; level++) {
                    entries.add(SausageItem.withProficiency(new ItemStack(ModItems.SAUSAGE), level));
                    entries.add(SausageItem.withProficiency(new ItemStack(ModItems.GOLDEN_SAUSAGE), level));
                }
                entries.add(ModItems.NETHERITE_SAUSAGE);
                for (int level = 1; level <= MeatSwordItem.MAX_LEVEL; level++) {
                    entries.add(MeatSwordItem.withLevel(new ItemStack(ModItems.MEAT_SWORD), level));
                }

                entries.add(ModItems.FRUIT);
                entries.add(ModItems.EMPTY_MAGIC_BOOK);
                entries.add(ModItems.WAYSTONE);
                entries.add(ModItems.MHC);
                entries.add(ModItems.BEACH_FRUIT);
                entries.add(ModItems.WOOD_WAND);
                entries.add(ModItems.COPPER_WAND);
                entries.add(ModItems.IRON_WAND);
                entries.add(ModItems.GOLDEN_WAND);
                entries.add(ModItems.DIAMOND_WAND);
                entries.add(ModItems.NETHERITE_WAND);
                for (Spell spell : ModSpells.all()) {
                    entries.add(MagicBookItem.create(spell, 1));
                }
                entries.add(ModBlocks.DRIED_STONE_ITEM);
                entries.add(ModItems.DRIED_STONE_BOAT);
                entries.add(ModItems.STONE_HELMET);
                entries.add(ModItems.STONE_CHESTPLATE);
                entries.add(ModItems.STONE_LEGGINGS);
                entries.add(ModItems.STONE_BOOTS);
                entries.add(ModBlocks.WAND_TABLE);
                entries.add(ModBlocks.SAUSAGE_TABLE);
            })
            .build();

    private ModItemGroups() {
    }

    public static void init() {
        Registry.register(Registries.ITEM_GROUP, XiaohezMod.id("main"), XIAOHEZMC);
    }
}
