package dev.xcolorful.customgun.core.resource.data.data;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dev.xcolorful.customgun.core.api.item.attachment.MagazineCategory;
import dev.xcolorful.customgun.core.api.resource.data.data.AttachmentDataTag;
import dev.xcolorful.customgun.core.resource.ResourcePojo;
import dev.xcolorful.customgun.core.resource.data.data.attachment.*;
import dev.xcolorful.customgun.core.resource.data.data.gun._InaccuracyData;
import dev.xcolorful.customgun.core.util.JsonUtils;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

public final class AttachmentData extends ResourcePojo<AttachmentData> {

    // 瞄具
    /**
     * 设置 {@link ResourcePojo#isValid()} 的 {@link _ScopeData} 将不影响 {@link AttachmentData#isValid()}
     */
    private @Nullable _ScopeData scopeData;
    private @Nullable _SimpleModifierData adsModifier;

    // 子弹属性
    private @Nullable _SimpleModifierData armorIgnorePercentModifier;
    private @Nullable _SimpleModifierData headshotMultiplierModifier;
    private @Nullable _SimpleModifierData damageCalculationModifier;
    private @Nullable _SimpleModifierData bulletSpeedModifier;
    private @Nullable _SimpleModifierData pierceCountModifier;
    private @Nullable _FireAspectModifierData fireAspectModifier;
    private @Nullable _SimpleModifierData knockbackStrengthModifier;
    private @Nullable _BulletExplosionModifierData bulletExplosionModifier;

    // 枪械属性
    private @Nullable _SimpleModifierData rpmModifier;
    private @Nullable _RecoilDataModifierData recoilDataModifier;
    private @Nullable _SimpleModifierData effectiveRangeModifier;
    private @Nullable _SimpleModifierData weightModifier;
    private @Nullable _MuzzleModifierData muzzleModifier;
    /**
     * 不准确度Modifier {@link _InaccuracyData}
     */
    private @Nullable _SimpleModifierData aimInaccuracyModifier;
    private @Nullable _SimpleModifierData sneakInaccuracyModifier;
    private @Nullable _SimpleModifierData proneInaccuracyModifier;
    private @Nullable _SimpleModifierData otherInaccuracyModifier;
    // 近战
    private @Nullable _MeleeModifierData meleeModifier;

    // 弹匣
    private @Nullable MagazineCategory magazineCategory;

