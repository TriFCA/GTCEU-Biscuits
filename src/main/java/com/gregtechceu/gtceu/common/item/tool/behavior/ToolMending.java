package com.gregtechceu.gtceu.common.item.tool.behavior;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IElectricItem;
import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.api.item.armor.ModularArmorItem;
import com.gregtechceu.gtceu.api.item.datacomponents.GTArmor;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;

final class ToolMending {

    private static final long EU_PER_REPAIR = 1000;

    private ToolMending() {}

    static boolean payRepair(ItemStack tool, Player holder) {
        if (((IGTTool) tool.getItem()).isElectric()) {
            IElectricItem battery = GTCapabilityHelper.getElectricItem(tool);
            return battery != null && battery.canUse(EU_PER_REPAIR) &&
                    battery.discharge(EU_PER_REPAIR, battery.getTier(), true, false, false) == EU_PER_REPAIR;
        }
        // Reserve the entire cost before drawing any power, including when several batteries share the bill.
        var payments = new ArrayList<Payment>();
        long remaining = EU_PER_REPAIR;
        var inventory = holder.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
            ItemStack source = inventory.getItem(i);
            if (source.isEmpty() || source == tool) continue;
            IElectricItem battery = GTCapabilityHelper.getElectricItem(source);
            if (battery == null) continue;
            boolean sharingChest = source == holder.getItemBySlot(EquipmentSlot.CHEST) &&
                    source.getItem() instanceof ModularArmorItem &&
                    source.getOrDefault(GTDataComponents.ARMOR_DATA, GTArmor.EMPTY).canShare();
            if (!sharingChest && !(battery.canProvideChargeExternally() && battery.isDischargeMode())) continue;
            long amount = battery.discharge(remaining, battery.getTier(), true, !sharingChest, true);
            if (amount > 0) {
                payments.add(new Payment(battery, amount, !sharingChest));
                remaining -= amount;
            }
        }
        if (remaining > 0) return false;
        for (Payment payment : payments) {
            payment.source.discharge(payment.amount, payment.source.getTier(), true, payment.external, false);
        }
        return true;
    }

    private record Payment(IElectricItem source, long amount, boolean external) {}
}
