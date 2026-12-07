package com.gregtechceu.gtceu.common.item.tool;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.block.OreBlock;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IElectricItem;
import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.api.item.capability.ElectricItem;
import com.gregtechceu.gtceu.api.item.datacomponents.ToolBehaviors;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.common.data.GTToolBehaviors;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;
import com.gregtechceu.gtceu.common.item.datacomponents.BloodReserve;
import com.gregtechceu.gtceu.config.ConfigHolder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@EventBusSubscriber(modid = GTCEu.MOD_ID)
public class ToolEventHandlers {

    private static final ResourceLocation ORECHIPPER_SPEED = GTCEu.id("orechipper_attack_speed");
    private static final TagKey<MobEffect> HEALING_EFFECTS = TagKey.create(Registries.MOB_EFFECT, GTCEu.id("healing_effects"));

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMeleeKill(LivingDeathEvent event) {
        if (!(meleeAttacker(event.getSource()) instanceof Player player) || player.level().isClientSide) return;
        var weapon = event.getSource().getWeaponItem();
        if (weapon == null || !(weapon.getItem() instanceof IGTTool)) return;
        for (var behavior : ToolHelper.getBehaviorsComponent(weapon).behaviors().values()) {
            behavior.onMeleeKill(weapon, player, event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLeechingHeal(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 100 != 0 || !player.isAlive() || !player.isHurt() ||
                player.getFoodData().getFoodLevel() >= 18) return;
        if (player.level().getDifficulty() == Difficulty.PEACEFUL &&
                player.level().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION)) return;
        if (player.getActiveEffectsMap().keySet().stream().anyMatch(effect -> effect.is(HEALING_EFFECTS))) return;
        for (var tool : player.getHandSlots()) {
            var reserve = tool.get(GTDataComponents.BLOOD_RESERVE);
            if (reserve == null || reserve.points() == 0 || !(tool.getItem() instanceof IGTTool) ||
                    !ToolHelper.getBehaviorsComponent(tool).hasBehavior(GTToolBehaviors.LEECHING.value())) continue;
            float before = player.getHealth();
            player.heal(1);
            if (player.getHealth() > before) {
                tool.set(GTDataComponents.BLOOD_RESERVE, new BloodReserve(reserve.points() - 1, reserve.nextKillTick()));
            }
            return;
        }
    }

    @SubscribeEvent
    public static void onCriticalHit(CriticalHitEvent event) {
        var tool = event.getEntity().getMainHandItem();
        if (event.isCriticalHit() && tool.getItem() instanceof IGTTool &&
                ToolHelper.getBehaviorsComponent(tool).hasBehavior(GTToolBehaviors.DENSE.value())) {
            event.setDamageMultiplier(event.getDamageMultiplier() + 0.5f);
        }
    }

    @SubscribeEvent
    public static void onToolAttributes(ItemAttributeModifierEvent event) {
        var tool = event.getItemStack();
        if (tool.getItem() instanceof IGTTool &&
                ToolHelper.getBehaviorsComponent(tool).hasBehavior(GTToolBehaviors.ORECHIPPER.value())) {
            event.addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(ORECHIPPER_SPEED, -0.2,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.MAINHAND);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        ItemStack tool = player.getMainHandItem();
        if (!(tool.getItem() instanceof IGTTool)) return;
        float bonus = 0;
        for (var behavior : ToolHelper.getBehaviorsComponent(tool).behaviors().values()) {
            bonus += behavior.miningSpeedBonus(tool, player);
        }
        event.setNewSpeed(event.getNewSpeed() * (1 + bonus));
    }

    public static @Nullable LivingEntity meleeAttacker(DamageSource source) {
        if ((source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) ||
                source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) && source.getDirectEntity() == source.getEntity() &&
                source.getDirectEntity() instanceof LivingEntity attacker) return attacker;
        return null;
    }

    @SubscribeEvent
    public static void onMeleeDamage(LivingIncomingDamageEvent event) {
        LivingEntity attacker = meleeAttacker(event.getSource());
        if (attacker == null) return;
        ItemStack tool = attacker.getMainHandItem();
        if (!(tool.getItem() instanceof IGTTool)) return;
        float bonus = 0;
        for (var behavior : ToolHelper.getBehaviorsComponent(tool).behaviors().values()) {
            bonus += behavior.meleeDamageBonus(tool, attacker, event.getEntity());
        }
        event.setAmount(event.getAmount() * (1 + bonus));
    }

    @SubscribeEvent
    public static void afterMeleeDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() + event.getReduction(DamageContainer.Reduction.ABSORPTION) <= 0) return;
        LivingEntity attacker = meleeAttacker(event.getSource());
        if (attacker == null) return;
        ItemStack tool = attacker.getMainHandItem();
        if (!(tool.getItem() instanceof IGTTool)) return;
        for (var behavior : ToolHelper.getBehaviorsComponent(tool).behaviors().values()) {
            behavior.afterMeleeDamage(tool, attacker, event.getEntity());
        }
    }

    /**
     * Handles returning broken stacks for tools
     */
    @SubscribeEvent
    public static void onPlayerDestroyItem(PlayerDestroyItemEvent event) {
        ItemStack original = event.getOriginal();
        InteractionHand hand = event.getHand();
        Player player = event.getEntity();

        if (!(original.getItem() instanceof IGTTool gtTool)) {
            return;
        }
        ItemStack brokenStack = gtTool.getToolStats().getBrokenStack();
        // Transfer over remaining charge to power units
        if (GTCapabilityHelper.getElectricItem(brokenStack) != null && gtTool.isElectric()) {
            long remainingCharge = gtTool.getCharge(original);
            IElectricItem electricStack = GTCapabilityHelper.getElectricItem(brokenStack);
            if (electricStack != null) {
                // update the max charge of the item, if possible
                // applies to items like power units, which can have different max charges depending on their recipe
                if (electricStack instanceof ElectricItem electricItem) {
                    electricItem.setMaxChargeOverride(gtTool.getMaxCharge(original));
                }

                electricStack.charge(Math.min(remainingCharge, gtTool.getMaxCharge(original)), gtTool.getElectricTier(),
                        true, false);
            }
        }
        if (brokenStack.isEmpty()) {
            return;
        }
        if (hand == null) {
            if (!player.addItem(brokenStack)) {
                player.drop(brokenStack, true);
            }
        } else {
            player.setItemInHand(hand, brokenStack);
        }
    }

    /**
     * Handle item frame power unit duping
     */
    @SubscribeEvent
    public static void onPlayerEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack itemStack = event.getItemStack();

        if (!(itemStack.getItem() instanceof IGTTool gtTool) || !(event.getTarget() instanceof ItemFrame itemFrame)) {
            return;
        }
        ItemStack brokenStack = gtTool.getToolStats().getBrokenStack();
        if (!brokenStack.isEmpty()) {
            itemFrame.interact(event.getEntity(), event.getHand());

            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /**
     * Handles saws harvesting ice without leaving water behind
     * Handles mined blocks teleporting straight into inventory
     * Handles drop conversion when a hammer tool (or tool with hard hammer enchantment) is used
     */
    public static List<ItemStack> onHarvestDrops(Player player, ItemStack tool, ServerLevel level,
                                                 BlockPos pos, BlockState state, boolean isSilkTouch,
                                                 int fortuneLevel, List<ItemStack> drops,
                                                 float dropChance) {
        boolean gtTool = tool.getItem() instanceof IGTTool;
        if (gtTool) {
            drops = new ArrayList<>(drops);
            if (!isSilkTouch) {
                ToolHelper.applyHammerDropConversion(level, pos, tool, state, drops, fortuneLevel, dropChance,
                        player.getRandom());
            }
        }
        if (!isSilkTouch && fortuneLevel > 0 && ConfigHolder.INSTANCE.gameplay.enableOreFortune &&
                state.getBlock() instanceof OreBlock) {
            var context = ToolHelper.createBlockLootContext(level, state, new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .withParameter(LootContextParams.TOOL, tool));
            var multiplier = ToolHelper.getOrInitOreDropMultiplier(level.registryAccess());
            List<ItemStack> boostedDrops = new ArrayList<>();
            for (ItemStack drop : drops) {
                ItemStack boosted = multiplier.apply(drop.copy(), context);
                while (!boosted.isEmpty()) {
                    boostedDrops.add(boosted.split(boosted.getMaxStackSize()));
                }
            }
            drops = boostedDrops;
        }
        if (!gtTool) return drops;

        ToolBehaviors behaviorTag = ToolHelper.getBehaviorsComponent(tool);
        Block block = state.getBlock();
        if (!isSilkTouch && state.is(BlockTags.ICE) && behaviorTag.hasBehavior(GTToolBehaviors.HARVEST_ICE.value())) {
            Item iceBlock = block.asItem();
            if (drops.stream().noneMatch(drop -> drop.getItem() == iceBlock)) {
                drops.add(new ItemStack(iceBlock));
                level.getServer().tell(new TickTask(0, () -> {
                    BlockState oldState = level.getBlockState(pos);
                    if (oldState.getFluidState().isSourceOfType(Fluids.WATER)) {
                        // I think it may be a waterlogged block, although the probability is very small
                        BlockState newState = oldState.hasProperty(BlockStateProperties.WATERLOGGED) ?
                                oldState.setValue(BlockStateProperties.WATERLOGGED, false) :
                                Blocks.AIR.defaultBlockState();
                        level.setBlockAndUpdate(pos, newState);
                    }
                }));
                ((IGTTool) tool.getItem()).playSound(player);
            }
        }
        for (var behavior : behaviorTag.behaviors().values()) {
            behavior.onBlockDrops(tool, level, pos, state, player, drops);
        }
        if (tool.has(GTDataComponents.RELOCATE_MINED_BLOCKS)) {
            Iterator<ItemStack> dropItr = drops.iterator();
            while (dropItr.hasNext()) {
                ItemStack dropStack = dropItr.next();
                // Place close to the player for sanity reasons (Instead of XYZ=0,0,0)
                ItemEntity drop = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), dropStack);

                if (isPickupAllowedByEvent(drop, player) && player.addItem(dropStack)) {
                    EventHooks.fireItemPickupPost(drop, player, dropStack.copy());
                    dropItr.remove();
                }

                // Just in case, destroy it
                drop.discard();
            }
        }
        return drops;
    }

    public static boolean isPickupAllowedByEvent(ItemEntity drop, Player player) {
        return !EventHooks.fireItemPickupPre(drop, player).canPickup().isFalse();
    }

    /**
     * Prevents anvil repairing if tools do not have the same material, or if either are electric.
     * Electric tools can still be repaired with ingots in the anvil, but electric tools cannot
     * be combined with other GT tools, electric or otherwise.
     */
    @SubscribeEvent
    public static void onAnvilUpdateEvent(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!(left.getItem() instanceof IGTTool leftTool)) return;
        if (right.getItem() instanceof IGTTool rightTool && (leftTool.isElectric() || rightTool.isElectric() ||
                leftTool.getToolMaterial(left) != rightTool.getToolMaterial(right))) {
            event.setCanceled(true);
            return;
        }
        if (!event.getOutput().isEmpty() || !isPatchingRepair(left, right)) return;
        int perItem = Math.max(1, left.getMaxDamage() / 8);
        int used = Math.min(right.getCount(), Math.ceilDiv(left.getDamageValue(), perItem));
        ItemStack result = left.copy();
        result.setDamageValue((int) Math.max(0L, left.getDamageValue() - (long) used * perItem));
        String name = event.getName();
        long cost = 0;
        if (name != null && (name.isBlank() ? left.has(DataComponents.CUSTOM_NAME) :
                !name.equals(left.getHoverName().getString()))) {
            if (name.isBlank()) result.remove(DataComponents.CUSTOM_NAME);
            else result.set(DataComponents.CUSTOM_NAME, Component.literal(name));
            cost = Math.min(39L, 1L + left.getOrDefault(DataComponents.REPAIR_COST, 0));
        }
        event.setOutput(result);
        event.setMaterialCost(used);
        event.setCost(cost);
    }

    public static boolean isPatchingRepair(ItemStack tool, ItemStack ingredient) {
        return tool.getItem() instanceof IGTTool && tool.isDamaged() && !ingredient.isEmpty() &&
                ToolHelper.getBehaviorsComponent(tool).hasBehavior(GTToolBehaviors.PATCHING.value()) &&
                tool.getItem().isValidRepairItem(tool, ingredient);
    }

    @SubscribeEvent
    public static void onPlayerKilledEntity(LivingDropsEvent event) {
        Entity entity = event.getSource().getEntity();
        if (!(entity instanceof Player player)) {
            return;
        }
        ItemStack tool = player.getMainHandItem();

        if (tool.getItem() instanceof IGTTool) {
            for (var behavior : ToolHelper.getBehaviorsComponent(tool).behaviors().values()) {
                behavior.onMobDrops(tool, player, event);
                if (event.isCanceled()) return;
            }
        }
        if (!tool.has(GTDataComponents.RELOCATE_MOB_DROPS)) {
            return;
        }
        Iterator<ItemEntity> dropItr = event.getDrops().iterator();

        while (dropItr.hasNext()) {
            ItemEntity drop = dropItr.next();
            ItemStack dropStack = drop.getItem();

            if (isPickupAllowedByEvent(drop, player) && player.addItem(dropStack)) {
                EventHooks.fireItemPickupPost(drop, player, dropStack.copy());
                dropItr.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerClosing(ServerStoppingEvent event) {
        ToolHelper.clearCachedLootModifiers();
    }
}
