package zero0.taczgunblade;

import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import zero0.taczgunblade.network.LockOnPacket;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class LockOn {
    private LockOn() {}

    private static final Map<UUID, Integer> TARGETS = new WeakHashMap<>();

    private static boolean lockable(ServerPlayer player, Entity entity) {
        return entity instanceof LivingEntity living
                && living.isAlive()
                && entity != player
                && !entity.isSpectator();
    }

    public static void acquire(ServerPlayer player) {
        ItemStack gun = player.getMainHandItem();
        if (!BladeSlot.isGunblade(gun) || !BladeSlot.hasBlade(gun)) {
            clear(player);
            return;
        }
        LivingEntity target = select(player);
        if (target == null) {
            clear(player);
            return;
        }
        TARGETS.put(player.getUUID(), target.getId());
        CapabilitySlashBlade.get(gun).ifPresent(state -> state.setTargetEntityId(target.getId()));
        send(player, target.getId());
    }

    public static void clear(ServerPlayer player) {
        if (TARGETS.remove(player.getUUID()) != null) {
            ItemStack gun = player.getMainHandItem();
            if (BladeSlot.isGunblade(gun)) {
                CapabilitySlashBlade.get(gun).ifPresent(state -> state.setTargetEntityId(0));
            }
            send(player, -1);
        }
    }

    private static void send(ServerPlayer player, int targetId) {
        TaCZGunblade.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new LockOnPacket(targetId));
    }

    @Nullable
    private static LivingEntity select(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(40.0));

        HitResult blockHit = player.level().clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDist = blockHit.getType() == HitResult.Type.MISS
                ? 40.0 : eye.distanceTo(blockHit.getLocation());
        AABB search = player.getBoundingBox().expandTowards(look.scale(maxDist)).inflate(1.0);
        EntityHitResult entityHit = net.minecraft.world.entity.projectile.ProjectileUtil
                .getEntityHitResult(player.level(), player, eye,
                        eye.add(look.scale(maxDist)), search,
                        e -> lockable(player, e));
        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity living) {
            return living;
        }
        AABB box = player.getBoundingBox().inflate(12.0, 6.0, 12.0);
        LivingEntity nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (Entity entity : player.level().getEntities(player, box, e -> lockable(player, e))) {
            double dist = entity.distanceToSqr(player);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = (LivingEntity) entity;
            }
        }
        return nearest;
    }

    @Nullable
    public static LivingEntity current(LivingEntity shooter) {
        if (!(shooter instanceof ServerPlayer player)) return null;
        Integer id = TARGETS.get(player.getUUID());
        if (id == null) return null;
        Entity entity = player.level().getEntity(id);
        if (!lockable(player, entity)) {
            clear(player);
            return null;
        }
        return (LivingEntity) entity;
    }

    public static Vec3 aimDirection(LivingEntity shooter, Vec3 fallback) {
        LivingEntity target = current(shooter);
        if (target == null) return fallback;
        Vec3 eye = shooter.getEyePosition();
        Vec3 centre = target.position().add(0, target.getBbHeight() * 0.5, 0);
        double dist = eye.distanceTo(centre);
        double flightTicks = dist / 13.79;
        Vec3 lead = centre.add(target.getDeltaMovement().scale(flightTicks));
        Vec3 dir = lead.subtract(eye);
        return dir.lengthSqr() > 1.0e-6 ? dir.normalize() : fallback;
    }
}
