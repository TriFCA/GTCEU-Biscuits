package com.gregtechceu.gtceu.core.mixins.client;

import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.common.data.GTToolBehaviors;
import com.gregtechceu.gtceu.common.item.tool.behavior.OreProximity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.ref.WeakReference;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {

    @Unique private WeakReference<Level> gtceu$sampledLevel = new WeakReference<>(null);
    @Unique private long gtceu$sampleTick;
    @Unique private double gtceu$oreStrength;

    @Inject(method = "render", at = @At(value = "INVOKE",
                                       target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
                                       shift = At.Shift.AFTER))
    private void gtceu$vibrateProspector(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack pose,
                                         MultiBufferSource buffers, int light, int overlay, BakedModel model,
                                         CallbackInfo ci) {
        if (!(context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND ||
                context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) || !(stack.getItem() instanceof IGTTool) ||
                !ToolHelper.getBehaviorsComponent(stack).hasBehavior(GTToolBehaviors.PROSPECTOR.value())) return;
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null) return;
        if (!context.firstPerson() && stack != player.getMainHandItem() && stack != player.getOffhandItem()) return;
        Level level = player.level();
        long tick = level.getGameTime();
        if (gtceu$sampledLevel.get() != level || tick < gtceu$sampleTick || tick - gtceu$sampleTick >= 4) {
            gtceu$oreStrength = OreProximity.strength(level, player.getBoundingBox().getCenter());
            if (gtceu$sampledLevel.get() != level) gtceu$sampledLevel = new WeakReference<>(level);
            gtceu$sampleTick = tick;
        }
        if (gtceu$oreStrength > 0) {
            double phase = ((tick % 20) + minecraft.getTimer().getGameTimeDeltaPartialTick(false)) * Math.PI * 0.4;
            double amplitude = 0.012 * gtceu$oreStrength;
            pose.translate(Math.sin(phase) * amplitude, Math.cos(phase) * amplitude * 0.4, 0);
        }
    }
}
