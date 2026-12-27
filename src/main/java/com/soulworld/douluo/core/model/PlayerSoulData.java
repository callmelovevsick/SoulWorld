package com.soulworld.douluo.core.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlayerSoulData {
    public static final int BRANCH_SOUL = 0;
    public static final int BRANCH_DOMAIN = 1;

    private boolean awakened;
    private int innateSpiritPower;
    private int level;
    private double cultivationExp;
    private double spiritPower;
    private double maxSpiritPower;
    private double mentalPower;
    private double maxMentalPower;
    private int activeSoulIndex;
    private boolean meditating;
    private boolean skillBarMode;
    private int skillBranch;
    private boolean deathGodDomainUnlocked;
    private int thrownSoulIndex;
    private List<MartialSoulEntry> martialSouls;
    private List<ItemStack> soulBones;
    private Map<String, Long> skillCooldowns;
    private SpiritSeaSession spiritSeaSession;

    public PlayerSoulData() {
        this.awakened = false;
        this.innateSpiritPower = 0;
        this.level = 0;
        this.cultivationExp = 0.0;
        this.spiritPower = 100.0;
        this.maxSpiritPower = 100.0;
        this.mentalPower = 100.0;
        this.maxMentalPower = 100.0;
        this.activeSoulIndex = -1;
        this.meditating = false;
        this.skillBarMode = false;
        this.skillBranch = BRANCH_SOUL;
        this.deathGodDomainUnlocked = false;
        this.thrownSoulIndex = -1;
        this.martialSouls = new ArrayList<>();
        this.soulBones = createEmptyBoneList();
        this.skillCooldowns = new HashMap<>();
        this.spiritSeaSession = SpiritSeaSession.INACTIVE;
    }

    public PlayerSoulData(
            boolean awakened,
            int innateSpiritPower,
            int level,
            double cultivationExp,
            double spiritPower,
            double maxSpiritPower,
            double mentalPower,
            double maxMentalPower,
            int activeSoulIndex,
            boolean meditating,
            boolean skillBarMode,
            int skillBranch,
            boolean deathGodDomainUnlocked,
            int thrownSoulIndex,
            List<MartialSoulEntry> martialSouls,
            List<ItemStack> soulBones,
            Map<String, Long> skillCooldowns,
            SpiritSeaSession spiritSeaSession
    ) {
        this.awakened = awakened;
        this.innateSpiritPower = innateSpiritPower;
        this.level = level;
        this.cultivationExp = cultivationExp;
        this.spiritPower = spiritPower;
        this.maxSpiritPower = maxSpiritPower;
        this.mentalPower = mentalPower;
        this.maxMentalPower = maxMentalPower;
        this.activeSoulIndex = activeSoulIndex;
        this.meditating = meditating;
        this.skillBarMode = skillBarMode;
        this.skillBranch = skillBranch;
        this.deathGodDomainUnlocked = deathGodDomainUnlocked;
        this.thrownSoulIndex = thrownSoulIndex;
        this.martialSouls = new ArrayList<>(martialSouls);
        this.soulBones = normalizeBoneList(soulBones);
        this.skillCooldowns = new HashMap<>(skillCooldowns);
        this.spiritSeaSession = spiritSeaSession;
    }

    private static List<ItemStack> createEmptyBoneList() {
        List<ItemStack> list = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            list.add(ItemStack.EMPTY);
        }
        return list;
    }

    private static List<ItemStack> normalizeBoneList(List<ItemStack> source) {
        List<ItemStack> list = createEmptyBoneList();
        for (int i = 0; i < Math.min(7, source.size()); i++) {
            list.set(i, source.get(i).copy());
        }
        return list;
    }

    public static final Codec<PlayerSoulData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("awakened").forGetter(PlayerSoulData::isAwakened),
            Codec.INT.fieldOf("innate_spirit_power").forGetter(PlayerSoulData::getInnateSpiritPower),
            Codec.INT.fieldOf("level").forGetter(PlayerSoulData::getLevel),
            Codec.DOUBLE.fieldOf("cultivation_exp").forGetter(PlayerSoulData::getCultivationExp),
            Codec.DOUBLE.fieldOf("spirit_power").forGetter(PlayerSoulData::getSpiritPower),
            Codec.DOUBLE.fieldOf("max_spirit_power").forGetter(PlayerSoulData::getMaxSpiritPower),
            Codec.DOUBLE.fieldOf("mental_power").forGetter(PlayerSoulData::getMentalPower),
            Codec.DOUBLE.fieldOf("max_mental_power").forGetter(PlayerSoulData::getMaxMentalPower),
            Codec.INT.fieldOf("active_soul_index").forGetter(PlayerSoulData::getActiveSoulIndex),
            Codec.BOOL.fieldOf("meditating").forGetter(PlayerSoulData::isMeditating),
            Codec.BOOL.fieldOf("skill_bar_mode").forGetter(PlayerSoulData::isSkillBarMode),
            Codec.BOOL.optionalFieldOf("death_god_domain_unlocked", false).forGetter(PlayerSoulData::isDeathGodDomainUnlocked),
            MartialSoulEntry.CODEC.listOf().fieldOf("martial_souls").forGetter(PlayerSoulData::getMartialSouls),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("soul_bones").forGetter(PlayerSoulData::getSoulBones),
            Codec.unboundedMap(Codec.STRING, Codec.LONG).fieldOf("cooldowns").forGetter(PlayerSoulData::getSkillCooldowns),
            SpiritSeaSession.CODEC.fieldOf("spirit_sea").forGetter(PlayerSoulData::getSpiritSeaSession)
    ).apply(instance, (awakened, innate, lv, exp, sp, maxSp, mp, maxMp, activeIdx, med, skillBar, dgdUnlocked, souls, bones, cds, sea) ->
            new PlayerSoulData(awakened, innate, lv, exp, sp, maxSp, mp, maxMp, activeIdx, med, skillBar, BRANCH_SOUL, dgdUnlocked, -1, souls, bones, cds, sea)));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerSoulData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                ByteBufCodecs.BOOL.encode(buf, data.awakened);
                ByteBufCodecs.VAR_INT.encode(buf, data.innateSpiritPower);
                ByteBufCodecs.VAR_INT.encode(buf, data.level);
                ByteBufCodecs.DOUBLE.encode(buf, data.cultivationExp);
                ByteBufCodecs.DOUBLE.encode(buf, data.spiritPower);
                ByteBufCodecs.DOUBLE.encode(buf, data.maxSpiritPower);
                ByteBufCodecs.DOUBLE.encode(buf, data.mentalPower);
                ByteBufCodecs.DOUBLE.encode(buf, data.maxMentalPower);
                ByteBufCodecs.VAR_INT.encode(buf, data.activeSoulIndex);
                ByteBufCodecs.BOOL.encode(buf, data.meditating);
                ByteBufCodecs.BOOL.encode(buf, data.skillBarMode);
                ByteBufCodecs.VAR_INT.encode(buf, data.skillBranch);
                ByteBufCodecs.BOOL.encode(buf, data.deathGodDomainUnlocked);
                ByteBufCodecs.VAR_INT.encode(buf, data.thrownSoulIndex);
                MartialSoulEntry.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, data.martialSouls);
                ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, data.soulBones);
                ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_LONG).encode(buf, new HashMap<>(data.skillCooldowns));
                SpiritSeaSession.STREAM_CODEC.encode(buf, data.spiritSeaSession);
            },
            buf -> new PlayerSoulData(
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    MartialSoulEntry.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                    ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf),
                    ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_LONG).decode(buf),
                    SpiritSeaSession.STREAM_CODEC.decode(buf)
            )
    );

    public PlayerSoulData copy() {
        List<MartialSoulEntry> soulsCopy = new ArrayList<>(martialSouls.size());
        for (MartialSoulEntry entry : martialSouls) {
            soulsCopy.add(entry.copy());
        }
        return new PlayerSoulData(
                awakened, innateSpiritPower, level, cultivationExp,
                spiritPower, maxSpiritPower, mentalPower, maxMentalPower,
                activeSoulIndex, meditating, skillBarMode, skillBranch, deathGodDomainUnlocked, thrownSoulIndex,
                soulsCopy, soulBones, skillCooldowns, spiritSeaSession
        );
    }

    public MartialSoulEntry getActiveSoul() {
        if (activeSoulIndex >= 0 && activeSoulIndex < martialSouls.size()) {
            return martialSouls.get(activeSoulIndex);
        }
        return null;
    }

    public MartialSoulEntry getPrimarySoul() {
        return martialSouls.isEmpty() ? null : martialSouls.get(0);
    }

    public boolean isAwakened() { return awakened; }
    public void setAwakened(boolean awakened) { this.awakened = awakened; }

    public int getInnateSpiritPower() { return innateSpiritPower; }
    public void setInnateSpiritPower(int innateSpiritPower) { this.innateSpiritPower = innateSpiritPower; }

    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = Math.clamp(level, 0, 100); }

    public double getCultivationExp() { return cultivationExp; }
    public void setCultivationExp(double cultivationExp) { this.cultivationExp = Math.max(0.0, cultivationExp); }

    public double getSpiritPower() { return spiritPower; }
    public void setSpiritPower(double spiritPower) { this.spiritPower = Math.clamp(spiritPower, 0.0, maxSpiritPower); }

    public double getMaxSpiritPower() { return maxSpiritPower; }
    public void setMaxSpiritPower(double maxSpiritPower) {
        this.maxSpiritPower = Math.max(50.0, maxSpiritPower);
        if (this.spiritPower > this.maxSpiritPower) {
            this.spiritPower = this.maxSpiritPower;
        }
    }

    public double getMentalPower() { return mentalPower; }
    public void setMentalPower(double mentalPower) { this.mentalPower = Math.clamp(mentalPower, 0.0, maxMentalPower); }

    public double getMaxMentalPower() { return maxMentalPower; }
    public void setMaxMentalPower(double maxMentalPower) {
        this.maxMentalPower = Math.max(50.0, maxMentalPower);
        if (this.mentalPower > this.maxMentalPower) {
            this.mentalPower = this.maxMentalPower;
        }
    }

    public int getActiveSoulIndex() { return activeSoulIndex; }
    public void setActiveSoulIndex(int activeSoulIndex) { this.activeSoulIndex = activeSoulIndex; }

    public boolean isMeditating() { return meditating; }
    public void setMeditating(boolean meditating) { this.meditating = meditating; }

    public boolean isSkillBarMode() { return skillBarMode; }
    public void setSkillBarMode(boolean skillBarMode) { this.skillBarMode = skillBarMode; }

    public int getSkillBranch() { return skillBranch; }
    public void setSkillBranch(int skillBranch) { this.skillBranch = skillBranch; }
    public boolean isDomainBranchMode() { return skillBarMode && skillBranch == BRANCH_DOMAIN; }

    public boolean isDeathGodDomainUnlocked() { return deathGodDomainUnlocked; }
    public void setDeathGodDomainUnlocked(boolean unlocked) { this.deathGodDomainUnlocked = unlocked; }

    public int getThrownSoulIndex() { return thrownSoulIndex; }
    public void setThrownSoulIndex(int thrownSoulIndex) { this.thrownSoulIndex = thrownSoulIndex; }
    public boolean isActiveSoulThrown() { return activeSoulIndex >= 0 && thrownSoulIndex == activeSoulIndex; }

    public List<MartialSoulEntry> getMartialSouls() { return martialSouls; }
    public List<ItemStack> getSoulBones() { return soulBones; }
    public Map<String, Long> getSkillCooldowns() { return skillCooldowns; }

    public SpiritSeaSession getSpiritSeaSession() { return spiritSeaSession; }
    public void setSpiritSeaSession(SpiritSeaSession spiritSeaSession) { this.spiritSeaSession = spiritSeaSession; }

    public boolean isInSpiritSea() {
        return spiritSeaSession != null && spiritSeaSession.active();
    }
}
