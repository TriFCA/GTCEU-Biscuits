package com.gregtechceu.gtceu.core.mixins.bettercombat;

import com.gregtechceu.gtceu.api.item.IGTTool;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Better Combat 2.x merges its swing tracking into Minecraft. */
@Mixin(value = Minecraft.class, priority = 1100)
public abstract class MinecraftMixin {

    @Unique private int gtceu$swingSlot = -1;

    @Dynamic("Better Combat's MinecraftClientInject")
    @Inject(method = "startUpswing", remap = false, require = 0,
            at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
                     target = "Lnet/minecraft/client/Minecraft;upswingStack:Lnet/minecraft/world/item/ItemStack;"))
    private void gtceu$captureSwingSlot(CallbackInfo ci) {
        gtceu$swingSlot = Minecraft.getInstance().player.getInventory().selected;
    }

    @Dynamic("Better Combat's MinecraftClientInject")
    @WrapOperation(method = "cancelSwingIfNeeded", remap = false, require = 0,
                   at = @At(value = "INVOKE",
                            target = "Lnet/minecraft/client/Minecraft;areItemStackEqual(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean gtceu$matchesSwingWeapon(ItemStack held, ItemStack started, Operation<Boolean> original) {
        if (gtceu$swingSlot < 0 || held == null || started == null || !(started.getItem() instanceof IGTTool tool)) {
            return original.call(held, started);
        }
        return tool.matchesSwingWeapon(started, held, gtceu$swingSlot, Minecraft.getInstance().player.getInventory().selected);
    }
}
