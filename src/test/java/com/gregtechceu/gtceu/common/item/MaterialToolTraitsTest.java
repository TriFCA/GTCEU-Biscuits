package com.gregtechceu.gtceu.common.item;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.api.item.datacomponents.ToolBehaviors;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.common.data.GTMaterialItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;
import com.gregtechceu.gtceu.common.item.datacomponents.MomentumStreak;
import com.gregtechceu.gtceu.common.item.tool.behavior.MaterialToolTrait;
import com.gregtechceu.gtceu.common.item.tool.behavior.OreProximity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.gregtechceu.gtceu.common.item.tool.behavior.MaterialToolTrait.*;

@GameTestHolder(GTCEu.MOD_ID)
@PrefixGameTestTemplate(false)
public class MaterialToolTraitsTest {

    private static ItemStack pick(MaterialToolTrait... traits) {
        ItemStack stack = ToolHelper.get(GTToolType.PICKAXE, GTMaterials.Steel.value());
        stack.set(GTDataComponents.TOOL_BEHAVIORS, new ToolBehaviors(List.of(traits)));
        return stack;
    }

    @GameTest(template = "empty_5x5")
    public static void weaponContinuityDuringWindup(GameTestHelper helper) {
        ItemStack started = ToolHelper.get(GTToolType.SWORD, GTMaterials.Steel.value());
        IGTTool weapon = (IGTTool) started.getItem();
        ItemStack charging = started.copy();
        var registries = helper.getLevel().registryAccess();
        for (int tick = 1; tick <= 25; tick++) {
            ANTICIPATION.inventoryTick(charging, false);
            ItemStack synced = ItemStack.parse(registries, charging.save(registries)).orElseThrow();
            helper.assertFalse(ItemStack.matches(started, synced), "Expected changed charge in synced weapon");
            helper.assertTrue(weapon.matchesSwingWeapon(started, synced, 0, 0), "Wind-up interrupted on tick " + tick);
        }
        helper.assertFalse(weapon.matchesSwingWeapon(started, charging, 0, 1), "Hotbar swap retained attack");
        helper.assertFalse(weapon.matchesSwingWeapon(started, ItemStack.EMPTY, 0, 0), "Empty hand retained attack");
        helper.assertFalse(weapon.matchesSwingWeapon(started, ToolHelper.get(GTToolType.SWORD, GTMaterials.Invar.value()),
                0, 0), "Material swap retained attack");
        charging.setDamageValue(12);
        helper.assertTrue(weapon.matchesSwingWeapon(started, charging, 0, 0), "Durability update interrupted attack");
        charging.set(DataComponents.CUSTOM_NAME, Component.literal("Replacement"));
        helper.assertFalse(weapon.matchesSwingWeapon(started, charging, 0, 0), "Reconfigured weapon retained attack");
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void materialAssignments(GameTestHelper helper) {
        var assignments = Map.of(GTMaterials.Bronze.value(), PROSPECTOR, GTMaterials.DamascusSteel.value(), MOMENTUM,
                GTMaterials.Steel.value(), ANTICIPATION, GTMaterials.Invar.value(), CRUMBLING,
                GTMaterials.WroughtIron.value(), RELIABLE, GTMaterials.NaquadahAlloy.value(), ALIEN,
                GTMaterials.Aluminium.value(), VELOCITY);
        assignments.forEach((material, trait) -> {
            helper.assertTrue(!ToolHelper.get(GTToolType.PICKAXE, material).isEmpty(), "Missing " + material + " pickaxe");
            GTMaterialItems.TOOL_ITEMS.row(material).forEach((type, entry) -> {
                if (entry == null) return;
                var behaviors = ToolHelper.getBehaviorsComponent(ToolHelper.get(type, material));
                helper.assertTrue(behaviors.hasBehavior(trait.getType()), "Missing " + trait + " on " + material + " " + type);
            });
        });
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void alienArmorScaling(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pick = ToolHelper.get(GTToolType.PICKAXE, GTMaterials.NaquadahAlloy);
        player.setItemSlot(EquipmentSlot.MAINHAND, pick);
        for (double armor : new double[] { 0, 9.5, 20, 30 }) {
            player.getAttribute(Attributes.ARMOR).setBaseValue(armor);
            double expected = 1.10 - Math.min(20, armor) * 0.015;
            var speed = NeoForge.EVENT_BUS.post(new PlayerEvent.BreakSpeed(player, Blocks.STONE.defaultBlockState(),
                    10, helper.absolutePos(BlockPos.ZERO)));
            helper.assertTrue(Math.abs(speed.getNewSpeed() - 10 * expected) < 0.001, "Alien mining at " + armor);
            var mob = helper.spawn(EntityType.COW, 2, 2, 2);
            float before = mob.getHealth();
            mob.hurt(player.damageSources().playerAttack(player), 4);
            helper.assertTrue(Math.abs(before - mob.getHealth() - 4 * expected) < 0.001, "Alien melee at " + armor);
            mob.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void velocityMelee(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "velocity_tester"));
        var sword = ToolHelper.get(GTToolType.SWORD, GTMaterials.Aluminium);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        double walk = 4.32 / 20;
        double sprint = 5.61 / 20;
        // Equal speed ratios should produce equal increments in bonus damage.
        var cases = Map.of(Vec3.ZERO, 0.0, new Vec3(walk, 0, 0), 0.0, new Vec3(0, 0, sprint), 0.1,
                new Vec3(0, sprint, 0), 0.1, new Vec3(0, -sprint * sprint / walk, 0), 0.2,
                new Vec3(0.6 * sprint, -0.8 * sprint, 0), 0.1, new Vec3(0, -8, 0), 1.0);
        cases.forEach((movement, bonus) -> {
            player.setKnownMovement(movement);
            var mob = helper.spawn(EntityType.COW, 2, 2, 2);
            float before = mob.getHealth();
            mob.hurt(player.damageSources().playerAttack(player), 4);
            helper.assertTrue(Math.abs(before - mob.getHealth() - 4 * (1 + bonus)) < 0.001,
                    "Velocity melee at " + movement);
            mob.discard();
        });
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void invarCrumbling(GameTestHelper helper) {
        var tool = ToolHelper.get(GTToolType.PICKAXE, GTMaterials.Invar.value());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool);
        int max = tool.getMaxDamage();
        for (int damage : new int[] { 0, max / 2, max - 1, max, 0 }) {
            tool.setDamageValue(damage);
            float multiplier = 1.25f - 0.75f * damage / max;
            var speed = NeoForge.EVENT_BUS.post(new PlayerEvent.BreakSpeed(player, Blocks.STONE.defaultBlockState(),
                    10, helper.absolutePos(BlockPos.ZERO)));
            helper.assertTrue(Math.abs(speed.getNewSpeed() - 10 * multiplier) < 0.001f, "Incorrect mining speed");
            var mob = helper.spawn(EntityType.COW, 2, 2, 2);
            float health = mob.getHealth();
            mob.hurt(player.damageSources().playerAttack(player), 4);
            helper.assertTrue(Math.abs(health - mob.getHealth() - 4 * multiplier) < 0.001f, "Incorrect melee damage");
            mob.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void toolAttackSpeedTooltip(GameTestHelper helper) {
        var material = GTMaterials.DamascusSteel.value();
        // The hammer scales the material's +0.3 speed by 0.4. The sword uses the full material bonus.
        var expected = Map.of(GTToolType.MINING_HAMMER, "0.92", GTToolType.SWORD, "1.9");
        expected.forEach((type, speed) -> {
            var tool = ToolHelper.get(type, material);
            List<Component> tooltip = new ArrayList<>();
            tool.getItem().appendHoverText(tool, Item.TooltipContext.of(helper.getLevel()), tooltip, TooltipFlag.NORMAL);
            var speeds = tooltip.stream().map(Component::getContents)
                    .filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                    .filter(line -> line.getKey().equals("item.gtceu.tool.tooltip.attack_speed"))
                    .map(line -> line.getArgs()[0]).toList();
            helper.assertTrue(speeds.equals(List.of(speed)), "Expected attack speed " + speed + " on " + type);
        });
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void miningAndInventory(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "trait_miner"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        ItemStack tool = pick(MOMENTUM, ANTICIPATION, SHARPENING);
        player.getInventory().setItem(9, tool);
        for (int i = 0; i < 19; i++) player.getInventory().tick();
        helper.assertTrue(ANTICIPATION.miningSpeedBonus(tool, player) == 0, "Charge accrued too early");
        ANTICIPATION.inventoryTick(tool, true);
        helper.assertTrue(ANTICIPATION.miningSpeedBonus(tool, player) == 0, "Mining charged the held tool");
        player.getInventory().tick();
        helper.assertTrue(ANTICIPATION.miningSpeedBonus(tool, player) == 0.01f, "Inventory charge missing");
        var copy = ItemStack.parse(level.registryAccess(), tool.save(level.registryAccess())).orElseThrow();
        var pos = new BlockPos(2, 2, 2);
        player.getInventory().removeItemNoUpdate(9);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool);
        helper.setBlock(pos, Blocks.STONE);
        player.gameMode.changeGameModeForPlayer(GameType.ADVENTURE);
        player.gameMode.destroyBlock(helper.absolutePos(pos));
        helper.assertTrue(ANTICIPATION.miningSpeedBonus(tool, player) == 0.01f &&
                !tool.has(GTDataComponents.MOMENTUM_STREAK), "Rejected break changed the traits");
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        for (int i = 1; i <= 2; i++) {
            helper.setBlock(pos, Blocks.STONE);
            player.gameMode.destroyBlock(helper.absolutePos(pos));
            helper.assertTrue(MOMENTUM.miningSpeedBonus(tool, player) == i / 100f, "Streak failed to increment");
        }
        helper.assertTrue(ANTICIPATION.miningSpeedBonus(tool, player) == 0, "Successful break retained charge");
        helper.assertTrue(ANTICIPATION.miningSpeedBonus(copy, player) == 0.01f, "Saved copy lost its charge");
        var streak = tool.get(GTDataComponents.MOMENTUM_STREAK);
        helper.assertTrue(streak.countAt(streak.lastBreak() + 199) == 2 &&
                streak.countAt(streak.lastBreak() + 200) == 0, "Wrong streak timeout");
        tool.set(GTDataComponents.MOMENTUM_STREAK, new MomentumStreak(50, level.getGameTime() - 200));
        MOMENTUM.afterBlockRemoval(tool, level, pos, player);
        helper.assertTrue(MOMENTUM.miningSpeedBonus(tool, player) == 0.01f, "Expired streak did not restart");
        tool.setDamageValue(tool.getMaxDamage());
        helper.assertTrue(SHARPENING.miningSpeedBonus(tool, player) == 0.5f, "Wrong last-use sharpening bonus");
        var speed = NeoForge.EVENT_BUS.post(new PlayerEvent.BreakSpeed(player, Blocks.STONE.defaultBlockState(),
                100, helper.absolutePos(pos)));
        helper.assertTrue(Math.abs(speed.getNewSpeed() - 151) < 0.001f, "Mining bonuses did not add");
        tool.setDamageValue(0);
        helper.assertTrue(SHARPENING.miningSpeedBonus(tool, player) == 0, "Repair retained sharpening");
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void chargedMelee(GameTestHelper helper) {
        var level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack tool = pick(ANTICIPATION, SHARPENING);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool);
        var mob = helper.spawn(EntityType.COW, 2, 2, 2);
        for (int i = 0; i <= 10_000; i++) ANTICIPATION.inventoryTick(tool, false);
        helper.assertTrue(tool.get(GTDataComponents.ANTICIPATION_TICKS) == 10_000, "Charge did not cap");
        helper.assertTrue(ANTICIPATION.miningSpeedBonus(tool, player) == 5 &&
                ANTICIPATION.meleeDamageBonus(tool, mob) == 2.5f, "Wrong full-charge conversion");
        tool.setDamageValue(tool.getMaxDamage());
        float health = mob.getHealth();
        mob.hurt(player.damageSources().playerAttack(player), 2);
        helper.assertTrue(health - mob.getHealth() == 8, "Expected +250% Anticipation and +50% Sharpening");
        helper.assertTrue(!tool.has(GTDataComponents.ANTICIPATION_TICKS), "Mob hit did not consume charge");
        tool.set(GTDataComponents.ANTICIPATION_TICKS, 200);
        mob.hurt(player.damageSources().playerAttack(player), 0.1f);
        helper.assertTrue(tool.get(GTDataComponents.ANTICIPATION_TICKS) == 200, "Rejected hit consumed charge");
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void lootAndEnergyRolls(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var mob = helper.spawn(EntityType.COW, 2, 2, 2);
        var tool = pick(GAMBLING);
        var original = new ItemStack(Items.COAL, 64);
        var drillItem = (IGTTool) ToolHelper.get(GTToolType.DRILL_LV, GTMaterials.Steel.value()).getItem();
        ItemStack drill = drillItem.get(1_000_000);
        drill.set(GTDataComponents.TOOL_BEHAVIORS, new ToolBehaviors(List.of(ENERGIZED)));
        for (int seed = 0; seed < 64; seed++) {
            int roll = RandomSource.create(seed).nextInt(10);
            int expected = roll < 2 ? 0 : roll < 5 ? 2 : 1;
            var drops = new ArrayList<>(List.of(original.copy()));
            player.getRandom().setSeed(seed);
            GAMBLING.onBlockDrops(tool, level, BlockPos.ZERO, Blocks.STONE.defaultBlockState(), player, drops);
            helper.assertTrue(drops.size() == expected && drops.stream().allMatch(s -> s.getCount() == 64),
                    "Incorrect block drop rolls or stack size");
            var entities = new ArrayList<ItemEntity>();
            entities.add(new ItemEntity(level, 1, 1, 1, original.copy()));
            player.getRandom().setSeed(seed);
            GAMBLING.onMobDrops(tool, player,
                    new LivingDropsEvent(mob, player.damageSources().playerAttack(player), entities, true));
            helper.assertTrue(entities.size() == expected, "Incorrect melee loot roll");
            player.getRandom().setSeed(seed);
            long before = drillItem.getCharge(drill);
            ToolHelper.damageItem(drill, player);
            helper.assertTrue((before == drillItem.getCharge(drill)) == (RandomSource.create(seed).nextInt(4) == 0),
                    "Electric use did not respect the 1-in-4 roll");
        }
        helper.succeed();
    }

    @GameTest(template = "empty_5x5")
    public static void prospectorRange(GameTestHelper helper) {
        BlockPos ore = helper.absolutePos(new BlockPos(2, 12, 2));
        var level = helper.getLevel();
        level.setBlockAndUpdate(ore, Blocks.IRON_ORE.defaultBlockState());
        Vec3 center = Vec3.atCenterOf(ore);
        double near = OreProximity.strength(level, center.add(0, 1, 0));
        double edge = OreProximity.strength(level, center.add(0, 6, 0));
        helper.assertTrue(near > edge && edge > 0, "Ore signal did not increase with proximity");
        helper.assertTrue(OreProximity.strength(level, center.add(0, 6.01, 0)) == 0, "Ore signal exceeded six blocks");
        level.removeBlock(ore, false);
        helper.succeed();
    }
}
