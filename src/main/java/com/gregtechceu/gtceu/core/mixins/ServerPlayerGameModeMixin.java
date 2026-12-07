package com.gregtechceu.gtceu.core.mixins;

import com.gregtechceu.gtceu.api.item.tool.MiningActivity;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin implements MiningActivity {

    @Shadow private boolean isDestroyingBlock;
    @Shadow private boolean hasDelayedDestroy;
    @Shadow @Final protected ServerPlayer player;
    @Shadow public abstract boolean isCreative();

    @Override
    public boolean gtceu$isMining() { return isDestroyingBlock || hasDelayedDestroy; }

    @Inject(method = "removeBlock", at = @At("RETURN"), remap = false)
    private void gtceu$afterRemoval(BlockPos pos, BlockState state, boolean canHarvest,
                                    CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !isCreative()) ToolHelper.afterBlockRemoval(player, player.getMainHandItem(), pos);
    }
}
