package bck.xahz.fabricmc.demo.def.item;

import bck.xahz.fabricmc.demo.def.wand.ModSpells;
import bck.xahz.fabricmc.demo.def.wand.Spell;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/**
 * 魔法书：一系列只靠 NBT 区分的物品。NBT：Spell（法术 id 路径）、Level（等级，捡到的都是 1 级）。
 *
 * <p>带前置的法术（老吴撼地掌要先有 2 级唤天、引雷要先有 2 级灼烧）在「看不懂」时，
 * 物品名与悬停都不显示法术名字，只写「？？？」和它需要什么前置；一旦背包里某根法杖
 * 把前置练够了，悬停会自己揭晓（只在客户端判断，服务端不碰这段逻辑）。</p>
 */
public class MagicBookItem extends Item {
    public static final String SPELL_KEY = "Spell";
    public static final String LEVEL_KEY = "Level";

    public MagicBookItem(Settings settings) {
        super(settings.maxCount(1));
    }

    public static ItemStack create(Spell spell, int level) {
        ItemStack stack = new ItemStack(ModItems.MAGIC_BOOK);
        NbtCompound nbt = stack.getOrCreateNbt();
        nbt.putString(SPELL_KEY, spell.path());
        nbt.putInt(LEVEL_KEY, Math.max(1, level));
        return stack;
    }

    public static Spell spellOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        NbtCompound nbt = stack.getNbt();
        return nbt == null ? null : ModSpells.get(nbt.getString(SPELL_KEY));
    }

    public static int levelOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 1;
        }
        NbtCompound nbt = stack.getNbt();
        return nbt == null ? 1 : Math.max(1, nbt.getInt(LEVEL_KEY));
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public Text getName(ItemStack stack) {
        if (stack.hasCustomName()) {
            return super.getName(stack);
        }
        Spell spell = spellOf(stack);
        // 有前置的书，物品名一律不剧透；解没解锁看 tooltip。
        if (spell == null || spell.hasPrerequisite()) {
            return super.getName(stack);
        }
        return Text.translatable("item.xiaohez.magicbook.named", spell.name(), levelOf(stack));
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        Spell spell = spellOf(stack);
        if (spell == null) {
            tooltip.add(Text.translatable("item.xiaohez.magicbook.unknown").formatted(Formatting.GRAY));
            return;
        }
        if (spell.hasPrerequisite() && !understood(spell, world)) {
            tooltip.add(Text.translatable("spell.xiaohez.unknown").formatted(Formatting.DARK_PURPLE));
            tooltip.add(Text.translatable("message.xiaohez.wand.locked").formatted(Formatting.GRAY));
            tooltip.add(Text.translatable("item.xiaohez.magicbook.requirement",
                    spell.prerequisite().name(), spell.prerequisiteLevel()).formatted(Formatting.DARK_GRAY));
            tooltip.add(Text.translatable("item.xiaohez.magicbook.usage").formatted(Formatting.DARK_GRAY));
            return;
        }
        tooltip.add(Text.translatable("item.xiaohez.magicbook.level", levelOf(stack), spell.maxLevel())
                .formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("item.xiaohez.magicbook.mana", spell.baseMana(),
                spell.charged()
                        ? Text.translatable("item.xiaohez.magicbook.charged")
                        : Text.translatable("item.xiaohez.magicbook.instant")).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("item.xiaohez.magicbook.usage").formatted(Formatting.DARK_GRAY));
    }

    /** 只在客户端判断：背包里有没有哪根法杖把这个法术的前置练到要求等级了。 */
    private static boolean understood(Spell spell, World world) {
        if (world == null || !world.isClient) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return false;
        }
        PlayerInventory inventory = client.player.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack candidate = inventory.getStack(i);
            if (candidate.getItem() instanceof WandItem && spell.isUnlocked(candidate)) {
                return true;
            }
        }
        return false;
    }
}