    private static final AttachmentData PARSER = new AttachmentData();
    public static AttachmentData fromJson(JsonReader reader) throws IOException {
        return PARSER.fromJsonReader(reader);
    }
    @Override
    protected AttachmentData fromJsonReader(JsonReader reader) throws IOException {
        AttachmentData pojo = new AttachmentData();
        reader.beginObject(); {
            while (reader.hasNext()) {
                String key = reader.nextName();
                switch (key) {
                    case AttachmentDataTag.SCOPE_DATA -> pojo.scopeData = JsonUtils.read(reader, _ScopeData::fromJson);
                    case AttachmentDataTag.ADS -> pojo.adsModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson); case AttachmentDataTag.ADS_OLD1 -> { _SimpleModifierData modifier = new _SimpleModifierData(); modifier.setSharedBaseAdd(JsonUtils.readFloat(reader)); pojo.adsModifier = modifier; }

                    case AttachmentDataTag.ARMOR_IGNORE_PERCENT, AttachmentDataTag.ARMOR_IGNORE_PERCENT_OLD1 -> pojo.armorIgnorePercentModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.HEADSHOT_MULTIPLIER, AttachmentDataTag.HEADSHOT_MULTIPLIER_OLD1 -> pojo.headshotMultiplierModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.DAMAGE_CALCULATION, AttachmentDataTag.DAMAGE_CALCULATION_OLD1 -> pojo.damageCalculationModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.BULLET_SPEED, AttachmentDataTag.BULLET_SPEED_OLD1 -> pojo.bulletSpeedModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.PIERCE_COUNT, AttachmentDataTag.PIERCE_COUNT_OLD1 -> pojo.pierceCountModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.FIRE_ASPECT, AttachmentDataTag.FIRE_ASPECT_OLD1 -> pojo.fireAspectModifier = JsonUtils.read(reader, _FireAspectModifierData::fromJson);
                    case AttachmentDataTag.KNOCKBACK_STRENGTH, AttachmentDataTag.KNOCKBACK_STRENGTH_OLD1 -> pojo.knockbackStrengthModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.BULLET_EXPLOSION, AttachmentDataTag.BULLET_EXPLOSION_OLD1 -> pojo.bulletExplosionModifier = JsonUtils.read(reader, _BulletExplosionModifierData::fromJson);

                    case AttachmentDataTag.RPM -> pojo.rpmModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.RECOIL_DATA, AttachmentDataTag.RECOIL_DATA_OLD1 -> pojo.recoilDataModifier = JsonUtils.read(reader, _RecoilDataModifierData::fromJson); case AttachmentDataTag.RECOIL_DATA_OLD2 -> pojo.recoilDataModifier = JsonUtils.read(reader, _RecoilDataModifierData::fromLegacyJson);
                    case AttachmentDataTag.EFFECTIVE_RANGE -> pojo.effectiveRangeModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.WEIGHT -> pojo.weightModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson); case AttachmentDataTag.WEIGHT_OLD1 -> { _SimpleModifierData modifier = new _SimpleModifierData(); modifier.setSharedBaseAdd(JsonUtils.readFloat(reader)); pojo.weightModifier = modifier; }
                    case AttachmentDataTag.MUZZLE, AttachmentDataTag.MUZZLE_OLD1 -> pojo.muzzleModifier = JsonUtils.read(reader, _MuzzleModifierData::fromJson);

                    case AttachmentDataTag.AIM_INACCURACY -> pojo.aimInaccuracyModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.SNEAK_INACCURACY -> pojo.sneakInaccuracyModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.PRONE_INACCURACY, AttachmentDataTag.PRONE_INACCURACY_OLD1 -> pojo.proneInaccuracyModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);
                    case AttachmentDataTag.OTHER_INACCURACY, AttachmentDataTag.OTHER_INACCURACY_OLD1 -> pojo.otherInaccuracyModifier = JsonUtils.read(reader, _SimpleModifierData::fromJson);

                    case AttachmentDataTag.MELEE -> pojo.meleeModifier = JsonUtils.read(reader, _MeleeModifierData::fromJson);

                    case AttachmentDataTag.MAGAZINE_CATEGORY -> pojo.magazineCategory = JsonUtils.readFromString(reader, MagazineCategory::fromString); case AttachmentDataTag.MAGAZINE_CATEGORY_OLD1 -> pojo.magazineCategory = MagazineCategory.fromIndex(JsonUtils.readInt(reader));
                    default -> this.readCustomKey(reader, key);
                }
            }
        }
        reader.endObject();
        return pojo;
    }
    @Override
    protected boolean readCustomKey(JsonReader reader, String key) throws IOException {
        return super.readCustomKey(reader, key);
    }

    public static void toJson(JsonWriter writer, AttachmentData pojo) throws IOException {
        if (pojo != null) pojo.toJson(writer);
    }
    @Override
    public void toJson(JsonWriter writer) throws IOException {
        writer.beginObject(); {
            JsonUtils.write(writer, AttachmentDataTag.SCOPE_DATA, this.scopeData, _ScopeData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.ADS, this.adsModifier, _SimpleModifierData::toJson);

            JsonUtils.write(writer, AttachmentDataTag.ARMOR_IGNORE_PERCENT, this.armorIgnorePercentModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.HEADSHOT_MULTIPLIER, this.headshotMultiplierModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.DAMAGE_CALCULATION, this.damageCalculationModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.BULLET_SPEED, this.bulletSpeedModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.PIERCE_COUNT, this.pierceCountModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.FIRE_ASPECT, this.fireAspectModifier, _FireAspectModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.KNOCKBACK_STRENGTH, this.knockbackStrengthModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.BULLET_EXPLOSION, this.bulletExplosionModifier, _BulletExplosionModifierData::toJson);

            JsonUtils.write(writer, AttachmentDataTag.RPM, this.rpmModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.RECOIL_DATA, this.recoilDataModifier, _RecoilDataModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.EFFECTIVE_RANGE, this.effectiveRangeModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.WEIGHT, this.weightModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.MUZZLE, this.muzzleModifier, _MuzzleModifierData::toJson);

            JsonUtils.write(writer, AttachmentDataTag.AIM_INACCURACY, this.aimInaccuracyModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.SNEAK_INACCURACY, this.sneakInaccuracyModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.PRONE_INACCURACY, this.proneInaccuracyModifier, _SimpleModifierData::toJson);
            JsonUtils.write(writer, AttachmentDataTag.OTHER_INACCURACY, this.otherInaccuracyModifier, _SimpleModifierData::toJson);

            JsonUtils.write(writer, AttachmentDataTag.MELEE, this.meleeModifier, _MeleeModifierData::toJson);

            JsonUtils.writeToString(writer, AttachmentDataTag.MAGAZINE_CATEGORY, this.magazineCategory);
            writeCustomValue(writer);
        }
        writer.endObject();
    }
    @Override
    protected void writeCustomValue(JsonWriter writer) {
        super.writeCustomValue(writer);
    }

    @Override
    protected void validatePojo() {
        if (ENABLE_BACK_COMPATIBILITY) this.applyBackCompatibility();

        if (this.scopeData != null) this.scopeData.validate();
        if (this.fireAspectModifier != null) this.fireAspectModifier.validate();
        if (this.bulletExplosionModifier != null) this.bulletExplosionModifier.validate();
        if (this.recoilDataModifier != null) this.recoilDataModifier.validate();
        if (this.weightModifier != null) this.weightModifier.validate();
        if (this.muzzleModifier != null) this.muzzleModifier.validate();
        if (this.meleeModifier != null) this.meleeModifier.validate();
        boolean v1 = ((this.scopeData == null || this.scopeData.isValid()) & (this.fireAspectModifier == null || this.fireAspectModifier.isValid()) & (this.bulletExplosionModifier == null || this.bulletExplosionModifier.isValid()) & (this.recoilDataModifier == null || this.recoilDataModifier.isValid()));
        boolean v2 = ((this.weightModifier == null || this.weightModifier.isValid()) & (this.muzzleModifier == null || this.muzzleModifier.isValid()) & (this.meleeModifier == null || this.meleeModifier.isValid()));
        if (!(v1 & v2)) {
            this.setValid(false);
            return;
        }

        this.setValid(true);
    }

    @Override
    protected AttachmentData copyTo(final AttachmentData pojo) {
        pojo.setScopeData(this.scopeData);
        @Nullable _SimpleModifierData adsModifier = null; {
            if (this.adsModifier != null) adsModifier = this.adsModifier.copy();
        } pojo.setAdsModifier(adsModifier);

        @Nullable _SimpleModifierData armorIgnorePercentModifier = null; {
            if (this.armorIgnorePercentModifier != null) armorIgnorePercentModifier = this.armorIgnorePercentModifier.copy();
        } pojo.setArmorIgnorePercentModifier(armorIgnorePercentModifier);
        @Nullable _SimpleModifierData headshotMultiplierModifier = null; {
            if (this.headshotMultiplierModifier != null) headshotMultiplierModifier = this.headshotMultiplierModifier.copy();
        } pojo.setHeadshotMultiplierModifier(headshotMultiplierModifier);
        @Nullable _SimpleModifierData damageCalculationModifier = null; {
            if (this.damageCalculationModifier != null) damageCalculationModifier = this.damageCalculationModifier.copy();
        } pojo.setDamageCalculationModifier(damageCalculationModifier);
        @Nullable _SimpleModifierData bulletSpeedModifier = null; {
            if (this.bulletSpeedModifier != null) bulletSpeedModifier = this.bulletSpeedModifier.copy();
        } pojo.setBulletSpeedModifier(bulletSpeedModifier);
        @Nullable _SimpleModifierData pierceCountModifier = null; {
            if (this.pierceCountModifier != null) pierceCountModifier = this.pierceCountModifier.copy();
        } pojo.setPierceCountModifier(pierceCountModifier);
        @Nullable _FireAspectModifierData fireAspectModifier = null; {
            if (this.fireAspectModifier != null) fireAspectModifier = this.fireAspectModifier.copy();
        } pojo.setFireAspectModifier(fireAspectModifier);
        @Nullable _SimpleModifierData knockbackStrengthModifier = null; {
            if (this.knockbackStrengthModifier != null) knockbackStrengthModifier = this.knockbackStrengthModifier.copy();
        } pojo.setKnockbackStrengthModifier(knockbackStrengthModifier);
        @Nullable _BulletExplosionModifierData bulletExplosionModifier = null; {
            if (this.bulletExplosionModifier != null) bulletExplosionModifier = this.bulletExplosionModifier.copy();
        } pojo.setBulletExplosionModifier(bulletExplosionModifier);

        @Nullable _SimpleModifierData rpmModifier = null; {
            if (this.rpmModifier != null) rpmModifier = this.rpmModifier.copy();
        } pojo.setRpmModifier(rpmModifier);
        @Nullable _RecoilDataModifierData recoilDataModifier = null; {
            if (this.recoilDataModifier != null) recoilDataModifier = this.recoilDataModifier.copy();
        } pojo.setRecoilDataModifier(recoilDataModifier);
        @Nullable _SimpleModifierData effectiveRangeModifier = null; {
            if (this.effectiveRangeModifier != null) effectiveRangeModifier = this.effectiveRangeModifier.copy();
        } pojo.setEffectiveRangeModifier(effectiveRangeModifier);
        @Nullable _SimpleModifierData weightModifier = null; {
            if (this.weightModifier != null) weightModifier = this.weightModifier.copy();
        } pojo.setWeightModifier(weightModifier);
        @Nullable _MuzzleModifierData muzzleModifier = null; {
            if (this.muzzleModifier != null) muzzleModifier = this.muzzleModifier.copy();
        } pojo.setMuzzleModifier(muzzleModifier);

        @Nullable _SimpleModifierData aimInaccuracyModifier = null; {
            if (this.aimInaccuracyModifier != null) aimInaccuracyModifier = this.aimInaccuracyModifier.copy();
        } pojo.setAimInaccuracyModifier(aimInaccuracyModifier);
        @Nullable _SimpleModifierData sneakInaccuracyModifier = null; {
            if (this.sneakInaccuracyModifier != null) sneakInaccuracyModifier = this.sneakInaccuracyModifier.copy();
        } pojo.setSneakInaccuracyModifier(sneakInaccuracyModifier);
        @Nullable _SimpleModifierData proneInaccuracyModifier = null; {
            if (this.proneInaccuracyModifier != null) proneInaccuracyModifier = this.proneInaccuracyModifier.copy();
        } pojo.setProneInaccuracyModifier(proneInaccuracyModifier);
        @Nullable _SimpleModifierData otherInaccuracyModifier = null; {
            if (this.otherInaccuracyModifier != null) otherInaccuracyModifier = this.otherInaccuracyModifier.copy();
        } pojo.setOtherInaccuracyModifier(otherInaccuracyModifier);
        @Nullable _MeleeModifierData meleeModifier = null; {
            if (this.meleeModifier != null) meleeModifier = this.meleeModifier.copy();
        } pojo.setMeleeModifier(meleeModifier);

        pojo.setMagazineCategory(this.magazineCategory);
        return pojo;
    }

    @Override
    public AttachmentData copy() {
        AttachmentData pojo = copyTo(new AttachmentData());
        pojo.setValid(this.isValid());
        return pojo;
    }

    // --------Getter & Setter--------

    public @Nullable _ScopeData getScopeData() {
        return scopeData;
    }
    public @Nullable _SimpleModifierData getAdsModifier() {
        return adsModifier;
    }
    public @Nullable _SimpleModifierData getArmorIgnorePercentModifier() {
        return armorIgnorePercentModifier;
    }
    public @Nullable _SimpleModifierData getHeadshotMultiplierModifier() {
        return headshotMultiplierModifier;
    }
    public @Nullable _SimpleModifierData getDamageCalculationModifier() {
        return damageCalculationModifier;
    }
    public @Nullable _SimpleModifierData getBulletSpeedModifier() {
        return bulletSpeedModifier;
    }
    public @Nullable _SimpleModifierData getPierceCountModifier() {
        return pierceCountModifier;
    }
    public @Nullable _FireAspectModifierData getFireAspectModifier() {
        return fireAspectModifier;
    }
    public @Nullable _SimpleModifierData getKnockbackStrengthModifier() {
        return knockbackStrengthModifier;
    }
    public @Nullable _BulletExplosionModifierData getBulletExplosionModifier() {
        return bulletExplosionModifier;
    }
    public @Nullable _SimpleModifierData getRpmModifier() {
        return rpmModifier;
    }
    public @Nullable _RecoilDataModifierData getRecoilDataModifier() {
        return recoilDataModifier;
    }
    public @Nullable _SimpleModifierData getEffectiveRangeModifier() {
        return effectiveRangeModifier;
    }
    public @Nullable _SimpleModifierData getWeightModifier() {
        return weightModifier;
    }
    public @Nullable _MuzzleModifierData getMuzzleModifier() {
        return muzzleModifier;
    }
    public @Nullable _SimpleModifierData getAimInaccuracyModifier() {
        return aimInaccuracyModifier;
    }
    public @Nullable _SimpleModifierData getSneakInaccuracyModifier() {
        return sneakInaccuracyModifier;
    }
    public @Nullable _SimpleModifierData getProneInaccuracyModifier() {
        return proneInaccuracyModifier;
    }
    public @Nullable _SimpleModifierData getOtherInaccuracyModifier() {
        return otherInaccuracyModifier;
    }
    public @Nullable _MeleeModifierData getMeleeModifier() {
        return meleeModifier;
    }
    public @Nullable MagazineCategory getMagazineCategory() {
        return magazineCategory;
    }

    public void setScopeData(_ScopeData scopeData) {
        this.scopeData = scopeData;
    }
    public void setAdsModifier(_SimpleModifierData adsModifier) {
        this.adsModifier = adsModifier;
    }
    public void setArmorIgnorePercentModifier(_SimpleModifierData armorIgnorePercentModifier) {
        this.armorIgnorePercentModifier = armorIgnorePercentModifier;
    }
    public void setHeadshotMultiplierModifier(_SimpleModifierData headshotMultiplierModifier) {
        this.headshotMultiplierModifier = headshotMultiplierModifier;
    }
    public void setDamageCalculationModifier(_SimpleModifierData damageCalculationModifier) {
        this.damageCalculationModifier = damageCalculationModifier;
    }
    public void setBulletSpeedModifier(_SimpleModifierData bulletSpeedModifier) {
        this.bulletSpeedModifier = bulletSpeedModifier;
    }
    public void setPierceCountModifier(_SimpleModifierData pierceCountModifier) {
        this.pierceCountModifier = pierceCountModifier;
    }
    public void setFireAspectModifier(_FireAspectModifierData fireAspectModifier) {
        this.fireAspectModifier = fireAspectModifier;
    }
    public void setKnockbackStrengthModifier(_SimpleModifierData knockbackStrengthModifier) {
        this.knockbackStrengthModifier = knockbackStrengthModifier;
    }
    public void setBulletExplosionModifier(_BulletExplosionModifierData bulletExplosionModifier) {
        this.bulletExplosionModifier = bulletExplosionModifier;
    }
    public void setRpmModifier(_SimpleModifierData rpmModifier) {
        this.rpmModifier = rpmModifier;
    }
    public void setRecoilDataModifier(_RecoilDataModifierData recoilDataModifier) {
        this.recoilDataModifier = recoilDataModifier;
    }
    public void setEffectiveRangeModifier(_SimpleModifierData effectiveRangeModifier) {
        this.effectiveRangeModifier = effectiveRangeModifier;
    }
    public void setWeightModifier(_SimpleModifierData weightModifier) {
        this.weightModifier = weightModifier;
    }
    public void setMuzzleModifier(_MuzzleModifierData muzzleModifier) {
        this.muzzleModifier = muzzleModifier;
    }
    public void setAimInaccuracyModifier(_SimpleModifierData aimInaccuracyModifier) {
        this.aimInaccuracyModifier = aimInaccuracyModifier;
    }
    public void setSneakInaccuracyModifier(_SimpleModifierData sneakInaccuracyModifier) {
        this.sneakInaccuracyModifier = sneakInaccuracyModifier;
    }
    public void setProneInaccuracyModifier(_SimpleModifierData proneInaccuracyModifier) {
        this.proneInaccuracyModifier = proneInaccuracyModifier;
    }
    public void setOtherInaccuracyModifier(_SimpleModifierData otherInaccuracyModifier) {
        this.otherInaccuracyModifier = otherInaccuracyModifier;
    }
    public void setMeleeModifier(_MeleeModifierData meleeModifier) {
        this.meleeModifier = meleeModifier;
    }
    public void setMagazineCategory(MagazineCategory magazineCategory) {
        this.magazineCategory = magazineCategory;
    }

    // --------Back compatibility--------

    @Override
    public AttachmentData applyBackCompatibility() {
        if (this.scopeData != null) this.scopeData.applyBackCompatibility();
        if (this.adsModifier != null) this.adsModifier.applyBackCompatibility();

        if (this.armorIgnorePercentModifier != null) this.armorIgnorePercentModifier.applyBackCompatibility();
        if (this.headshotMultiplierModifier != null) this.headshotMultiplierModifier.applyBackCompatibility();
        if (this.damageCalculationModifier != null) this.damageCalculationModifier.applyBackCompatibility();
        if (this.bulletSpeedModifier != null) this.bulletSpeedModifier.applyBackCompatibility();
        if (this.pierceCountModifier != null) this.pierceCountModifier.applyBackCompatibility();
        if (this.fireAspectModifier != null) this.fireAspectModifier.applyBackCompatibility();
        if (this.knockbackStrengthModifier != null) this.knockbackStrengthModifier.applyBackCompatibility();
        if (this.bulletExplosionModifier != null) this.bulletExplosionModifier.applyBackCompatibility();

        if (this.rpmModifier != null) this.rpmModifier.applyBackCompatibility();
        if (this.recoilDataModifier != null) this.recoilDataModifier.applyBackCompatibility();
        if (this.effectiveRangeModifier != null) this.effectiveRangeModifier.applyBackCompatibility();
        if (this.weightModifier != null) this.weightModifier.applyBackCompatibility();
        if (this.muzzleModifier != null) this.muzzleModifier.applyBackCompatibility();

        if (this.aimInaccuracyModifier != null) this.aimInaccuracyModifier.applyBackCompatibility();
        if (this.sneakInaccuracyModifier != null) this.sneakInaccuracyModifier.applyBackCompatibility();
        if (this.proneInaccuracyModifier != null) this.proneInaccuracyModifier.applyBackCompatibility();
        if (this.otherInaccuracyModifier != null) this.otherInaccuracyModifier.applyBackCompatibility();

        if (this.meleeModifier != null) this.meleeModifier.applyBackCompatibility();
        return this;
    }

    @ApiStatus.Internal
    public void autoInferScopeZeroing() {
        // mixin注入点

        if (
                // 非瞄具
                this.scopeData == null
                // 已有瞄具归零
                || this.scopeData.getScopeZeroing() != null
        ) return;

        boolean enableSight = this.scopeData.getEnableSight();
        boolean enableScope = this.scopeData.getEnableScope();
        if (enableSight & !enableScope) {
            // 纯瞄具
            this.scopeData.setScopeZeroing(
                    new int[]{100}
            );
        } else if (!enableSight & enableScope) {
            // 纯倍镜
            this.scopeData.setScopeZeroing(
                    new int[]{100, 200, 300,
                            400, 500, 600, 700, 800, 900, 1000} // 给超视距模组
            );
        } else {
            // 非瞄具 或 组合镜
            return;
        }

        // 未重新做整体校验
    }

    @ApiStatus.Internal
    @Deprecated public void _legacyPackTransformation(String attachmentPath) {
        if (this.scopeData != null) return; // 已有瞄具数据

        if (attachmentPath.length() < 5) return;

        boolean hasSight = attachmentPath.contains("sight");
        boolean hasScope = attachmentPath.contains("scope");
        if (!hasScope & !hasScope) return;
        _ScopeData scopeData = new _ScopeData();

        scopeData.validate();
        if (scopeData.isValid()) {
            this.scopeData = scopeData;
            // 未重新做整体校验
            this.scopeData.setEnableSight(hasSight);
            this.scopeData.setEnableScope(hasScope);
        }
    }
}