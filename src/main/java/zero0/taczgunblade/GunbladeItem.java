package zero0.taczgunblade;

import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.item.ModernKineticGunItem;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.network.message.event.ServerMessageGunFire;
import com.tacz.guns.network.message.event.ServerMessageGunFirePost;
import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.util.KnockBacks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.LogicalSide;
import zero0.taczgunblade.client.GunbladeRenderer;
import zero0.taczgunblade.entity.BladeProjectileEntity;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class GunbladeItem extends ModernKineticGunItem {

    private static final Map<UUID, Integer> COMBO_STEP = new WeakHashMap<>();

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> consumer.accept(
                new IClientItemExtensions() {
                    private GunbladeRenderer renderer;

                    @Override
                    public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                        if (renderer == null) renderer = new GunbladeRenderer();
                        return renderer;
                    }
                }));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return Rarity.EPIC;
    }

    public int getDefaultTooltipHideFlags(ItemStack stack) {
        return com.tacz.guns.item.GunTooltipPart.PACK_INFO.getMask();
    }

    @Override
    public boolean isCanCrawl(ItemStack gun) {
        return false;
    }

    @Override
    public void melee(ShooterDataHolder dataHolder, LivingEntity user, ItemStack gunItem) {

    }

    @Override
    public void shoot(ShooterDataHolder dataHolder, ItemStack gunItem,
                      Supplier<Float> pitch, Supplier<Float> yaw, LivingEntity shooter) {

        shootBlade(dataHolder, gunItem, pitch, yaw, shooter);
    }

    private void shootBlade(ShooterDataHolder dataHolder, ItemStack gunItem,
                            Supplier<Float> pitch, Supplier<Float> yaw, LivingEntity shooter) {
        if (shooter.level().isClientSide) return;
        ModernKineticGunScriptAPI api = new ModernKineticGunScriptAPI();
        api.setItemStack(gunItem);
        api.setShooter(shooter);
        api.setDataHolder(dataHolder);
        if (api.isShootingNeedConsumeAmmo() && !api.reduceAmmoOnce()) {
            return;
        }
        if (MinecraftForge.EVENT_BUS.post(new GunFireEvent(shooter, gunItem, LogicalSide.SERVER))) {
            return;
        }
        NetworkHandler.sendToTrackingEntity(new ServerMessageGunFire(shooter.getId(), gunItem), shooter);

        float p = pitch != null ? pitch.get() : shooter.getXRot();
        float y = yaw != null ? yaw.get() : shooter.getYRot();
        Vec3 direction = LockOn.aimDirection(shooter, Vec3.directionFromRotation(p, y));
        Vec3 pos = shooter.getEyePosition().add(direction.scale(0.5));
        boolean emptySlot = !BladeSlot.hasBlade(gunItem);
        ItemStack bladeSnapshot = emptySlot
                ? BladeSlot.blackMumeiStack() : BladeSlot.getBlade(gunItem);
        BladeProjectileEntity projectile = new BladeProjectileEntity(
                TaCZGunblade.BLADE_PROJECTILE.get(), shooter.level(), shooter,
                bladeSnapshot, pos, direction, emptySlot);
        shooter.level().addFreshEntity(projectile);

        int step = playSwing(shooter);
        spawnSlashTrail(shooter, bladeSnapshot, emptySlot, direction, step);
        if (!emptySlot) {
            meleeSlash(shooter, gunItem, bladeSnapshot, direction);
        }
        reflectArrows(shooter);

        MinecraftForge.EVENT_BUS.post(new GunFirePostEvent(shooter, gunItem, LogicalSide.SERVER));
        NetworkHandler.sendToTrackingEntity(new ServerMessageGunFirePost(shooter.getId(), gunItem), shooter);
    }

    private int playSwing(LivingEntity shooter) {
        int step = COMBO_STEP.getOrDefault(shooter.getUUID(), 0);
        COMBO_STEP.put(shooter.getUUID(), (step + 1) % GunCombos.FIRE_STEPS.size());
        GunCombos.postMotion(shooter, GunCombos.FIRE_STEPS.get(step).id());
        shooter.level().playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
                1.0f, 0.9f + shooter.getRandom().nextFloat() * 0.2f);
        return step;
    }

    private static final float[][] TRAIL_ROLLS = {
            {-10f}, {170f}, {-61f, 138f}, {45f, 50f}, {-30f, 145f}};

    private static final int TRAIL_COLOR = 0x2266FF;

    private void spawnSlashTrail(LivingEntity shooter, ItemStack blade,
                                 boolean emptySlot, Vec3 direction, int step) {
        Vec3 pos = shooter.position()
                .add(0, shooter.getBbHeight() * 0.75, 0)
                .add(direction.scale(0.3));
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float rank = ((net.minecraftforge.common.capabilities.ICapabilityProvider) shooter)
                .getCapability(
                        mods.flammpfeil.slashblade.capability.concentrationrank
                                .CapabilityConcentrationRank.RANK_POINT, null)
                .map(r -> r.getRankLevel(shooter.level().getGameTime()))
                .orElse(0f);
        for (float roll : TRAIL_ROLLS[step % TRAIL_ROLLS.length]) {
            EntitySlashEffect effect = new EntitySlashEffect(
                    SlashBlade.RegistryEvents.SlashEffect, shooter.level());
            effect.setPos(pos.x, pos.y, pos.z);
            effect.setOwner(shooter);
            effect.setRotationRoll(roll);
            effect.setYRot(yaw);
            effect.setXRot(0f);
            effect.setColor(TRAIL_COLOR);
            effect.setMute(true);
            effect.setIsCritical(false);
            effect.setDamage(0.0);
            effect.setKnockBack(KnockBacks.cancel);
            effect.setLifetime(10);
            effect.setRank(rank);
            shooter.level().addFreshEntity(effect);
        }
    }

    private void meleeSlash(LivingEntity shooter, ItemStack gunItem,
                            ItemStack blade, Vec3 direction) {
        ISlashBladeState state = CapabilitySlashBlade.get(blade).orElse(null);
        if (state == null || state.isEmpty()) return;
        Vec3 eye = shooter.getEyePosition();
        AABB box = shooter.getBoundingBox().inflate(3.5);
        for (Entity entity : shooter.level().getEntities(shooter, box,
                e -> e instanceof LivingEntity living && living.isAlive())) {
            LivingEntity target = (LivingEntity) entity;
            Vec3 toTarget = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(eye);
            double dist = toTarget.length();
            if (dist > 3.5 || dist < 1.0e-4) continue;
            if (toTarget.normalize().dot(direction) < 0.5) continue;
            double damage = BladeDamage.calculateDamage(shooter, blade, state, target);
            DamageSource source = shooter instanceof Player player
                    ? shooter.level().damageSources().playerAttack(player)
                    : shooter.level().damageSources().mobAttack(shooter);
            if (BladeDamage.hurtCategorized(target, BladeDamage.Category.MELEE,
                    source, (float) damage)) {
                MinecraftForge.EVENT_BUS.post(
                        new SlashBladeEvent.HitEvent(blade, state, shooter, target));
            }
        }
    }

    private void reflectArrows(LivingEntity shooter) {
        Vec3 eye = shooter.getEyePosition();
        Vec3 look = shooter.getLookAngle();
        AABB box = shooter.getBoundingBox().inflate(3.0);
        for (Entity entity : shooter.level().getEntities(shooter, box,
                e -> e instanceof AbstractArrow)) {
            AbstractArrow arrow = (AbstractArrow) entity;
            if (arrow.getOwner() == shooter) continue;
            Vec3 toArrow = arrow.position().subtract(eye);
            if (toArrow.length() > 3.0) continue;
            if (toArrow.normalize().dot(look) < 0.3) continue;
            double speed = Math.max(1.0, arrow.getDeltaMovement().length());
            arrow.setDeltaMovement(look.scale(speed));
            arrow.setOwner(shooter);
            arrow.hurtMarked = true;
        }
    }

    @Nullable
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new BladeCapabilityProvider(stack);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }
}
