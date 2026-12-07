---
title: Tool Creation
---

Tools can be made out of materials you create by calling toolStats inside the material's code.

toolStats has the following arguments:

`.toolStats(float harvestSpeed, float attackDamage, int durability, int harvestLevel, GTToolType[] types)`

- `harvestSpeed: float` is how fast the tool actually breaks blocks in world.
- `attackDamage: float` is the amount of damage per hit you deal to mobs/players.
- `durability: int` is the number of times the tool can be used before it breaks.
    - This applies to both crafting use and in-world use.
      Crafting generally consumes 2 points of durability per use.
- `harvestLevel: int` is the tier of block it can break. 
    - Can take an integer between 0-6 with 0 being wood, 6 being neutronium.
- `types: GTToolType[]` is an array of tools in an object.
    - Must pass these as an array, using the [] notation.  
      This argument can be left out if you want your material to apply to all tool types.

An example of this being used is included below.
=== "Java"
    ```java title="ExampleToolMaterial.java"
        public static final MaterialRegistryEntry ALUMINFROST = ADDON_REGISTRATE.material("aluminfrost", builder -> builder
            .color(0xadd8e6).secondaryColor(0xc0c0c0).iconSet(MaterialIconSet.DULL)
            .toolStats(new ToolProperty(12.0F, 7.0F, 3072, 6,
                    new GTToolType[] { GTToolType.DRILL_LV, GTToolType.MINING_HAMMER })));
    ```
=== "JavaScript"
    ```js title="example_tool_material.js"
    // When working with tools in kubejs you will need to load these classes at the top of your file.
    Java.loadClass('com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey');
    Java.loadClass('com.gregtechceu.gtceu.api.data.chemical.material.properties.ToolProperty');
    GTCEuStartupEvents.registry('gtceu:material', event => {
        event.create('aluminfrost')
            .ingot()
            .color(0xadd8e6).secondaryColor(0xc0c0c0).iconSet(GTMaterialIconSet.DULL)
            .toolStats(new ToolProperty(12.0, 7.0, 3072, 6,
                [
                    GTToolType.DRILL_LV,
                    GTToolType.MINING_HAMMER
                ]
            ))
    });
    ```
Using the ToolProperties.Builder, you can also add further arguments onto your tools.
The builder has the same arguments as the constructor, and can have chained methods such as:

- `.unbreakable()`
    - Makes electric tools bypass durability effectively making them never break.
- `.magnetic()`
    - Makes mined blocks and mob drops teleport to player inventory.
- `attackSpeed(float attackSpeed)`
    - Set the attack speed of a tool made from this Material (animation time).
- `ignoreCraftingTools()`
    - Disable crafting tools being made from this Material.

- `.enchantment(Enchantment enchantment, int level)`
    - Enchantment is the default enchantment applied on tool creation.  
      Level is the level of said enchantment.
- `enchantability(int enchantability)`
    - Set the base enchantability of a tool made from this Material.  
      Iron is 14, Diamond is 10, Stone is 5.

Here is an example of using the builder in a material:
=== "Java"
    ```java title="ExampleToolMaterial.java"
        public static final MaterialRegistryEntry ALUMINFROST = ADDON_REGISTRATE.material("aluminfrost", builder -> builder
                .ingot()
                .color(0xadd8e6).secondaryColor(0xc0c0c0).iconSet(MaterialIconSet.DULL)
                .toolStats(ToolProperty.Builder.of(1.8F, 1.7F, 700, 3)
                        .types(
                                GTToolType.SWORD,
                                GTToolType.PICKAXE,
                                GTToolType.SHOVEL)
                        .unbreakable()
                        .enchantment(SILK_TOUCH, 1)
                        .build())
                );
    ```
=== "JavaScript"
    ```js title="example_tool_material.js"
    GTCEuStartupEvents.registry('gtceu:material', event => {
        event.create('aluminfrost')
            .ingot()
            .color(0xadd8e6).secondaryColor(0xc0c0c0).iconSet(GTMaterialIconSet.DULL)
            .toolStats(
                ToolProperty.Builder.of(1.8, 1.7, 700, 3,
                    [
                        GTToolType.SWORD,
                        GTToolType.PICKAXE,
                        GTToolType.SHOVEL,
                    ]
                )
                .unbreakable()
                .enchantment(SILK_TOUCH, 1)
                .build()
            ) 
    });
    ```

