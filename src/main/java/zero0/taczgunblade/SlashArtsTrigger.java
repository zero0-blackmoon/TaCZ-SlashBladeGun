package zero0.taczgunblade;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.capability.concentrationrank.CapabilityConcentrationRank;
import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.entity.EntityDrive;
import mods.flammpfeil.slashblade.entity.EntityJudgementCut;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import mods.flammpfeil.slashblade.entity.IShootable;
import mods.flammpfeil.slashblade.entity.Projectile;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.registry.SlashArtsRegistry;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import mods.flammpfeil.slashblade.slasharts.SlashArts;
import mods.flammpfeil.slashblade.util.KnockBacks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class SlashArtsTrigger {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SHADOW_MAX_TICKS = 200;

    private SlashArtsTrigger() {}

    public static void register() {
        BladeDamage.hitExtension = SlashArtsTrigger::onBladeHit;
    }

    private static void onBladeHit(Level level, LivingEntity shooter, ItemStack blade,
                                   ISlashBladeState state, LivingEntity target,
                                   Vec3 hitPos, Vec3 direction) {
        if (level.isClientSide) return;
        if (state.isBroken() || state.isSealed()) return;
        ResourceLocation key = state.getSlashArtsKey();
        if (key == null || key.equals(new ResourceLocation("slashblade", "none"))) return;
        try {
            BladeDamage.recordSlashArtHit(target);
            if (key.getNamespace().equals("slashblade") && spawnBaseArt(level, shooter, blade, state, target, hitPos, direction, key.getPath())) {
                return;
            }
            SlashArts arts = SlashArtsRegistry.REGISTRY.get().getValue(key);
            if (arts != null && level instanceof ServerLevel server) {
                startShadow(server, shooter, blade, target, hitPos, direction, arts);
            }
        } catch (Throwable t) {
            LOGGER.warn("Slash art {} failed on hit; falling back to plain hit", key, t);
        }
    }

    private static boolean spawnBaseArt(Level level, LivingEntity shooter, ItemStack blade,
                                        ISlashBladeState state, LivingEntity target,
                                        Vec3 hitPos, Vec3 direction, String path) {
        float yaw = yawOf(direction);
        switch (path) {
            case "judgement_cut" -> {
                EntityJudgementCut cut = new EntityJudgementCut(SlashBlade.RegistryEvents.JudgementCut, level);
                Vec3 pos = target.position().add(0, target.getBbHeight() / 2.0, 0);
                cut.setPos(pos.x, pos.y, pos.z);
                cut.setOwner(shooter);
                cut.setColor(state.getColorCode());
                cut.setRank(rankLevel(level, shooter));

                cut.setDamage(BladeDamage.scaledSlashDamage(shooter, blade, state, target, 1.0));
                level.addFreshEntity(cut);
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_SWEEP,
                        SoundSource.PLAYERS, 0.5f, 0.8f + level.random.nextFloat() * 0.4f);
            }
            case "sakura_end" -> {
                spawnSlashEffect(level, shooter, blade, state, target, hitPos, yaw, 22.5f, 0.5, false, KnockBacks.cancel);
                spawnSlashEffect(level, shooter, blade, state, target, hitPos, yaw, 157.5f, 0.76, true, KnockBacks.cancel);
            }
            case "void_slash" -> spawnVoidSlash(level, shooter, blade, state, target, hitPos, yaw);
            case "circle_slash" -> {
                for (float offset : new float[]{180f, 90f, 0f, -90f}) {
                    spawnSlashEffect(level, shooter, blade, state, target, hitPos,
                            yaw - 22.5f + offset, 0f, 0.325, true, KnockBacks.cancel);
                }
            }
            case "drive_horizontal" -> {
                spawnSlashEffect(level, shooter, blade, state, target, hitPos, yaw, -30f, 0.21, false, KnockBacks.cancel);
                spawnDrive(level, shooter, blade, state, target, hitPos, direction, 0f, 10, 1.5, 2.0f);
            }
            case "drive_vertical" -> {
                spawnSlashEffect(level, shooter, blade, state, target, hitPos, yaw, -80f, 0.21, false, KnockBacks.cancel);
                spawnDrive(level, shooter, blade, state, target, hitPos, direction, -90f, 10, 1.5, 2.0f);
            }
            case "wave_edge" -> {
                spawnSlashEffect(level, shooter, blade, state, target, hitPos, yaw, -80f, 0.21, false, KnockBacks.cancel);

                for (int i = 0; i <= 4; i++) {
                    float speed = 0.2f + level.random.nextFloat() * 0.8f;
                    spawnDrive(level, shooter, blade, state, target, hitPos, direction, 90f, 20, 0.4, speed);
                }
            }
            case "piercing" -> {

                spawnSlashEffect(level, shooter, blade, state, target, hitPos, yaw, 90f, 1.1, false, KnockBacks.toss);
                level.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.PLAYER_ATTACK_SWEEP,
                        SoundSource.PLAYERS, 0.5f, 1.2f);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static EntitySlashEffect spawnSlashEffect(Level level, LivingEntity shooter, ItemStack blade,
                                                      ISlashBladeState state, LivingEntity target,
                                                      Vec3 pos, float yaw, float roll, double ratio,
                                                      boolean critical, KnockBacks knockback) {
        EntitySlashEffect effect = new EntitySlashEffect(SlashBlade.RegistryEvents.SlashEffect, level);
        effect.setPos(pos.x, pos.y, pos.z);
        effect.setOwner(shooter);
        effect.setRotationRoll(roll);
        effect.setYRot(yaw);
        effect.setXRot(0f);
        effect.setColor(state.getColorCode());
        effect.setMute(false);
        effect.setIsCritical(critical);
        effect.setIndirect(true);
        effect.setDamage(BladeDamage.scaledSlashDamage(shooter, blade, state, target, ratio));
        effect.setKnockBack(knockback);
        effect.setRank(rankLevel(level, shooter));
        level.addFreshEntity(effect);
        return effect;
    }

    private static void spawnDrive(Level level, LivingEntity shooter, ItemStack blade,
                                   ISlashBladeState state, LivingEntity target,
                                   Vec3 pos, Vec3 direction, float roll, int lifetime,
                                   double ratio, float speed) {
        EntityDrive drive = new EntityDrive(SlashBlade.RegistryEvents.Drive, level);
        drive.setPos(pos.x, pos.y, pos.z);
        drive.setDamage(BladeDamage.scaledSlashDamage(shooter, blade, state, target, ratio));
        drive.setSpeed(speed);
        drive.shoot(direction.x, direction.y, direction.z, speed, 0f);
        drive.setOwner(shooter);
        drive.setRotationRoll(roll);
        drive.setColor(state.getColorCode());
        drive.setIsCritical(false);
        drive.setKnockBack(KnockBacks.cancel);
        drive.setLifetime(lifetime);
        drive.setRank(rankLevel(level, shooter));
        level.addFreshEntity(drive);
    }

    private static void spawnVoidSlash(Level level, LivingEntity shooter, ItemStack blade,
                                       ISlashBladeState state, LivingEntity target,
                                       Vec3 pos, float yaw) {
        double burstDamage = 5.1 * BladeDamage.calculateDamage(shooter, blade, state, target);
        EntitySlashEffect effect = new EntitySlashEffect(SlashBlade.RegistryEvents.SlashEffect, level) {
            @Override
            public double getDamage() {
                return 0.0;
            }

            @Override
            public SoundEvent getSlashSound() {
                return SoundEvents.WITHER_SHOOT;
            }

            @Override
            protected void tryDespawn() {
                if (!level().isClientSide && getLifetime() < tickCount) {
                    level().playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE,
                            SoundSource.PLAYERS, 1.0f, 0.625f + 0.1f * random.nextFloat());
                    for (Entity hit : new ArrayList<>(getAlreadyHits())) {
                        if (hit instanceof LivingEntity living && living.isAlive() && living != shooter) {
                            Vec3 push = new Vec3(-Math.sin(Math.toRadians(yaw)) * 0.5, 0.05,
                                    Math.cos(Math.toRadians(yaw)) * 0.5);
                            living.push(push.x, push.y, push.z);
                            BladeDamage.hurtCategorized(living, BladeDamage.Category.SLASH_ART,
                                    level().damageSources().mobAttack(shooter), (float) burstDamage);
                        }
                    }
                    discard();
                }
            }
        };
        effect.setPos(pos.x, pos.y, pos.z);
        effect.setOwner(shooter);
        effect.setRotationRoll(180f);
        effect.setYRot(yaw - 22.5f);
        effect.setXRot(0f);
        effect.setColor(state.getColorCode());
        effect.setMute(false);
        effect.setIsCritical(false);
        effect.setIndirect(true);
        effect.setDamage(0.0);
        effect.setKnockBack(KnockBacks.cancel);
        effect.setLifetime(36);
        effect.setRank(rankLevel(level, shooter));
        level.addFreshEntity(effect);
    }

    private static float rankLevel(Level level, LivingEntity shooter) {
        return ((net.minecraftforge.common.capabilities.ICapabilityProvider) shooter)
                .getCapability(CapabilityConcentrationRank.RANK_POINT, null)
                .map(rank -> rank.getRankLevel(level.getGameTime()))
                .orElse(0f);
    }

    private static float yawOf(Vec3 direction) {
        return (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
    }

    private static final List<ShadowTask> SHADOW_TASKS = new ArrayList<>();

    private static final class ShadowTask {
        final ServerLevel level;
        final LivingEntity shooter;
        final FakePlayer shadow;
        final ItemStack bladeCopy;
        final ISlashBladeState copyState;
        final Vec3 hitPos;
        final int startKillCount;
        final int startProudSoul;
        final long startRankPoint;
        int age;
        boolean done;

        ShadowTask(ServerLevel level, LivingEntity shooter, FakePlayer shadow,
                   ItemStack bladeCopy, ISlashBladeState copyState, Vec3 hitPos) {
            this.level = level;
            this.shooter = shooter;
            this.shadow = shadow;
            this.bladeCopy = bladeCopy;
            this.copyState = copyState;
            this.hitPos = hitPos;
            this.startKillCount = copyState.getKillCount();
            this.startProudSoul = copyState.getProudSoulCount();
            this.startRankPoint = rankPoint(shadow);
        }
    }

    private static long rankPoint(LivingEntity entity) {
        return ((net.minecraftforge.common.capabilities.ICapabilityProvider) entity)
                .getCapability(CapabilityConcentrationRank.RANK_POINT, null)
                .map(rank -> rank.getRawRankPoint())
                .orElse(0L);
    }

    private static void startShadow(ServerLevel level, LivingEntity shooter, ItemStack blade,
                                    LivingEntity target, Vec3 hitPos, Vec3 direction, SlashArts arts) {
        ItemStack copy = blade.copy();
        ISlashBladeState copyState = CapabilitySlashBlade.get(copy).orElse(null);
        if (copyState == null) return;

        FakePlayer shadow = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "zero0"));
        shadow.setPos(hitPos.x, hitPos.y, hitPos.z);
        shadow.setYRot(yawOf(direction));
        shadow.setXRot((float) Math.toDegrees(Math.atan2(-direction.y,
                Math.sqrt(direction.x * direction.x + direction.z * direction.z))));
        shadow.yHeadRot = shadow.getYRot();
        shadow.setOnGround(true);
        shadow.setItemSlot(EquipmentSlot.MAINHAND, copy);
        if (shooter instanceof Player player) {
            shadow.experienceLevel = player.experienceLevel;
        }

        double weaponAttack = 1.0;
        for (var mod : copy.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            if (mod.getOperation() == net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION) {
                weaponAttack += mod.getAmount();
            }
        }
        if (shadow.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            shadow.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(weaponAttack);
        }

        ((net.minecraftforge.common.capabilities.ICapabilityProvider) shooter)
                .getCapability(CapabilityConcentrationRank.RANK_POINT, null)
                .ifPresent(src -> ((net.minecraftforge.common.capabilities.ICapabilityProvider) shadow)
                        .getCapability(CapabilityConcentrationRank.RANK_POINT, null)
                        .ifPresent(dst -> {
                            dst.setRawRankPoint(src.getRawRankPoint());
                            dst.setLastUpdte(src.getLastUpdate());
                        }));

        copyState.setTargetEntityId(target.getId());
        copyState.setComboSeq(ComboStateRegistry.NONE.getId());

        ResourceLocation combo = arts.doArts(SlashArts.ArtsType.Success, shadow);
        SlashBladeEvent.PerformSlashArtEvent event =
                new SlashBladeEvent.PerformSlashArtEvent(shooter, 0, copyState, combo, SlashArts.ArtsType.Success);
        if (MinecraftForge.EVENT_BUS.post(event)) return;
        combo = event.getComboState();
        if (combo == null || combo.equals(ComboStateRegistry.NONE.getId())) return;

        ShadowTask task = new ShadowTask(level, shooter, shadow, copy, copyState, hitPos);
        SHADOW_TASKS.add(task);

        copyState.updateComboSeq(shadow, combo);
        reownSpawned(task);
    }

    public static void tickShadowTasks() {
        if (SHADOW_TASKS.isEmpty()) return;
        Iterator<ShadowTask> it = SHADOW_TASKS.iterator();
        while (it.hasNext()) {
            ShadowTask task = it.next();
            try {
                task.age++;
                ResourceLocation loc = task.copyState.resolvCurrentComboState(task.shadow);
                ComboState combo = ComboStateRegistry.REGISTRY.get().getValue(loc);
                if (combo != null && !loc.equals(ComboStateRegistry.NONE.getId())) {
                    combo.tickAction(task.shadow);
                }
                reownSpawned(task);
                if (loc.equals(ComboStateRegistry.NONE.getId()) || task.age > SHADOW_MAX_TICKS) {
                    task.done = true;
                }
            } catch (Throwable t) {
                LOGGER.warn("Shadow slash art failed; falling back to plain hit", t);
                task.done = true;
            }
            if (task.done) {
                finishShadow(task);
                it.remove();
            }
        }
    }

    private static void reownSpawned(ShadowTask task) {
        AABB box = new AABB(task.hitPos, task.hitPos).inflate(64.0);
        for (Entity entity : task.level.getEntitiesOfClass(Entity.class, box,
                e -> e instanceof IShootable shootable && shootable.getShooter() == task.shadow)) {
            ((IShootable) entity).setShooter(task.shooter);
            if (entity instanceof Projectile projectile) {
                projectile.setOwner(task.shooter);
            }
        }
    }

    private static void finishShadow(ShadowTask task) {
        try {

            int killDelta = task.copyState.getKillCount() - task.startKillCount;
            int soulDelta = task.copyState.getProudSoulCount() - task.startProudSoul;
            long rankDelta = rankPoint(task.shadow) - task.startRankPoint;
            if ((killDelta != 0 || soulDelta != 0)
                    && BladeSlot.isGunblade(task.shooter.getMainHandItem())) {
                CapabilitySlashBlade.get(task.shooter.getMainHandItem()).ifPresent(state -> {
                    if (killDelta != 0) state.setKillCount(state.getKillCount() + killDelta);
                    if (soulDelta != 0) state.setProudSoulCount(state.getProudSoulCount() + soulDelta);
                });
            }
            if (rankDelta != 0) {
                ((net.minecraftforge.common.capabilities.ICapabilityProvider) task.shooter)
                        .getCapability(CapabilityConcentrationRank.RANK_POINT, null)
                        .ifPresent(rank -> rank.setRawRankPoint(rank.getRawRankPoint() + rankDelta));
            }
        } catch (Throwable t) {
            LOGGER.warn("Shadow slash art credit transfer failed", t);
        } finally {
            task.shadow.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            task.shadow.discard();
        }
    }
}
