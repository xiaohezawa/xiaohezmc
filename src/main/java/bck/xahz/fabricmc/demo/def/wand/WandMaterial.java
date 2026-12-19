package bck.xahz.fabricmc.demo.def.wand;

/** 施法杖材质档位：决定耐久上限与左键普攻的附加伤害。金质耐久和铜质一样（玩梗）。 */
public enum WandMaterial {
    WOOD("wood", 16, 3.0F),
    COPPER("copper", 80, 4.0F),
    IRON("iron", 144, 5.0F),
    GOLDEN("golden", 80, 6.0F),
    DIAMOND("diamond", 208, 7.0F),
    NETHERITE("netherite", 272, 8.0F);

    private final String id;
    private final int durability;
    private final float attackDamage;

    WandMaterial(String id, int durability, float attackDamage) {
        this.id = id;
        this.durability = durability;
        this.attackDamage = attackDamage;
    }

    public String id() {
        return this.id;
    }

    public int durability() {
        return this.durability;
    }

    /** 左键普攻附加的伤害（无视护甲，和 Fruit 一套逻辑）。 */
    public float attackDamage() {
        return this.attackDamage;
    }
}
