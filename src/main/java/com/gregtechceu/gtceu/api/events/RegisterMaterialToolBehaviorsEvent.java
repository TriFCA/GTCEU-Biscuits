package com.gregtechceu.gtceu.api.events;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.item.datacomponents.ToolBehaviors;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.behavior.IToolBehavior;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import lombok.Getter;

/**
 * Posted on the mod bus once per generated material/tool pair during item registration, on both physical sides.
 * Starts with the material's declared behaviors. Adding the same registered type replaces its configuration.
 */
@Getter
public class RegisterMaterialToolBehaviorsEvent extends Event implements IModBusEvent {

    private final Material material;
    private final GTToolType toolType;
    private ToolBehaviors behaviors;

    public RegisterMaterialToolBehaviorsEvent(Material material, GTToolType toolType, ToolBehaviors behaviors) {
        this.material = material;
        this.toolType = toolType;
        this.behaviors = behaviors;
    }

    public void addBehavior(IToolBehavior<?> behavior) {
        behaviors = behaviors.withBehavior(behavior);
    }
}
