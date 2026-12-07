package com.gregtechceu.gtceu.common.effect;

import com.gregtechceu.gtceu.common.data.GTDamageTypes;
import com.gregtechceu.gtceu.common.data.GTMobEffects;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class BleedingEffect extends MobEffect {

    private static final String NEXT_STACK = "gtceu:bleed_next_stack";
    private static final String LAST_PULSE = "gtceu:bleed_last_pulse";
    private static final String ATTACKER = "gtceu:bleed_attacker";
    private static final int MAX_AMPLIFIER = 9;

    public BleedingEffect() {
        super(MobEffectCategory.HARMFUL, 0xa82637);
    }

    public static void onHit(LivingEntity attacker, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive()) return;
        var current = target.getEffect(GTMobEffects.BLEEDING);
        var data = target.getPersistentData();
        if (current != null && current.getAmplifier() >= MAX_AMPLIFIER) {
            target.removeEffect(GTMobEffects.BLEEDING);
            data.remove(LAST_PULSE);
            data.remove(ATTACKER);
            target.hurt(level.damageSources().source(GTDamageTypes.BLEEDING, attacker),
                    Math.min(30f, target.getMaxHealth() * 0.1f));
            return;
        }
        long now = level.getGameTime();
        boolean canStack = now >= data.getLong(NEXT_STACK);
        if (current == null && !canStack) return;
        int amplifier = current == null ? 0 : current.getAmplifier() + (canStack ? 1 : 0);
        if (target.addEffect(new MobEffectInstance(GTMobEffects.BLEEDING, 400, amplifier), attacker)) {
            if (current == null) data.putLong(LAST_PULSE, now);
            if (canStack) data.putLong(NEXT_STACK, now + 100);
            data.putUUID(ATTACKER, attacker.getUUID());
        }
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }

    @Override
    public boolean applyEffectTick(LivingEntity target, int amplifier) {
        if (target.level() instanceof ServerLevel level) {
            long now = level.getGameTime();
            var data = target.getPersistentData();
            int interval = 200 - 10 * Math.clamp(amplifier, 0, MAX_AMPLIFIER);
            if (!data.contains(LAST_PULSE)) data.putLong(LAST_PULSE, now);
            if (now - data.getLong(LAST_PULSE) >= interval) {
                data.putLong(LAST_PULSE, now);
                var attacker = data.hasUUID(ATTACKER) ? level.getEntity(data.getUUID(ATTACKER)) : null;
                target.hurt(level.damageSources().source(GTDamageTypes.BLEEDING, attacker), 1);
            }
        }
        return true;
    }
}
