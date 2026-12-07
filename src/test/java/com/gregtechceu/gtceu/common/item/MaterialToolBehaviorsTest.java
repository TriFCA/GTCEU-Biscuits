package com.gregtechceu.gtceu.common.item;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.chemical.material.MaterialBuilder;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.ToolProperty;
import com.gregtechceu.gtceu.api.events.RegisterMaterialToolBehaviorsEvent;
import com.gregtechceu.gtceu.api.item.datacomponents.ToolBehaviors;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.api.item.tool.behavior.IToolBehavior;
import com.gregtechceu.gtceu.api.item.tool.behavior.ToolBehaviorType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTToolBehaviors;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;
import com.gregtechceu.gtceu.common.item.tool.ToolEventHandlers;
import com.gregtechceu.gtceu.common.item.tool.behavior.DisableShieldBehavior;
import com.gregtechceu.gtceu.common.item.tool.behavior.GrassPathBehavior;
import com.gregtechceu.gtceu.common.item.tool.behavior.LogStripBehavior;
import com.gregtechceu.gtceu.common.item.tool.behavior.TorchPlaceBehavior;
import com.gregtechceu.gtceu.common.registry.GTRegistration;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.RegisterEvent;

import com.mojang.serialization.Codec;
import com.tterrag.registrate.util.entry.RegistryEntry;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = GTCEu.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
@GameTestHolder(GTCEu.MOD_ID)
@PrefixGameTestTemplate(false)
public class MaterialToolBehaviorsTest {

    private static final ResourceLocation MATERIAL = GTCEu.id("tool_behavior_test_material");
    private static final RegistryEntry<ToolBehaviorType<?>, ToolBehaviorType<TestDrops>> TEST_DROPS =
            GTRegistration.REGISTRATE.toolBehavior("test_tool_drops", Codec.unit(TestDrops.INSTANCE),
                    StreamCodec.unit(TestDrops.INSTANCE));

    private enum TestDrops implements IToolBehavior<TestDrops> {
        INSTANCE;

        @Override
        public ToolBehaviorType<TestDrops> getType() {
            return TEST_DROPS.value();
        }

        @Override
        public void onBlockDrops(ItemStack tool, ServerLevel level, BlockPos pos, BlockState state, Player player,
                                 List<ItemStack> drops) {
            drops.add(new ItemStack(Items.FLINT));
        }

        @Override
        public void onMobDrops(ItemStack tool, Player player, LivingDropsEvent event) {
            event.getDrops().clear();
        }
    }

    @SubscribeEvent
    public static void registerMaterial(RegisterEvent event) {
        event.register(GTRegistries.Keys.MATERIAL, MATERIAL, () -> new MaterialBuilder(MATERIAL).ingot()
                .toolStats(ToolProperty.Builder.of(5, 2, 300, 2, GTToolType.PICKAXE, GTToolType.HOE)
                        .behaviors(DisableShieldBehavior.INSTANCE, TestDrops.INSTANCE).build())
                .createMaterial());
    }

    @SubscribeEvent
    public static void addPath(RegisterMaterialToolBehaviorsEvent event) {
        if (event.getMaterial().getResourceLocation().equals(MATERIAL) && event.getToolType() == GTToolType.PICKAXE) {
            event.addBehavior(GrassPathBehavior.INSTANCE);
        }
    }

    @SubscribeEvent
    public static void addStripping(RegisterMaterialToolBehaviorsEvent event) {
        if (event.getMaterial().getResourceLocation().equals(MATERIAL) && event.getToolType() == GTToolType.PICKAXE) {
            event.addBehavior(LogStripBehavior.INSTANCE);
        }
    }

    @GameTest(template = "empty_5x5")
    public static void materialAndListenersCompose(GameTestHelper helper) {
        var material = GTRegistries.MATERIALS.get(MATERIAL);
        var pick = ToolHelper.get(GTToolType.PICKAXE, material);
        var hoe = ToolHelper.get(GTToolType.HOE, material);
        helper.assertTrue(ToolHelper.getBehaviorsComponent(hoe).hasBehavior(GTToolBehaviors.DISABLE_SHIELD.value()),
                "Material-wide behavior missing");
        helper.assertFalse(hoe.canPerformAction(ItemAbilities.SHOVEL_FLATTEN), "Pickaxe trait leaked onto hoe");
        helper.assertTrue(pick.canPerformAction(ItemAbilities.SHOVEL_FLATTEN), "First listener missing");
        helper.assertTrue(pick.canPerformAction(ItemAbilities.AXE_STRIP), "Second listener missing");
        helper.assertTrue(ToolHelper.getBehaviorsComponent(pick).hasBehavior(GTToolBehaviors.TORCH_PLACE.value()),
                "Tool type behavior missing");

        // Simulate a tool saved before the material gained its traits.
        pick.set(GTDataComponents.TOOL_BEHAVIORS, new ToolBehaviors(List.of(TorchPlaceBehavior.INSTANCE)));
        var registries = helper.getLevel().registryAccess();
        var loaded = ItemStack.parse(registries, pick.save(registries)).orElseThrow();
        helper.assertTrue(loaded.canPerformAction(ItemAbilities.SHOVEL_FLATTEN), "Loaded stack lost its material trait");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var blockDrops = ToolEventHandlers.onHarvestDrops(player, loaded, helper.getLevel(), BlockPos.ZERO,
                Blocks.STONE.defaultBlockState(), true, 0, List.of(), 1);
        helper.assertTrue(blockDrops.size() == 1 && blockDrops.getFirst().is(Items.FLINT), "Block drop hook failed");
        player.setItemSlot(EquipmentSlot.MAINHAND, loaded);
        var mobDrops = new ArrayList<ItemEntity>();
        mobDrops.add(new ItemEntity(helper.getLevel(), 0, 0, 0, new ItemStack(Items.BEEF)));
        ToolEventHandlers.onPlayerKilledEntity(new LivingDropsEvent(player, player.damageSources().playerAttack(player),
                mobDrops, true));
        helper.assertTrue(mobDrops.isEmpty(), "Mob drop hook failed");
        helper.succeed();
    }
}
