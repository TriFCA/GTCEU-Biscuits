package com.gregtechceu.gtceu.api.item.datacomponents;

import com.gregtechceu.gtceu.api.item.tool.behavior.IToolBehavior;
import com.gregtechceu.gtceu.api.item.tool.behavior.ToolBehaviorType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.utils.codec.GTStreamCodecUtils;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import com.mojang.serialization.Codec;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@SuppressWarnings("unchecked")
public record ToolBehaviors(@Unmodifiable Map<ToolBehaviorType<?>, IToolBehavior<?>> behaviors) {

    public static final ToolBehaviors EMPTY = new ToolBehaviors(Map.of());
    // spotless:off
    private static final Codec<Map<ToolBehaviorType<?>, IToolBehavior<?>>> MAP_CODEC = Codec
            .dispatchedMap(GTRegistries.TOOL_BEHAVIORS.byNameCodec(), ToolBehaviorType::getCodec);
    public static final Codec<ToolBehaviors> CODEC = MAP_CODEC.xmap(ToolBehaviors::new, ToolBehaviors::behaviors);

    public static final StreamCodec<RegistryFriendlyByteBuf, Map<ToolBehaviorType<?>, IToolBehavior<?>>> MAP_STREAM_CODEC = GTStreamCodecUtils.dispatchMap(
            LinkedHashMap::new,
            ByteBufCodecs.registry(GTRegistries.Keys.TOOL_BEHAVIOR),
            type -> (StreamCodec<? super RegistryFriendlyByteBuf, IToolBehavior<?>>) type.getStreamCodec());
    public static final StreamCodec<RegistryFriendlyByteBuf, ToolBehaviors> STREAM_CODEC = MAP_STREAM_CODEC
            .map(ToolBehaviors::new, ToolBehaviors::behaviors);
    // spotless:on

    public ToolBehaviors(List<IToolBehavior<?>> behaviors) {
        this(indexByType(behaviors));
    }

    private static Map<ToolBehaviorType<?>, IToolBehavior<?>> indexByType(List<IToolBehavior<?>> behaviors) {
        Map<ToolBehaviorType<?>, IToolBehavior<?>> entries = new LinkedHashMap<>();
        for (var behavior : behaviors) entries.put(behavior.getType(), behavior);
        return entries;
    }

    public ToolBehaviors(Map<ToolBehaviorType<?>, IToolBehavior<?>> behaviors) {
        this.behaviors = Collections.unmodifiableMap(new LinkedHashMap<>(behaviors));
    }

    public boolean isEmpty() {
        return this.behaviors.isEmpty();
    }

    public boolean hasBehavior(ToolBehaviorType<?> type) {
        return behaviors.containsKey(type);
    }

    public <T extends IToolBehavior<T>> @Nullable T getBehavior(ToolBehaviorType<T> type) {
        return (T) this.behaviors.get(type);
    }

    public ToolBehaviors withBehavior(IToolBehavior<?> behavior) {
        Map<ToolBehaviorType<?>, IToolBehavior<?>> behaviors = new LinkedHashMap<>(this.behaviors);
        behaviors.put(behavior.getType(), behavior);
        return new ToolBehaviors(behaviors);
    }

    public ToolBehaviors withOverrides(ToolBehaviors overrides) {
        if (overrides.isEmpty()) return this;
        if (isEmpty()) return overrides;
        Map<ToolBehaviorType<?>, IToolBehavior<?>> merged = new LinkedHashMap<>(behaviors);
        merged.putAll(overrides.behaviors);
        return new ToolBehaviors(merged);
    }

    public ToolBehaviors withMissingDefaults(ToolBehaviors defaults) {
        if (defaults.isEmpty() || behaviors.keySet().containsAll(defaults.behaviors.keySet())) return this;
        if (isEmpty()) return defaults;
        Map<ToolBehaviorType<?>, IToolBehavior<?>> merged = new LinkedHashMap<>(behaviors);
        defaults.behaviors.forEach(merged::putIfAbsent);
        return new ToolBehaviors(merged);
    }
}
