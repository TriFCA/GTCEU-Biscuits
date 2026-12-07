package com.gregtechceu.gtceu.api.item.tool.behavior;

import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.common.data.item.GTItemAbilities;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Describes generic behaviour attachable to tools. Multiple behaviours can be attached to one tool.
 */
public interface IToolBehavior<T extends IToolBehavior<T>> {

    default void init(IGTTool toolItem) {}

    /** Fraction added to the player's mining speed. Bonuses from different traits add together. */
    default float miningSpeedBonus(ItemStack tool, Player player) { return 0; }

    /** Fraction added to direct melee damage before armor. */
    default float meleeDamageBonus(ItemStack tool, LivingEntity target) { return 0; }

    default float meleeDamageBonus(ItemStack tool, LivingEntity attacker, LivingEntity target) {
        return meleeDamageBonus(tool, target);
    }

    /** Called after a direct melee hit deals damage or is absorbed. */
    default void afterMeleeDamage(ItemStack tool, LivingEntity target) {}

    /** Called on the server for the weapon credited with a player's direct melee kill. */
    default void onMeleeKill(ItemStack tool, Player player, LivingEntity target) {}

    default void afterMeleeDamage(ItemStack tool, LivingEntity attacker, LivingEntity target) {
        afterMeleeDamage(tool, target);
    }

    /** Called on the server after the block accepts removal, including area mining. */
    default void afterBlockRemoval(ItemStack tool, ServerLevel level, BlockPos pos, Player player) {}

    /** Tick a carried tool on the server. Mining is true only for the tool actively breaking a block. */
    default void inventoryTick(ItemStack tool, boolean mining) {}

    default void inventoryTick(ItemStack tool, Player holder, boolean mining) {
        inventoryTick(tool, mining);
    }

    /** Waive the EU cost of this use. Durability still follows the tool's normal rules. */
    default boolean waiveEnergyCost(ItemStack tool, RandomSource random) { return false; }

    /**
     * @param stack    The current ItemStack
     * @param target   the entity being hit
     * @param attacker the entity hitting the other
     */
    default void hitEntity(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {}

    /**
     * Called before a block is broken.
     * <p>
     * This is called on only the server side!
     *
     * @param stack  The current ItemStack
     * @param pos    Block's position in world
     * @param player The Player that is wielding the item
     */
    default void onBlockStartBreak(@NotNull ItemStack stack, @NotNull BlockPos pos, @NotNull Player player) {}

    /**
     * Called when a Block is destroyed using this Item.
     *
     * @param stack        The current ItemStack
     * @param world        The current world
     * @param state        The state of the destroyed block
     * @param pos          The position of the destroyed block
     * @param entityLiving the entity destroying the block
     */
    default void onBlockDestroyed(@NotNull ItemStack stack, @NotNull Level world, @NotNull BlockState state,
                                  @NotNull BlockPos pos, @NotNull LivingEntity entityLiving) {}

    /** Edit the harvested drops on the server, after ore processing and before magnetic pickup. */
    default void onBlockDrops(ItemStack tool, ServerLevel level, BlockPos pos, BlockState state, Player player,
                              List<ItemStack> drops) {}

    /** Edit the victim's drops before magnetic pickup, for a kill attributed to the player holding this tool. */
    default void onMobDrops(ItemStack tool, Player player, LivingDropsEvent event) {}

    /**
     * Called when an entity tries to play the 'swing' animation.
     *
     * @param entityLiving The entity swinging the item.
     * @param stack        The Item stack
     */
    default void onEntitySwing(@NotNull LivingEntity entityLiving, @NotNull ItemStack stack) {}

    /**
     *
     * @param stack    the tool
     * @param shield   the shield to disable
     * @param entity   the entity holding the shield
     * @param attacker the entity attacking the shield
     * @return if the tool can disable shields
     */
    default boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
        return false;
    }

    /**
     * Called when a Block is right-clicked with this Item, but before the block is activated
     *
     * @param stack   the stack used
     * @param context the context containing all information about the click.
     */
    default InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return InteractionResult.PASS;
    }

    /**
     * Queries if an item can perform the given action.
     * See {@link ItemAbilities} for a description of each stock action
     * and {@link GTItemAbilities} for GTCEu's ones
     *
     * @param stack  The stack being used
     * @param action The ability being queried
     * @return True if the stack can perform the action
     */
    default boolean canPerformAction(ItemStack stack, ItemAbility action) {
        return false;
    }

    /**
     * Called when a Block is right-clicked with this Item
     *
     * @param context The UseOnContext used to determine actions.
     */
    @NotNull
    default InteractionResult onItemUse(UseOnContext context) {
        return InteractionResult.PASS;
    }

    /**
     * Called when the equipped item is right-clicked.
     *
     * @param world  the world in which the click happened
     * @param player the player clicking the item
     * @param hand   the hand holding the item
     */
    @NotNull
    default InteractionResultHolder<ItemStack> onItemRightClick(@NotNull Level world, @NotNull Player player,
                                                                @NotNull InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    /**
     * Called when the equipped item is right-clicked.
     *
     * @param stack             the stack being used
     * @param player            the player clicking the entity
     * @param interactionTarget the entity clicked
     * @param hand              the hand holding the item
     */
    default InteractionResult onInteractLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget,
                                                     InteractionHand hand) {
        return InteractionResult.PASS;
    }

    /**
     * Called when a block is right-clicked with this Item
     *
     * @param context The UseOnContext used to determine the result.
     * @return True if the UI of the MetaMachine should open after using this tool.
     */
    default boolean shouldOpenUIAfterUse(UseOnContext context) {
        return true;
    }

    default void addInformation(@NotNull ItemStack stack, Item.TooltipContext context, @NotNull List<Component> tooltip,
                                @NotNull TooltipFlag flag) {}

    ToolBehaviorType<T> getType();
}
