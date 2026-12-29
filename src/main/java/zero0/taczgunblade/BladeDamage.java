package zero0.taczgunblade;

import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.SlashBladeConfig;
import mods.flammpfeil.slashblade.capability.concentrationrank.CapabilityConcentrationRank;
import mods.flammpfeil.slashblade.capability.concentrationrank.IConcentrationRank;
import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.entity.EntityJudgementCut;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.registry.ModAttributes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class BladeDamage {
    private BladeDamage() {}

    public enum Category { MELEE, BLADE_PROJECTILE, SLASH_ART }

    private static final int CATEGORY_INVULN_TICKS = 10;
    private static final Map<LivingEntity, EnumMap<Category, Long>> LAST_HIT = new WeakHashMap<>();

    public interface HitExtension {
        void onBladeHit(Level level, LivingEntity shooter, ItemStack blade,
                        ISlashBladeState state, LivingEntity target, Vec3 hitPos, Vec3 direction);
    }

    @Nullable
    public static HitExtension hitExtension;

    public static double weaponAttack(ItemStack blade) {
        double weaponAttack = 1.0;
        for (AttributeModifier mod : blade.getAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(Attributes.ATTACK_DAMAGE)) {
            if (mod.getOperation() == AttributeModifier.Operation.ADDITION) {
                weaponAttack += mod.getAmount();
            }
        }
        return weaponAttack;
    }

    public static double calculateDamage(LivingEntity shooter, ItemStack blade,
                                         ISlashBladeState state, LivingEntity target) {
        double weaponAttack = weaponAttack(blade);
        double enchantBonus = EnchantmentHelper.getDamageBonus(blade, target.getMobType())
                - EnchantmentHelper.getDamageBonus(blade, net.minecraft.world.entity.MobType.UNDEFINED);
        double rankBonus = rankBonus(shooter, state);
        double scale = 1.0;
        if (shooter.getAttribute(ModAttributes.getSlashBladeDamage()) != null) {
            scale = shooter.getAttributeValue(ModAttributes.getSlashBladeDamage());
        }
        double configMultiplier = SlashBladeConfig.SLASHBLADE_DAMAGE_MULTIPLIER.get();
        return (weaponAttack + rankBonus) * scale * configMultiplier + enchantBonus;
    }

    static double rankBonus(LivingEntity shooter, ISlashBladeState state) {
        return ((net.minecraftforge.common.capabilities.ICapabilityProvider) shooter).getCapability(CapabilityConcentrationRank.RANK_POINT, null).map(rank -> {
            long now = shooter.level().getGameTime();
            IConcentrationRank.ConcentrationRanks r = rank.getRank(now);
            double bonus = r.level / 2.0;
            if (r.level >= IConcentrationRank.ConcentrationRanks.S.level
                    && shooter instanceof Player player) {
                double refineBonus = Math.min(player.experienceLevel, state.getRefine())
                        * SlashBladeConfig.REFINE_DAMAGE_MULTIPLIER.get();
                bonus = Math.max(bonus, refineBonus);
            }
            return bonus;
        }).orElse(0.0);
    }

    public static boolean hurtCategorized(LivingEntity target, Category category,
                                          DamageSource source, float amount) {
        long now = target.level().getGameTime();
        EnumMap<Category, Long> hits = LAST_HIT.computeIfAbsent(target, t -> new EnumMap<>(Category.class));
        Long last = hits.get(category);
        if (last != null && now - last < CATEGORY_INVULN_TICKS) {
            return false;
        }
        int savedInvuln = target.invulnerableTime;
        target.invulnerableTime = 0;
        boolean landed = target.hurt(source, amount);
        if (landed) {
            hits.put(category, now);

            target.invulnerableTime = Math.max(target.invulnerableTime, savedInvuln);
        } else {
            target.invulnerableTime = savedInvuln;
        }
        return landed;
    }

    public static void applyBladeHit(Level level, LivingEntity shooter, ItemStack blade,
                                     ISlashBladeState state, LivingEntity target, Vec3 hitPos, Vec3 direction) {
        double damage = calculateDamage(shooter, blade, state, target);
        DamageSource source = shooter instanceof Player player
                ? level.damageSources().playerAttack(player)
                : level.damageSources().mobAttack(shooter);
        hurtCategorized(target, Category.BLADE_PROJECTILE, source, (float) damage);
        MinecraftForge.EVENT_BUS.post(new SlashBladeEvent.HitEvent(blade, state, shooter, target));
        if (hitExtension != null) {
            hitExtension.onBladeHit(level, shooter, blade, state, target, hitPos, direction);
        }
    }

    public static void applyEmptyHit(Level level, LivingEntity shooter, LivingEntity target) {
        DamageSource source = shooter instanceof Player player
                ? level.damageSources().playerAttack(player)
                : level.damageSources().mobAttack(shooter);
        hurtCategorized(target, Category.BLADE_PROJECTILE, source, 1.0f);
    }

    public static void spawnLifetimeJudgementCutFixed(Level level, LivingEntity shooter,
                                                      Vec3 pos, double damage, int color) {
        EntityJudgementCut cut = new EntityJudgementCut(SlashBlade.RegistryEvents.JudgementCut, level);
        cut.setPos(pos.x, pos.y, pos.z);
        cut.setOwner(shooter);
        cut.setColor(color);
        cut.setRank(0);
        double attackAttr = shooter.getAttributeValue(Attributes.ATTACK_DAMAGE);
        cut.setDamage(attackAttr > 0 ? damage / attackAttr : damage);
        level.addFreshEntity(cut);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.5f, 0.8f + level.random.nextFloat() * 0.4f);
    }

    public static double scaledSlashDamage(LivingEntity shooter, ItemStack blade,
                                           ISlashBladeState state, LivingEntity target, double ratio) {
        double scale = 1.0;
        if (shooter.getAttribute(ModAttributes.getSlashBladeDamage()) != null) {
            scale = shooter.getAttributeValue(ModAttributes.getSlashBladeDamage());
        }
        double configMultiplier = SlashBladeConfig.SLASHBLADE_DAMAGE_MULTIPLIER.get();
        double attackAttr = shooter.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (attackAttr <= 0 || scale <= 0 || configMultiplier <= 0) return ratio;
        double wanted = ratio * calculateDamage(shooter, blade, state, target);
        double value = (wanted / (scale * configMultiplier) - rankBonus(shooter, state)) / attackAttr;
        return Math.max(0.0, value);
    }

    public static void recordSlashArtHit(LivingEntity target) {
        LAST_HIT.computeIfAbsent(target, t -> new EnumMap<>(Category.class))
                .put(Category.SLASH_ART, target.level().getGameTime());
    }

    public static void spawnLifetimeJudgementCut(Level level, LivingEntity shooter,
                                                 ItemStack blade, ISlashBladeState state, Vec3 pos) {
        EntityJudgementCut cut = new EntityJudgementCut(SlashBlade.RegistryEvents.JudgementCut, level);
        cut.setPos(pos.x, pos.y, pos.z);
        cut.setOwner(shooter);
        cut.setColor(state.getColorCode());
        ((net.minecraftforge.common.capabilities.ICapabilityProvider) shooter).getCapability(CapabilityConcentrationRank.RANK_POINT, null).ifPresent(rank ->
                cut.setRank(rank.getRankLevel(level.getGameTime())));
        double shooterAttack = shooter.getAttributeValue(Attributes.ATTACK_DAMAGE) + rankBonus(shooter, state);
        double bladeDamage = calculateDamage(shooter, blade, state, shooter);
        double rate = shooterAttack > 0 ? bladeDamage / shooterAttack : 1.0;
        cut.setDamage(Math.max(0.0, rate));
        level.addFreshEntity(cut);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.5f, 0.8f + level.random.nextFloat() * 0.4f);
    }
}
