package com.gregtechceu.gtceu.common.item.datacomponents;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;

public record BloodReserve(int points, long nextKillTick) {

    public static final int CAPACITY = 20;
    public static final BloodReserve EMPTY = new BloodReserve(0, 0);
    public static final Codec<BloodReserve> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, CAPACITY).fieldOf("points").forGetter(BloodReserve::points),
            Codec.LONG.fieldOf("next_kill_tick").forGetter(BloodReserve::nextKillTick)).apply(i, BloodReserve::new));
    public static final StreamCodec<ByteBuf, BloodReserve> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BloodReserve::points, ByteBufCodecs.VAR_LONG, BloodReserve::nextKillTick,
            BloodReserve::new);

    public BloodReserve onKill(long now) {
        return points >= CAPACITY || now < nextKillTick ? this : new BloodReserve(points + 1, now + 320);
    }
}
