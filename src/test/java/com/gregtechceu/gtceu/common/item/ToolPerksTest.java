package com.gregtechceu.gtceu.common.item;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.api.item.datacomponents.ToolBehaviors;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTMobEffects;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;
import com.gregtechceu.gtceu.common.item.datacomponents.BloodReserve;
import com.gregtechceu.gtceu.common.item.tool.ToolEventHandlers;
import com.gregtechceu.gtceu.common.item.tool.behavior.MaterialToolTrait;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.UUID;

import static com.gregtechceu.gtceu.common.item.tool.behavior.MaterialToolTrait.*;

@GameTestHolder(GTCEu.MOD_ID)
@PrefixGameTestTemplate(false)
public class ToolPerksTest {

    private static ItemStack tool(GTToolType type, MaterialToolTrait... perks) {
        var stack = ToolHelper.get(type, GTMaterials.Invar.value());
        stack.set(GTDataComponents.TOOL_BEHAVIORS, new ToolBehaviors(List.of(perks)));
        stack.remove(GTDataComponents.MATERIAL_TOOL_BEHAVIORS);
        return stack;
    }

    @GameTest(template = "empty_5x5")
    public static void solarInventoryTools(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "SolarTester"));
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        player.setPos(pos.getX() + 0.5, level.getMaxBuildHeight() - 2, pos.getZ() + 0.5);
        var pick = tool(GTToolType.PICKAXE, SOLAR);
        var drill = ((IGTTool) ToolHelper.get(GTToolType.DRILL_LV, GTMaterials.Invar).getItem()).get(0, 5000);
        drill.set(GTDataComponents.TOOL_BEHAVIORS, new ToolBehaviors(List.of(SOLAR)));
        var battery = GTCapabilityHelper.getElectricItem(drill);
        pick.setDamageValue(1);
        drill.setDamageValue(1);
        player.getInventory().setItem(9, pick);
        player.getInventory().setItem(10, drill);
        var initial = pick.copy();
        long time = level.getDayTime();
        float rain = level.getRainLevel(1);
        float thunder = level.getThunderLevel(1);
        try {
            level.setRainLevel(0);
            level.setThunderLevel(0);
            helper.setDayTime(6000);
            level.updateSkyBrightness();
            for (int i = 0; i < 399; i++) player.getInventory().tick();
            helper.assertTrue(pick.getDamageValue() == 1 && drill.getDamageValue() == 1 && battery.getCharge() == 1596,
                    "Solar charged at the wrong rate or repaired early");
            helper.assertTrue(((IGTTool) pick.getItem()).matchesSwingWeapon(initial, pick, 0, 0),
                    "Partial Solar progress interrupted attack");
            helper.setNight();
            level.updateSkyBrightness();
            player.getInventory().tick();
            helper.assertTrue(pick.getDamageValue() == 1 && battery.getCharge() == 1596, "Solar worked at night");
            helper.setDayTime(6000);
            level.updateSkyBrightness();
            player.setPos(player.getX(), level.getMinBuildHeight() - 3, player.getZ());
            player.getInventory().tick();
            helper.assertTrue(pick.getDamageValue() == 1 && battery.getCharge() == 1596, "Solar worked underground");
            player.setPos(player.getX(), level.getMaxBuildHeight() - 2, player.getZ());
            player.getInventory().tick();
            helper.assertTrue(!pick.isDamaged() && drill.getDamageValue() == 1 && battery.getCharge() == 1600,
                    "Partial exposure failed to resume or electric repair ran at ordinary speed");
            for (int i = 0; i < 399; i++) player.getInventory().tick();
            helper.assertTrue(drill.getDamageValue() == 1, "Electric tool repaired before 40 seconds");
            player.getInventory().tick();
            helper.assertTrue(!drill.isDamaged() && battery.getCharge() == 3200, "Electric repair or charge at 40s");
            player.getInventory().tick();
            helper.assertTrue(battery.getCharge() == 3204, "Full durability stopped charging");
            battery.charge(1795, battery.getTier(), true, false);
            drill.setDamageValue(1);
            for (int i = 0; i < 800; i++) player.getInventory().tick();
            helper.assertTrue(!drill.isDamaged() && battery.getCharge() == battery.getMaxCharge(),
                    "Full battery blocked repair or overcharged");
        } finally {
            level.setDayTime(time);
            level.setRainLevel(rain);
            level.setThunderLevel(thunder);
            level.updateSkyBrightness();
        }
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void reliableMining(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "ReliableMiner"));
        player.setGameMode(GameType.SURVIVAL);
        var pos = new BlockPos(2, 2, 2);
        var worldPos = helper.absolutePos(pos);
        var pick = ToolHelper.get(GTToolType.PICKAXE, GTMaterials.WroughtIron);
        var sword = ToolHelper.get(GTToolType.SWORD, GTMaterials.WroughtIron);
        var stone = Blocks.STONE.defaultBlockState();
        var log = Blocks.OAK_LOG.defaultBlockState();
        var obsidian = Blocks.OBSIDIAN.defaultBlockState();
        var web = Blocks.COBWEB.defaultBlockState();
        var pickItem = (IGTTool) pick.getItem();
        var swordItem = (IGTTool) sword.getItem();
        helper.assertTrue(pick.getDestroySpeed(stone) == pickItem.getTotalToolSpeed() &&
                pick.getDestroySpeed(log) == pick.getDestroySpeed(stone) * 0.5F, "Pickaxe speed on stone and wood");
        helper.assertTrue(sword.getDestroySpeed(stone) == swordItem.getTotalToolSpeed() * 0.5F &&
                sword.getDestroySpeed(web) == 15, "Sword speed on stone and cobwebs");
        helper.assertFalse(sword.isCorrectToolForDrops(obsidian), "Sword bypassed the obsidian tier");
        helper.assertFalse(pick.isCorrectToolForDrops(obsidian), "Pickaxe bypassed the obsidian tier");
        helper.assertFalse(ToolHelper.get(GTToolType.SWORD, GTMaterials.Iron).isCorrectToolForDrops(stone),
                "Ordinary iron sword inherited Reliable");
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        helper.setBlock(pos, stone);
        helper.assertTrue(player.gameMode.destroyBlock(worldPos), "Sword failed to break stone");
        helper.assertItemEntityPresent(Items.COBBLESTONE, pos, 1);
        int swordCost = swordItem.getToolStats().getToolDamagePerBlockBreak(sword);
        helper.assertTrue(sword.getDamageValue() == 2 * swordCost, "Sword wear on stone");
        sword.mineBlock(level, web, worldPos, player);
        helper.assertTrue(sword.getDamageValue() == 3 * swordCost, "Sword wear on cobweb");
        player.setItemSlot(EquipmentSlot.MAINHAND, pick);
        pick.mineBlock(level, log, worldPos, player);
        int pickCost = pickItem.getToolStats().getToolDamagePerBlockBreak(pick);
        helper.assertTrue(pick.getDamageValue() == 2 * pickCost, "Pickaxe wear on wood");
        pick.mineBlock(level, stone, worldPos, player);
        helper.assertTrue(pick.getDamageValue() == 3 * pickCost, "Pickaxe wear on stone");
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void leechingKills(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var sword = tool(GTToolType.SWORD, LEECHING);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        var attack = player.damageSources().playerAttack(player);
        helper.spawn(EntityType.COW, 2, 2, 2).hurt(attack, 100);
        var arrow = EntityType.ARROW.create(helper.getLevel());
        helper.spawn(EntityType.ZOMBIE, 2, 2, 2).hurt(player.damageSources().arrow(arrow, player), 100);
        helper.assertFalse(sword.has(GTDataComponents.BLOOD_RESERVE), "Passive or projectile kill stored blood");
        var before = sword.copy();
        helper.spawn(EntityType.ZOMBIE, 2, 2, 2).hurt(attack, 100);
        var reserve = sword.get(GTDataComponents.BLOOD_RESERVE);
        long now = helper.getLevel().getGameTime();
        helper.assertTrue(new BloodReserve(1, now + 320).equals(reserve), "First hostile kill or cooldown");
        helper.spawn(EntityType.ZOMBIE, 2, 2, 2).hurt(attack, 100);
        helper.assertTrue(sword.get(GTDataComponents.BLOOD_RESERVE).equals(reserve), "Second kill bypassed cooldown");
        helper.assertTrue(reserve.onKill(now + 319).points() == 1 && reserve.onKill(now + 320).points() == 2,
                "16-second cooldown boundary");
        helper.assertTrue(new BloodReserve(20, 0).onKill(now).points() == 20, "Blood overflow");
        helper.assertTrue(((IGTTool) sword.getItem()).matchesSwingWeapon(before, sword, 0, 0),
                "Blood gain interrupted attack progress");
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void leechingHealing(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var main = tool(GTToolType.SWORD, LEECHING);
        main.set(GTDataComponents.BLOOD_RESERVE, new BloodReserve(1, 320));
        var off = main.copy();
        player.getInventory().setItem(9, off);
        player.setHealth(10);
        player.getFoodData().setFoodLevel(17);
        var tick = new PlayerTickEvent.Post(player);
        player.tickCount = 100;
        ToolEventHandlers.onLeechingHeal(tick);
        helper.assertTrue(player.getHealth() == 10, "Inventory tool healed");
        player.getInventory().removeItemNoUpdate(9);
        player.setItemSlot(EquipmentSlot.OFFHAND, off);
        player.setItemSlot(EquipmentSlot.MAINHAND, main);
        player.tickCount = 199;
        ToolEventHandlers.onLeechingHeal(tick);
        helper.assertTrue(player.getHealth() == 10, "Healed before next pulse");
        player.tickCount = 200;
        player.getFoodData().setFoodLevel(18);
        ToolEventHandlers.onLeechingHeal(tick);
        player.getFoodData().setFoodLevel(17);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100));
        ToolEventHandlers.onLeechingHeal(tick);
        helper.assertTrue(player.getHealth() == 10, "Healed alongside food or regeneration");
        player.removeEffect(MobEffects.REGENERATION);
        player.setHealth(player.getMaxHealth());
        ToolEventHandlers.onLeechingHeal(tick);
        helper.assertTrue(main.get(GTDataComponents.BLOOD_RESERVE).points() == 1, "Spent blood at full health");
        player.setHealth(10);
        ToolEventHandlers.onLeechingHeal(tick);
        helper.assertTrue(player.getHealth() == 11 && main.get(GTDataComponents.BLOOD_RESERVE)
                .equals(new BloodReserve(0, 320)) && off.get(GTDataComponents.BLOOD_RESERVE).points() == 1,
                "Dual wielding should heal once and preserve the weapon cooldown");
        player.tickCount += 100;
        ToolEventHandlers.onLeechingHeal(tick);
        helper.assertTrue(player.getHealth() == 12 && off.get(GTDataComponents.BLOOD_RESERVE).points() == 0,
                "Off-hand reserve did not heal");
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void criticalHitsAndOre(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool(GTToolType.PICKAXE, DENSE));
        var mob = helper.spawn(EntityType.COW, 2, 2, 2);
        var crit = NeoForge.EVENT_BUS.post(new CriticalHitEvent(player, mob, 1.5f, true));
        var ordinary = NeoForge.EVENT_BUS.post(new CriticalHitEvent(player, mob, 1, false));
        helper.assertTrue(crit.getDamageMultiplier() == 2 && ordinary.getDamageMultiplier() == 1, "Critical multiplier");
        var pick = tool(GTToolType.PICKAXE, ORECHIPPER);
        var speed = new AttributeInstance(Attributes.ATTACK_SPEED, ignored -> {});
        pick.forEachModifier(EquipmentSlot.MAINHAND, (attr, modifier) -> {
            if (attr.equals(Attributes.ATTACK_SPEED)) speed.addTransientModifier(modifier);
        });
        helper.assertTrue(Math.abs(speed.getValue() - 1.2 * 0.8) < 0.001, "Orechipper swing speed");
        var ore = ChemicalHelper.getBlock(TagPrefix.ore, GTMaterials.Tin).defaultBlockState();
        var crushed = ChemicalHelper.get(TagPrefix.crushed, GTMaterials.Tin);
        for (int seed = 0; seed < 32; seed++) {
            player.getRandom().setSeed(seed);
            var drops = ToolEventHandlers.onHarvestDrops(player, pick, helper.getLevel(), BlockPos.ZERO, ore,
                    true, 0, List.of(new ItemStack(ore.getBlock())), 1);
            boolean proc = RandomSource.create(seed).nextInt(4) == 0;
            helper.assertTrue(drops.size() == (proc ? 2 : 1) && drops.getFirst().is(ore.getBlock().asItem()),
                    "Silk Touch ore roll replaced the original drop");
            if (proc) helper.assertTrue(ItemStack.matches(drops.getLast(), crushed), "Wrong crushed material or count");
            if (proc) {
                player.getRandom().setSeed(seed);
                var vanilla = ToolEventHandlers.onHarvestDrops(player, pick, helper.getLevel(), BlockPos.ZERO,
                        Blocks.IRON_ORE.defaultBlockState(), true, 0, List.of(new ItemStack(Blocks.IRON_ORE)), 1);
                helper.assertTrue(vanilla.size() == 2 && ItemStack.matches(vanilla.getLast(),
                        ChemicalHelper.get(TagPrefix.crushed, GTMaterials.Iron)), "Vanilla ore material lookup");
            }
        }
        var noOre = ToolEventHandlers.onHarvestDrops(player, pick, helper.getLevel(), BlockPos.ZERO,
                Blocks.STONE.defaultBlockState(), true, 0, List.of(), 1);
        helper.assertTrue(noOre.isEmpty(), "Stone generated crushed ore");
        helper.succeed();
    }

    @GameTest(template = "empty_5x5", timeoutTicks = 215)
    public static void crushingCooldown(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hammer = tool(GTToolType.HARD_HAMMER, CRUSHING);
        player.setItemSlot(EquipmentSlot.MAINHAND, hammer);
        var first = helper.spawn(EntityType.COW, 1, 2, 1);
        var second = helper.spawn(EntityType.COW, 3, 2, 3);
        first.hurt(player.damageSources().playerAttack(player), 1);
        var slow = first.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        helper.assertTrue(slow != null && slow.getAmplifier() == 2 && slow.getDuration() == 60, "Slowness III");
        helper.runAfterDelay(199, () -> {
            CRUSHING.afterMeleeDamage(hammer, player, second);
            helper.assertFalse(second.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Cooldown bypassed by switching targets");
        });
        helper.runAfterDelay(200, () -> {
            CRUSHING.afterMeleeDamage(hammer, player, second);
            helper.assertTrue(second.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Crushing did not recharge");
            helper.succeed();
        });
    }

    @GameTest(template = "empty_5x5", timeoutTicks = 930)
    public static void delayedBleedingAndCrash(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var other = helper.makeMockPlayer(GameType.SURVIVAL);
        var sword = tool(GTToolType.SWORD, BLEED_CRASH);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        var mob = helper.spawn(EntityType.COW, 2, 2, 2);
        mob.setNoAi(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        mob.setHealth(400);
        mob.hurt(player.damageSources().playerAttack(player), 1);
        helper.assertTrue(mob.getEffect(GTMobEffects.BLEEDING).getAmplifier() == 0, "First stack");
        helper.runAfterDelay(50, () -> {
            BLEED_CRASH.afterMeleeDamage(sword, other, mob);
            var effect = mob.getEffect(GTMobEffects.BLEEDING);
            helper.assertTrue(effect.getAmplifier() == 0 && effect.getDuration() == 400, "Per-target cooldown and refresh");
        });
        for (int i = 1; i <= 9; i++) {
            int amplifier = i;
            helper.runAfterDelay(i * 100, () -> {
                BLEED_CRASH.afterMeleeDamage(sword, player, mob);
                helper.assertTrue(mob.getEffect(GTMobEffects.BLEEDING).getAmplifier() == amplifier, "Lost bleed stack");
            });
        }
        helper.runAfterDelay(901, () -> {
            float before = mob.getHealth();
            mob.invulnerableTime = 20;
            BLEED_CRASH.afterMeleeDamage(sword, player, mob);
            helper.assertTrue(before - mob.getHealth() == 30 && !mob.hasEffect(GTMobEffects.BLEEDING), "Capped crash");
            var small = helper.spawn(EntityType.COW, 1, 2, 1);
            small.addEffect(new MobEffectInstance(GTMobEffects.BLEEDING, 400, 9));
            float health = small.getHealth();
            small.hurt(player.damageSources().playerAttack(player), 1);
            helper.assertTrue(health - small.getHealth() == 1 + small.getMaxHealth() * 0.1f, "Uncapped melee crash");
            helper.succeed();
        });
    }

    @GameTest(template = "empty_5x5", timeoutTicks = 455)
    public static void bleedIntervalsAndExpiry(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var sword = tool(GTToolType.SWORD, BLEED_CRASH);
        var one = helper.spawn(EntityType.COW, 1, 2, 1);
        var ten = helper.spawn(EntityType.COW, 3, 2, 3);
        one.setNoAi(true);
        ten.setNoAi(true);
        BLEED_CRASH.afterMeleeDamage(sword, player, one);
        BLEED_CRASH.afterMeleeDamage(sword, player, ten);
        ten.addEffect(new MobEffectInstance(GTMobEffects.BLEEDING, 400, 9));
        helper.runAfterDelay(40, () -> BLEED_CRASH.afterMeleeDamage(sword, player, one));
        helper.runAfterDelay(108, () -> helper.assertTrue(ten.getHealth() == ten.getMaxHealth(), "Ten stacks pulsed early"));
        helper.runAfterDelay(112, () -> helper.assertTrue(ten.getHealth() == ten.getMaxHealth() - 1, "Ten-stack interval"));
        helper.runAfterDelay(198, () -> {
            helper.assertTrue(one.getHealth() == one.getMaxHealth(), "One stack pulsed early");
            one.hurt(player.damageSources().playerAttack(player), 2);
        });
        helper.runAfterDelay(202, () -> helper.assertTrue(one.getHealth() == one.getMaxHealth() - 3, "DoT inside i-frames"));
        helper.runAfterDelay(405, () -> helper.assertTrue(one.hasEffect(GTMobEffects.BLEEDING), "Refresh ignored"));
        helper.runAfterDelay(445, () -> {
            helper.assertFalse(one.hasEffect(GTMobEffects.BLEEDING), "Bleeding did not expire");
            helper.succeed();
        });
    }

    @GameTest(template = "empty_5x5")
    public static void mendingPowerSources(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pick = tool(GTToolType.PICKAXE, MENDING);
        var drill = ((IGTTool) ToolHelper.get(GTToolType.DRILL_LV, GTMaterials.Invar.value()).getItem()).get(0, 1000);
        drill.set(GTDataComponents.TOOL_BEHAVIORS, new ToolBehaviors(List.of(MENDING)));
        var enabled = GTItems.BATTERY_LV_SODIUM.asStack();
        var battery = GTCapabilityHelper.getElectricItem(enabled);
        player.getInventory().setItem(9, enabled);
        battery.charge(2000, battery.getTier(), true, false);
        pick.setDamageValue(3);
        drill.setDamageValue(3);
        player.tickCount = 20;
        MENDING.inventoryTick(pick, player, false);
        helper.assertTrue(pick.getDamageValue() == 3 && battery.getCharge() == 2000, "Disabled battery used");
        battery.setDischargeMode(true);
        player.tickCount = 19;
        MENDING.inventoryTick(pick, player, false);
        helper.assertTrue(pick.getDamageValue() == 3, "Early repair");
        player.tickCount = 20;
        MENDING.inventoryTick(pick, player, false);
        helper.assertTrue(pick.getDamageValue() == 2 && battery.getCharge() == 1000, "Inventory payment");
        var own = GTCapabilityHelper.getElectricItem(drill);
        own.charge(1000, own.getTier(), true, false);
        MENDING.inventoryTick(drill, player, false);
        MENDING.inventoryTick(drill, player, false);
        helper.assertTrue(drill.getDamageValue() == 2 && own.getCharge() == 0 && battery.getCharge() == 1000,
                "Electric tool used the wrong source");
        battery.discharge(1, battery.getTier(), true, false, false);
        MENDING.inventoryTick(pick, player, false);
        helper.assertTrue(pick.getDamageValue() == 2 && battery.getCharge() == 999, "Unaffordable repair consumed EU");
        var second = GTItems.BATTERY_LV_SODIUM.asStack();
        var otherBattery = GTCapabilityHelper.getElectricItem(second);
        otherBattery.charge(1, otherBattery.getTier(), true, false);
        otherBattery.setDischargeMode(true);
        player.getInventory().setItem(10, second);
        player.tickCount = 40;
        MENDING.inventoryTick(pick, player, false);
        helper.assertTrue(pick.getDamageValue() == 1 && battery.getCharge() + otherBattery.getCharge() == 0,
                "Two enabled batteries could not pay one repair");
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void patchingAnvil(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new AnvilMenu(1, player.getInventory());
        var iron = ToolHelper.get(GTToolType.PICKAXE, GTMaterials.Iron.value());
        var material = new ItemStack(Items.IRON_INGOT, 3);
        int perItem = iron.getMaxDamage() / 8;
        iron.setDamageValue(perItem + 1);
        iron.set(DataComponents.REPAIR_COST, 7);
        menu.getSlot(0).set(iron);
        menu.getSlot(1).set(material.copyWithCount(1));
        var result = menu.getSlot(2);
        helper.assertTrue(result.getItem().getDamageValue() == 1 && menu.getCost() == 0, "Half-rate material repair");
        menu.getSlot(1).set(material);
        helper.assertTrue(menu.repairItemCountCost == 2 && result.mayPickup(player), "Free Survival pickup");
        menu.clicked(2, 0, ClickType.PICKUP, player);
        var repaired = menu.getCarried();
        helper.assertTrue(!repaired.isEmpty() && repaired.getDamageValue() == 0 &&
                repaired.getOrDefault(DataComponents.REPAIR_COST, 0) == 7 && menu.getSlot(1).getItem().getCount() == 1,
                "Wrong material consumption or prior work");
        menu.setCarried(ItemStack.EMPTY);
        menu.getSlot(1).set(ItemStack.EMPTY);
        menu.getSlot(0).set(repaired);
        menu.setItemName("Repaired pick");
        helper.assertTrue(menu.getCost() == 8 && !result.mayPickup(player), "Free repair leaked into rename");
        helper.succeed();
    }
}
