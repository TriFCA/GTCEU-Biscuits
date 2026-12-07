package com.gregtechceu.gtceu.common.item.datacomponents;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;

public record MomentumStreak(int count, long lastBreak) {

    public static final Codec<MomentumStreak> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("count").forGetter(MomentumStreak::count),
            Codec.LONG.fieldOf("last_break").forGetter(MomentumStreak::lastBreak)).apply(i, MomentumStreak::new));
    public static final StreamCodec<ByteBuf, MomentumStreak> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MomentumStreak::count, ByteBufCodecs.VAR_LONG, MomentumStreak::lastBreak,
            MomentumStreak::new);

    public int countAt(long now) {
        return now >= lastBreak && now - lastBreak < 200 ? count : 0;
    }
}