You can also change the tool property of a GT material that already has a tool property. You do, however, have to remove the current tool property as it is immutable.
=== "Java"
    ```java title="ToolReplacement.java"
    @SubscribeEvent
    public static void modifyMaterials(PostMaterialEvent event) {
        if (GTMaterials.TungstenCarbide.hasProperty(PropertyKey.TOOL)) {
            GTMaterials.TungstenCarbide.removeProperty(PropertyKey.TOOL);
        }
        TungstenCarbide.setProperty(PropertyKey.TOOL,
            (ToolProperty.Builder.of(180, 5.9f, 2147483647, 6, GTToolType.SOFT_MALLET, GTToolType.DRILL_LV)
            .build()));
    }

    ```
=== "JavaScript"
    ```js title="tool_replacement.js"
    GTCEuStartupEvents.materialModification(event => {
        if (GTMaterials.TungstenCarbide.hasProperty(PropertyKey.TOOL)) {
            GTMaterials.TungstenCarbide.removeProperty(PropertyKey.TOOL);
        }
        GTMaterials.TungstenCarbide.setProperty(PropertyKey.TOOL, 
            ToolProperty.Builder.of(180, 5.9, 2147483647, 6,
            [
                GTToolType.SOFT_MALLET,
                GTToolType.DRILL_LV
            ]
        ).build());
    });
    ```

Here is a list of all the GtToolTypes.

- SWORD
- PICKAXE
- SHOVEL
- AXE
- HOE
- MINING_HAMMER
- SPADE
- SAW
- HARD_HAMMER
- SOFT_MALLET
- WRENCH
- FILE
- CROWBAR
- SCREWDRIVER
- MORTAR
- WIRE_CUTTER
- SCYTHE
- KNIFE
- BUTCHERY_KNIFE
- PLUNGER
- DRILL_LV
- DRILL_MV
- DRILL_HV
- DRILL_EV
- DRILL_IV
- CHAINSAW_LV
- WRENCH_LV
- WRENCH_HV
- WRENCH_IV
- BUZZSAW
- SCREWDRIVER_LV
- WIRE_CUTTER_LV
- WIRE_CUTTER_HV
- WIRE_CUTTER_IV

## Material tool behaviors (Biscuits Java API)

Use `ToolProperty.Builder.behaviors(...)` to grant behaviors to every generated tool of a material. For example, the following material grants the Landscaper action even to its pickaxes.

```java
.toolStats(ToolProperty.Builder.of(6, 2, 400, 2)
        .behaviors(GrassPathBehavior.INSTANCE)
        .build())
```

To add a behavior to a particular material and tool type, subscribe on your mod's **mod event bus**. Each listener receives the same event for that pair. The following listener grants log stripping to steel pickaxes.

```java
@SubscribeEvent
public static void onMaterialTool(RegisterMaterialToolBehaviorsEvent event) {
    if (event.getMaterial() == GTMaterials.Steel.value() && event.getToolType() == GTToolType.PICKAXE) {
        event.addBehavior(LogStripBehavior.INSTANCE);
    }
}
```

To define a new behavior, implement `IToolBehavior<T>` and register its type during addon startup. For example, this behavior adds flint to harvested gravel. Here `REGISTRATE` is your addon's `GTRegistrate` instance.

```java
public enum GravelSifting implements IToolBehavior<GravelSifting> {
    INSTANCE;

    public static final RegistryEntry<ToolBehaviorType<?>, ToolBehaviorType<GravelSifting>> TYPE =
            REGISTRATE.toolBehavior("gravel_sifting", Codec.unit(INSTANCE), StreamCodec.unit(INSTANCE));

    @Override
    public ToolBehaviorType<GravelSifting> getType() {
        return TYPE.value();
    }

    @Override
    public void onBlockDrops(ItemStack tool, ServerLevel level, BlockPos pos, BlockState state,
                             Player player, List<ItemStack> drops) {
        if (state.is(Blocks.GRAVEL)) drops.add(new ItemStack(Items.FLINT));
    }
}
```

Initialize the behavior type before registry events run. Then pass `GravelSifting.INSTANCE` to either attachment API. Each registered type runs once per hook. A material can override a tool type's configuration, and a later registration listener can override the same behavior type. Different types coexist. For right-click actions, return `PASS` to let the next behavior handle the interaction.

