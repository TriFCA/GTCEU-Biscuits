package com.gregtechceu.gtceu.common.item.tool.behavior;

import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.common.data.GTToolBehaviors;
import com.gregtechceu.gtceu.data.recipe.CustomTags;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.state.BlockState;

public final class ReliableMining {

    private ReliableMining() {}

    public static boolean applies(ItemStack stack, BlockState state) {
        Tool tool = stack.get(DataComponents.TOOL);
        if (tool == null || !state.is(CustomTags.RELIABLE_MINEABLE) ||
                !ToolHelper.getBehaviorsComponent(stack).hasBehavior(GTToolBehaviors.RELIABLE.value())) return false;

        for (var rule : tool.rules()) {
            if ((rule.speed().isPresent() || rule.correctForDrops().orElse(false)) && state.is(rule.blocks())) {
                return false;
            }
        }
        return true;
    }

    public static float miningSpeed(ItemStack stack, IGTTool item) {
        // A stack may override the speed of its tool type's regular harvest tag.
        for (var rule : stack.get(DataComponents.TOOL).rules()) {
            if (rule.speed().isPresent() &&
                    rule.blocks().unwrapKey().filter(item.getToolType().harvestTags::contains).isPresent()) {
                return rule.speed().get() * 0.5F;
            }
        }
        return item.getTotalToolSpeed() * 0.5F;
    }

    public static boolean canHarvest(ItemStack stack, BlockState state) {
        if (!applies(stack, state)) return false;
        // The stack's denial rules include its effective harvest tier, including custom tool stacks.
        for (var rule : stack.get(DataComponents.TOOL).rules()) {
            if (!rule.correctForDrops().orElse(true) && state.is(rule.blocks())) return false;
        }
        return true;
    }
}
