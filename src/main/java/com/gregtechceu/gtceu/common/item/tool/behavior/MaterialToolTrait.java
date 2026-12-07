package com.gregtechceu.gtceu.common.item.tool.behavior;

import com.gregtechceu.gtceu.api.block.OreBlock;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.api.item.tool.behavior.IToolBehavior;
import com.gregtechceu.gtceu.api.item.tool.behavior.ToolBehaviorType;
import com.gregtechceu.gtceu.common.data.GTToolBehaviors;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;
import com.gregtechceu.gtceu.common.effect.BleedingEffect;
import com.gregtechceu.gtceu.common.item.datacomponents.BloodReserve;
import com.gregtechceu.gtceu.common.item.datacomponents.MomentumStreak;
import com.gregtechceu.gtceu.common.item.tool.ToolEventHandlers;
import com.gregtechceu.gtceu.utils.GTUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Built-in traits that packs can opt into for a material or a material/tool pair. */
public enum MaterialToolTrait implements IToolBehavior<MaterialToolTrait> {

    ALIEN(() -> GTToolBehaviors.ALIEN.value()) {
        @Override
        public float miningSpeedBonus(ItemStack tool, Player player) { return armorBonus(player); }

        @Override
        public float meleeDamageBonus(ItemStack tool, LivingEntity attacker, LivingEntity target) {
            return armorBonus(attacker);
        }

        private float armorBonus(LivingEntity holder) {
            double armor = Math.clamp(holder.getAttributeValue(Attributes.ARMOR), 0, 20);
            return (float) (0.10 - 0.015 * armor);
        }
    },
    VELOCITY(() -> GTToolBehaviors.VELOCITY.value()) {
        // Travel per tick at normal ground walking and sprinting speed.
        private static final double WALK_SPEED = 4.32 / 20;
        private static final double SPRINT_SPEED = 5.61 / 20;
        private static final double DAMAGE_SCALE = 0.10 / Math.log(SPRINT_SPEED / WALK_SPEED);

        @Override
        public float meleeDamageBonus(ItemStack tool, LivingEntity attacker, LivingEntity target) {
            if (!(attacker instanceof Player player)) return 0;
            double speed = player.getKnownMovement().length();
            if (speed <= WALK_SPEED) return 0;
            return (float) Math.min(1, DAMAGE_SCALE * Math.log(speed / WALK_SPEED));
        }
    },
    MOMENTUM(() -> GTToolBehaviors.MOMENTUM.value()) {
        @Override
        public float miningSpeedBonus(ItemStack tool, Player player) {
            return streak(tool, player.level().getGameTime()) / 100f;
        }

        @Override
        public void afterBlockRemoval(ItemStack tool, ServerLevel level, BlockPos pos, Player player) {
            long now = level.getGameTime();
            int count = streak(tool, now);
            tool.set(GTDataComponents.MOMENTUM_STREAK, new MomentumStreak(
                    count == Integer.MAX_VALUE ? count : count + 1, now));
        }
    },
    SHARPENING(() -> GTToolBehaviors.SHARPENING.value()) {
        @Override
        public float miningSpeedBonus(ItemStack tool, Player player) { return 0.5f * wearFraction(tool); }

        @Override
        public float meleeDamageBonus(ItemStack tool, LivingEntity target) { return 0.5f * wearFraction(tool); }
    },
    CRUMBLING(() -> GTToolBehaviors.CRUMBLING.value()) {
        @Override
        public float miningSpeedBonus(ItemStack tool, Player player) { return crumblingBonus(tool); }

        @Override
        public float meleeDamageBonus(ItemStack tool, LivingEntity target) { return crumblingBonus(tool); }
    },
    BLEED_CRASH(() -> GTToolBehaviors.BLEED_CRASH.value()) {
        @Override
        public void afterMeleeDamage(ItemStack tool, LivingEntity attacker, LivingEntity target) {
            BleedingEffect.onHit(attacker, target);
        }
    },
    DENSE(() -> GTToolBehaviors.DENSE.value()),
    PATCHING(() -> GTToolBehaviors.PATCHING.value()),
    RELIABLE(() -> GTToolBehaviors.RELIABLE.value()),
    SOLAR(() -> GTToolBehaviors.SOLAR.value()) {
        @Override
        public void inventoryTick(ItemStack tool, Player holder, boolean mining) {
            boolean electric = tool.getItem() instanceof IGTTool gtTool && gtTool.isElectric();
            boolean damaged = tool.isDamaged();
            if (!damaged) {
                if (tool.has(GTDataComponents.SOLAR_REPAIR_TICKS)) tool.remove(GTDataComponents.SOLAR_REPAIR_TICKS);
                if (!electric) return;
            }
            var level = holder.level();
            if (!level.dimensionType().hasSkyLight() || !GTUtil.canSeeSunClearly(level, holder.blockPosition())) return;
            if (electric) {
                var battery = GTCapabilityHelper.getElectricItem(tool);
                if (battery != null && battery.getCharge() < battery.getMaxCharge()) {
                    battery.charge(4, battery.getTier(), false, false);
                }
            }
            if (damaged) {
                int ticks = tool.getOrDefault(GTDataComponents.SOLAR_REPAIR_TICKS, 0) + 1;
                if (ticks >= (electric ? 800 : 400)) {
                    tool.setDamageValue(tool.getDamageValue() - 1);
                    tool.remove(GTDataComponents.SOLAR_REPAIR_TICKS);
                } else {
                    tool.set(GTDataComponents.SOLAR_REPAIR_TICKS, ticks);
                }
            }
        }
    },
    LEECHING(() -> GTToolBehaviors.LEECHING.value()) {
        @Override
        public void onMeleeKill(ItemStack tool, Player player, LivingEntity target) {
            if (!(target instanceof Enemy)) return;
            var reserve = tool.getOrDefault(GTDataComponents.BLOOD_RESERVE, BloodReserve.EMPTY);
            var filled = reserve.onKill(player.level().getGameTime());
            if (filled != reserve) tool.set(GTDataComponents.BLOOD_RESERVE, filled);
        }
    },
    CRUSHING(() -> GTToolBehaviors.CRUSHING.value()) {
        @Override
        public void afterMeleeDamage(ItemStack tool, LivingEntity attacker, LivingEntity target) {
            long now = attacker.level().getGameTime();
            var data = attacker.getPersistentData();
            if (target.isAlive() && now >= data.getLong("gtceu:crushing_ready") &&
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), attacker)) {
                data.putLong("gtceu:crushing_ready", now + 200);
            }
        }
    },
    ORECHIPPER(() -> GTToolBehaviors.ORECHIPPER.value()) {
        @Override
        public void onBlockDrops(ItemStack tool, ServerLevel level, BlockPos pos, BlockState state, Player player,
                                 List<ItemStack> drops) {
            if (!(state.getBlock() instanceof OreBlock) && !state.is(Tags.Blocks.ORES)) return;
            if (player.getRandom().nextInt(4) != 0) return;
            var entry = ChemicalHelper.getMaterialEntry(state.getBlock());
            var material = state.getBlock() instanceof OreBlock ore ? ore.material :
                    entry == null ? null : entry.material();
            if (material == null) return;
            ItemStack crushed = ChemicalHelper.get(TagPrefix.crushed, material);
            if (!crushed.isEmpty()) drops.add(crushed.copyWithCount(1));
        }
    },
    MENDING(() -> GTToolBehaviors.MENDING.value()) {
        @Override
        public void inventoryTick(ItemStack tool, Player holder, boolean mining) {
            if (holder.tickCount % 20 == 0 && tool.isDamaged() && ToolMending.payRepair(tool, holder)) {
                tool.setDamageValue(tool.getDamageValue() - 1);
            }
        }
    },
    GAMBLING(() -> GTToolBehaviors.GAMBLING.value()) {
        @Override
        public void onBlockDrops(ItemStack tool, ServerLevel level, BlockPos pos, BlockState state, Player player,
                                 List<ItemStack> drops) {
            var it = drops.listIterator();
            while (it.hasNext()) {
                ItemStack drop = it.next();
                switch (dropMultiplier(player.getRandom())) {
                    case 0 -> it.remove();
                    case 2 -> it.add(drop.copy());
                }
            }
        }

        @Override
        public void onMobDrops(ItemStack tool, Player player, LivingDropsEvent event) {
            if (event.getEntity() instanceof Player || ToolEventHandlers.meleeAttacker(event.getSource()) != player)
                return;

            var copies = new ArrayList<ItemEntity>();
            var it = event.getDrops().iterator();
            while (it.hasNext()) {
                ItemEntity drop = it.next();
                switch (dropMultiplier(player.getRandom())) {
                    case 0 -> it.remove();
                    case 2 -> {
                        ItemEntity copy = drop.copy();
                        copy.setTarget(drop.getTarget());
                        copy.setPickUpDelay(drop.pickupDelay);
                        copy.setDeltaMovement(drop.getDeltaMovement());
                        copies.add(copy);
                    }
                }
            }
            event.getDrops().addAll(copies);
        }
    },
    PROSPECTOR(() -> GTToolBehaviors.PROSPECTOR.value()),
    ENERGIZED(() -> GTToolBehaviors.ENERGIZED.value()) {
        @Override
        public boolean waiveEnergyCost(ItemStack tool, RandomSource random) { return random.nextInt(4) == 0; }
    },
    ANTICIPATION(() -> GTToolBehaviors.ANTICIPATION.value()) {
        @Override
        public void inventoryTick(ItemStack tool, boolean mining) {
            int ticks = charge(tool);
            if (!mining && ticks < MAX_CHARGE_TICKS) tool.set(GTDataComponents.ANTICIPATION_TICKS, ticks + 1);
        }

        @Override
        public float miningSpeedBonus(ItemStack tool, Player player) { return (charge(tool) / 20) / 100f; }

        @Override
        public float meleeDamageBonus(ItemStack tool, LivingEntity target) {
            return target instanceof Player ? 0 : (charge(tool) / 20) / 200f;
        }

        @Override
        public void afterMeleeDamage(ItemStack tool, LivingEntity target) {
            if (!(target instanceof Player)) tool.remove(GTDataComponents.ANTICIPATION_TICKS);
        }

        @Override
        public void afterBlockRemoval(ItemStack tool, ServerLevel level, BlockPos pos, Player player) {
            tool.remove(GTDataComponents.ANTICIPATION_TICKS);
        }
    };

    public static final int MAX_CHARGE_TICKS = 20 * 500;
    private final Supplier<ToolBehaviorType<MaterialToolTrait>> type;

    MaterialToolTrait(Supplier<ToolBehaviorType<MaterialToolTrait>> type) {
        this.type = type;
    }

    private static int charge(ItemStack tool) {
        return tool.getOrDefault(GTDataComponents.ANTICIPATION_TICKS, 0);
    }

    private static int streak(ItemStack tool, long now) {
        MomentumStreak state = tool.get(GTDataComponents.MOMENTUM_STREAK);
        return state == null ? 0 : state.countAt(now);
    }

    private static float wearFraction(ItemStack tool) {
        if (!tool.isDamageableItem()) return 0;
        // GT tools can spend one more use when damage equals MAX_DAMAGE.
        return (float) tool.getDamageValue() / tool.getMaxDamage();
    }

    private static float crumblingBonus(ItemStack tool) {
        return 0.25f - 0.75f * wearFraction(tool);
    }

    private static int dropMultiplier(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 2 ? 0 : roll < 5 ? 2 : 1;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    @Override
    public ToolBehaviorType<MaterialToolTrait> getType() { return type.get(); }

    @Override
    public void addInformation(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = "item.gtceu.tool.behavior." + id();
        if (this == ANTICIPATION) {
            tooltip.add(Component.translatable(key, charge(stack) / 20));
            tooltip.add(Component.translatable(key + ".description"));
        } else if (this == LEECHING) {
            tooltip.add(Component.translatable(key, stack.getOrDefault(GTDataComponents.BLOOD_RESERVE,
                    BloodReserve.EMPTY).points(), BloodReserve.CAPACITY));
            tooltip.add(Component.translatable(key + ".description"));
        } else {
            tooltip.add(Component.translatable(key));
        }
    }
}