One behavior can implement several callbacks, including block breaking, entity hits, swings, tool use, tooltips, `onMeleeKill`, `onBlockDrops`, and `onMobDrops`. The weapon that lands a player's killing blow receives `onMeleeKill` for direct melee kills. Both drop callbacks run before Magnetic attempts pickup. For stateful behaviors, supply persistence and network codecs and save new values on the individual tool with `stack.set(GTDataComponents.TOOL_BEHAVIORS, ToolHelper.getBehaviorsComponent(stack).withBehavior(updatedBehavior))`.

### Optional material traits

Use constants from `com.gregtechceu.gtceu.common.item.tool.behavior.MaterialToolTrait` with either attachment API, for example `.behaviors(MaterialToolTrait.MOMENTUM, MaterialToolTrait.PROSPECTOR)`. Bronze tools have Prospector, Damascus Steel tools have Momentum, and Steel tools have Anticipation. Mining speed bonuses add together.

| Trait | Effect |
| --- | --- |
| Alien | Naquadah Alloy tools gain 10% mining speed and melee damage at zero armor. Each armor point on the holder subtracts 1.5 percentage points, down to −20% at 20 or more armor points. |
| Velocity | Aluminium tools gain melee damage from the player's speed in any direction, including climbing and falling. Normal walking or slower gives no bonus. Normal sprinting gives +10%, with logarithmic growth up to +100%. |
| Momentum | Each successful block break adds 1 percentage point to mining speed and renews the 200-tick streak. |
| Sharpening | Mining speed and direct melee damage rise linearly with wear, reaching +50% at one remaining use. Repairing the tool reduces the bonus. |
| Crumbling | Invar tools gain +25% mining speed and direct melee damage at full durability. Both bonuses decline linearly to −50% at one remaining use. Repair restores performance. |
| Gambling | Each original mined-block or direct melee mob drop stack rolls independently. It has a 20% chance to disappear, a 30% chance to yield a second copy, and a 50% chance to drop normally. |
| Prospector | Your held tool vibrates faintly in first or third person within six blocks of an ore tagged `c:ores`. The vibration strengthens toward the nearest ore. |
| Energized | Each electric tool use has a 25% chance to waive its EU cost. Normal durability rules still apply. |
| Anticipation | Each tool in a player's inventory stores +1% mining speed for every 20 idle ticks, up to +500% after 10,000 ticks. The actively mining tool pauses charging. Breaking a block spends its charge. A damaging direct melee hit against a mob uses the same charge at half strength, up to +250% damage. |
| Bleed Crash | Landed melee hits refresh Bleeding to 20 seconds. Each target can gain one stack every 5 seconds, shared across attackers. Bleeding deals 1 damage every 200 ticks at one stack, with 10 fewer ticks between pulses per additional stack. The next hit at ten stacks clears Bleeding and deals 10% of the target's maximum health, capped at 30 damage. Bleeding and the burst bypass damage invulnerability frames. |
| Dense | A normal critical hit deals 200% of base damage. |
| Crushing | A landed melee hit inflicts Slowness III for 3 seconds. The attacker can trigger it again after 10 seconds. |
| Orechipper | Attack speed decreases by 20%. Each mined ore block has a 25% chance of dropping one extra crushed ore of its material if that form exists. Silk Touch also gets this roll. |
| Mending | Each damaged tool can repair 1 durability per second for 1,000 EU. Electric tools use their own charge. Other tools draw from carried batteries in discharge mode or a worn modular chestpiece with Charge Inventory enabled. |
| Patching | Iron tools receive this perk. Anvil ingredients restore half their usual durability and the repair costs zero levels. Repairs preserve the tool's existing prior-work penalty. Renaming and enchanting still carry their usual costs. |
| Reliable | Wrought iron tools mine blocks suited to another tool type at half their base mining speed, using twice their usual durability per block. They can harvest drops when their tier qualifies. Packs can extend the eligible blocks through the `gtceu:reliable_mineable` block tag. |
| Leeching | Direct melee kills of hostile mobs store 1 blood in the weapon, up to 20, with a 16-second cooldown per weapon. While injured with fewer than 18 food points and no healing effect, the player can spend 1 blood from either hand to heal 1 HP every 5 seconds. The main hand is used first. Packs can add healing effects to the `gtceu:healing_effects` tag. |
| Solar | Anywhere in a player's inventory, ordinary tools repair 1 durability per 20 seconds of direct sunlight. Electric tools repair 1 per 40 seconds and charge at 4 EU/t, even at full durability. Each tool keeps its partial repair progress in shade or storage. |
