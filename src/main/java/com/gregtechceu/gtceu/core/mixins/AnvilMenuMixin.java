package com.gregtechceu.gtceu.core.mixins;

import com.gregtechceu.gtceu.common.item.tool.ToolEventHandlers;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @ModifyReturnValue(method = "mayPickup", at = @At("RETURN"))
    private boolean gtceu$allowFreeToolRepair(boolean original, Player player, boolean hasStack) {
        if (original || !hasStack) return original;
        var menu = (AnvilMenu) (Object) this;
        var input = menu.getSlot(AnvilMenu.INPUT_SLOT).getItem();
        var output = menu.getSlot(AnvilMenu.RESULT_SLOT).getItem();
        return menu.getCost() == 0 && output.is(input.getItem()) && output.getDamageValue() < input.getDamageValue() &&
                ToolEventHandlers.isPatchingRepair(input, menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem());
    }
}
