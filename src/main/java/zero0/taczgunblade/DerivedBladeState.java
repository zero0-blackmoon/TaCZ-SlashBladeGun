package zero0.taczgunblade;

import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.client.renderer.CarryType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public class DerivedBladeState implements ISlashBladeState {
    private final ItemStack gun;

    private ResourceLocation comboSeq;
    private long lastActionTime;
    private long lastProcessedComboTick;
    private int targetEntityId;
    private boolean onClick;

    private Vec3 firstPersonOffsetOverride;
    private float fallDecreaseRate;
    private float attackAmplifier;

    private int cachedHash;
    private ItemStack cachedBlade = ItemStack.EMPTY;
    private ISlashBladeState cachedState;

    public DerivedBladeState(ItemStack gun) {
        this.gun = gun;
    }

    private ISlashBladeState delegate() {
        CompoundTag tag = gun.getTag();
        CompoundTag bladeTag = tag != null && tag.contains(BladeSlot.LOADED_BLADE, CompoundTag.TAG_COMPOUND)
                ? tag.getCompound(BladeSlot.LOADED_BLADE) : null;
        int hash = bladeTag == null ? 0 : bladeTag.hashCode();
        if (hash != cachedHash) {
            cachedHash = hash;
            cachedBlade = bladeTag == null ? ItemStack.EMPTY : ItemStack.of(bladeTag);
            cachedState = cachedBlade.isEmpty() ? null
                    : CapabilitySlashBlade.get(cachedBlade).orElse(null);
        }
        return cachedState;
    }

    private void persist() {
        if (cachedState != null && !cachedBlade.isEmpty()) {
            BladeSlot.writeBack(gun, cachedBlade, cachedState);
            CompoundTag tag = gun.getTag();
            cachedHash = tag != null && tag.contains(BladeSlot.LOADED_BLADE, CompoundTag.TAG_COMPOUND)
                    ? tag.getCompound(BladeSlot.LOADED_BLADE).hashCode() : 0;
        }
    }

    @Override public CompoundTag serializeNBT() {
        ISlashBladeState d = delegate();
        return d != null ? d.serializeNBT() : new CompoundTag();
    }
    @Override public void deserializeNBT(CompoundTag nbt) {
        ISlashBladeState d = delegate();
        if (d != null) { d.deserializeNBT(nbt); persist(); }
    }

    @Override public long getLastActionTime() { return lastActionTime; }
    @Override public void setLastActionTime(long v) { lastActionTime = v; }
    @Override public boolean onClick() { return onClick; }
    @Override public void setOnClick(boolean v) { onClick = v; }
    @Override public float getFallDecreaseRate() { return fallDecreaseRate; }
    @Override public void setFallDecreaseRate(float v) { fallDecreaseRate = v; }
    @Override public float getAttackAmplifier() { return attackAmplifier; }
    @Override public void setAttackAmplifier(float v) { attackAmplifier = v; }
    @Override public ResourceLocation getComboSeq() {
        ISlashBladeState d = delegate();
        if (comboSeq == null && d != null) comboSeq = d.getComboRoot();
        return comboSeq;
    }
    @Override public void setComboSeq(ResourceLocation v) { comboSeq = v; }
    @Override public int getTargetEntityId() { return targetEntityId; }
    @Override public void setTargetEntityId(int v) { targetEntityId = v; }
    @Override public long getLastProcessedComboTick() { return lastProcessedComboTick; }
    @Override public void setLastProcessedComboTick(long v) { lastProcessedComboTick = v; }

    @Override public boolean isBroken() { ISlashBladeState d = delegate(); return d != null && d.isBroken(); }
    @Override public void setBroken(boolean v) { ISlashBladeState d = delegate(); if (d != null) { d.setBroken(v); persist(); } }
    @Override public boolean isSealed() { ISlashBladeState d = delegate(); return d != null && d.isSealed(); }
    @Override public void setSealed(boolean v) { ISlashBladeState d = delegate(); if (d != null) { d.setSealed(v); persist(); } }
    @Override public float getBaseAttackModifier() { ISlashBladeState d = delegate(); return d != null ? d.getBaseAttackModifier() : 0f; }
    @Override public void setBaseAttackModifier(float v) { ISlashBladeState d = delegate(); if (d != null) { d.setBaseAttackModifier(v); persist(); } }
    @Override public int getProudSoulCount() { ISlashBladeState d = delegate(); return d != null ? d.getProudSoulCount() : 0; }
    @Override public void setProudSoulCount(int v) { ISlashBladeState d = delegate(); if (d != null) { d.setProudSoulCount(v); persist(); } }
    @Override public int getKillCount() { ISlashBladeState d = delegate(); return d != null ? d.getKillCount() : 0; }
    @Override public void setKillCount(int v) { ISlashBladeState d = delegate(); if (d != null) { d.setKillCount(v); persist(); } }
    @Override public int getRefine() { ISlashBladeState d = delegate(); return d != null ? d.getRefine() : 0; }
    @Override public void setRefine(int v) { ISlashBladeState d = delegate(); if (d != null) { d.setRefine(v); persist(); } }
    @Override public void setSlashArtsKey(ResourceLocation v) { ISlashBladeState d = delegate(); if (d != null) { d.setSlashArtsKey(v); persist(); } }
    @Override public ResourceLocation getSlashArtsKey() { ISlashBladeState d = delegate(); return d != null ? d.getSlashArtsKey() : new ResourceLocation("slashblade", "none"); }
    @Override public boolean isDefaultBewitched() { ISlashBladeState d = delegate(); return d != null && d.isDefaultBewitched(); }
    @Override public void setDefaultBewitched(boolean v) { ISlashBladeState d = delegate(); if (d != null) { d.setDefaultBewitched(v); persist(); } }
    @Override public boolean isDestructable() { ISlashBladeState d = delegate(); return d != null && d.isDestructable(); }
    @Override public void setDestructable(boolean v) { ISlashBladeState d = delegate(); if (d != null) { d.setDestructable(v); persist(); } }
    @Override public List<String> getDefaultSwordTypes() { ISlashBladeState d = delegate(); return d != null ? d.getDefaultSwordTypes() : List.of(); }
    @Override public void setDefaultSwordTypes(List<String> v) { ISlashBladeState d = delegate(); if (d != null) { d.setDefaultSwordTypes(v); persist(); } }
    @Override public String getTranslationKey() { ISlashBladeState d = delegate(); return d != null ? d.getTranslationKey() : ""; }
    @Override public void setTranslationKey(String v) { ISlashBladeState d = delegate(); if (d != null) { d.setTranslationKey(v); persist(); } }
    @Override public CarryType getCarryType() { ISlashBladeState d = delegate(); return d != null ? d.getCarryType() : CarryType.DEFAULT; }
    @Override public void setCarryType(CarryType v) { ISlashBladeState d = delegate(); if (d != null) { d.setCarryType(v); persist(); } }
    @Override public Color getEffectColor() { ISlashBladeState d = delegate(); return d != null ? d.getEffectColor() : Color.WHITE; }
    @Override public void setEffectColor(Color v) { ISlashBladeState d = delegate(); if (d != null) { d.setEffectColor(v); persist(); } }
    @Override public boolean isEffectColorInverse() { ISlashBladeState d = delegate(); return d != null && d.isEffectColorInverse(); }
    @Override public void setEffectColorInverse(boolean v) { ISlashBladeState d = delegate(); if (d != null) { d.setEffectColorInverse(v); persist(); } }
    @Override public Vec3 getFirstPersonOffset() {
        if (firstPersonOffsetOverride != null) return firstPersonOffsetOverride;
        ISlashBladeState d = delegate();
        return d != null ? d.getFirstPersonOffset() : Vec3.ZERO;
    }
    @Override public void setFirstPersonOffset(Vec3 v) {
        firstPersonOffsetOverride = v;
    }
    @Override public Vec3 getAdjust() { ISlashBladeState d = delegate(); return d != null ? d.getAdjust() : Vec3.ZERO; }
    @Override public void setAdjust(Vec3 v) { ISlashBladeState d = delegate(); if (d != null) { d.setAdjust(v); persist(); } }
    @Override public Optional<ResourceLocation> getTexture() { ISlashBladeState d = delegate(); return d != null ? d.getTexture() : Optional.empty(); }
    @Override public void setTexture(ResourceLocation v) { ISlashBladeState d = delegate(); if (d != null) { d.setTexture(v); persist(); } }
    @Override public Optional<ResourceLocation> getModel() { ISlashBladeState d = delegate(); return d != null ? d.getModel() : Optional.empty(); }
    @Override public void setModel(ResourceLocation v) { ISlashBladeState d = delegate(); if (d != null) { d.setModel(v); persist(); } }
    @Override public ResourceLocation getComboRoot() { ISlashBladeState d = delegate(); return d != null ? d.getComboRoot() : new ResourceLocation("slashblade", "none"); }
    @Override public void setComboRoot(ResourceLocation v) { ISlashBladeState d = delegate(); if (d != null) { d.setComboRoot(v); persist(); } }
    @Override public int getDamage() { ISlashBladeState d = delegate(); return d != null ? d.getDamage() : 0; }
    @Override public void setDamage(int v) { ISlashBladeState d = delegate(); if (d != null) { d.setDamage(v); persist(); } }
    @Override public int getMaxDamage() { ISlashBladeState d = delegate(); return d != null ? d.getMaxDamage() : 0; }
    @Override public void setMaxDamage(int v) { ISlashBladeState d = delegate(); if (d != null) { d.setMaxDamage(v); persist(); } }
    @Override public Collection<ResourceLocation> getSpecialEffects() { ISlashBladeState d = delegate(); return d != null ? d.getSpecialEffects() : List.of(); }
    @Override public Optional<List<ResourceLocation>> setSpecialEffects(ListTag v) {
        ISlashBladeState d = delegate();
        if (d == null) return Optional.empty();
        Optional<List<ResourceLocation>> r = d.setSpecialEffects(v);
        persist();
        return r;
    }
    @Override public boolean addSpecialEffect(ResourceLocation v) { ISlashBladeState d = delegate(); if (d == null) return false; boolean r = d.addSpecialEffect(v); persist(); return r; }
    @Override public boolean removeSpecialEffect(ResourceLocation v) { ISlashBladeState d = delegate(); if (d == null) return false; boolean r = d.removeSpecialEffect(v); persist(); return r; }
    @Override public boolean hasSpecialEffect(ResourceLocation v) { ISlashBladeState d = delegate(); return d != null && d.hasSpecialEffect(v); }
    @Override public boolean isEmpty() { ISlashBladeState d = delegate(); return d == null || d.isEmpty(); }
    @Override public void setNonEmpty() { ISlashBladeState d = delegate(); if (d != null) { d.setNonEmpty(); persist(); } }
}
