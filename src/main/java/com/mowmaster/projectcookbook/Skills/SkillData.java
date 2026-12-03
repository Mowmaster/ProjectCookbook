package com.mowmaster.projectcookbook.Skills;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.EnumMap;
import java.util.Map;

/** A player's experience in each skill (an attachment, PCAttachments.SKILLS; kept through death). */
public class SkillData {
    public static final Codec<SkillData> CODEC = Codec.unboundedMap(Skill.CODEC, Codec.INT).xmap(SkillData::new, data -> Map.copyOf(data.xp));
    public static final StreamCodec<RegistryFriendlyByteBuf, SkillData> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

    private final EnumMap<Skill, Integer> xp = new EnumMap<>(Skill.class);

    public SkillData() {
    }

    private SkillData(Map<Skill, Integer> loaded) {
        xp.putAll(loaded);
    }

    public int xp(Skill skill) {
        return xp.getOrDefault(skill, 0);
    }

    public void setXp(Skill skill, int amount) {
        if (amount <= 0) xp.remove(skill);
        else xp.put(skill, amount);
    }

    public int level(Skill skill) {
        return Skills.levelFor(xp(skill));
    }
}
