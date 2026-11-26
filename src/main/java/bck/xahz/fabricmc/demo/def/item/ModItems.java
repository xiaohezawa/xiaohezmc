package bck.xahz.fabricmc.demo.def.item;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModItems {
    public static final Item QI_ITEM = new QiItem(new Item.Settings());

    private ModItems() {
    }

    public static void init() {
        Registry.register(Registries.ITEM, XiaohezMod.id("qi_item"), QI_ITEM);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS)
                .register(entries -> entries.add(QI_ITEM));
    }
}
