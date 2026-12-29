package zero0.taczgunblade.entity;

import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import zero0.taczgunblade.BladeDamage;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class BladeProjectileEntity extends Entity {

    public static final double SPEED = 275.8 / 20.0;
    public static final int LIFETIME_TICKS = 60;

    private static final EntityDataAccessor<ItemStack> DISPLAY_STACK =
            SynchedEntityData.defineId(BladeProjectileEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> STUCK =
            SynchedEntityData.defineId(BladeProjectileEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable private UUID ownerUuid;
    @Nullable private LivingEntity owner;
    private ItemStack blade = ItemStack.EMPTY;
    private int age;

    private boolean emptySlot;

    public BladeProjectileEntity(EntityType<BladeProjectileEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public BladeProjectileEntity(EntityType<BladeProjectileEntity> type, Level level,
                                 LivingEntity owner, ItemStack bladeSnapshot, Vec3 pos, Vec3 direction) {
        this(type, level, owner, bladeSnapshot, pos, direction, false);
    }

    public BladeProjectileEntity(EntityType<BladeProjectileEntity> type, Level level,
                                 LivingEntity owner, ItemStack bladeSnapshot, Vec3 pos, Vec3 direction,
                                 boolean emptySlot) {
        this(type, level);
        this.owner = owner;
        this.ownerUuid = owner.getUUID();
        this.blade = bladeSnapshot;
        this.emptySlot = emptySlot;
        setPos(pos.x, pos.y, pos.z);
        Vec3 velocity = direction.normalize().scale(SPEED);
        setDeltaMovement(velocity);
        setYRot((float) (Math.toDegrees(Math.atan2(-velocity.x, velocity.z))));
        setXRot((float) (Math.toDegrees(Math.atan2(-velocity.y,
                Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z)))));
        entityData.set(DISPLAY_STACK, makeDisplayStack(bladeSnapshot));
    }

    static ItemStack makeDisplayStack(ItemStack blade) {
        ItemStack display = new ItemStack(blade.getItem());
        CompoundTag tag = new CompoundTag();
        CompoundTag bladeTag = blade.getTag();
        if (bladeTag != null) {
            if (bladeTag.contains("Enchantments")) {
                tag.put("Enchantments", bladeTag.get("Enchantments").copy());
            }
            if (bladeTag.contains("bladeState", CompoundTag.TAG_COMPOUND)) {
                CompoundTag state = bladeTag.getCompound("bladeState");
                CompoundTag view = new CompoundTag();
                for (String key : new String[]{"ModelName", "TextureName", "isBroken", "isSealed",
                        "SummonedSwordColor", "SummonedSwordColorInverse", "translationKey",
                        "defaultSwordTypes", "StandbyRenderType", "adjustXYZ"}) {
                    if (state.contains(key)) view.put(key, state.get(key).copy());
                }
                tag.put("bladeState", view);
            }
        }
        if (!tag.isEmpty()) display.setTag(tag);
        return display;
    }

    public ItemStack getDisplayStack() {
        return entityData.get(DISPLAY_STACK);
    }

    public boolean isStuck() {
        return entityData.get(STUCK);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DISPLAY_STACK, ItemStack.EMPTY);
        entityData.define(STUCK, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {

            if (!isStuck()) {
                Vec3 v = getDeltaMovement();
                setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
            }
            return;
        }
        age++;
        if (age > LIFETIME_TICKS) {
            expire();
            return;
        }
        if (isStuck()) {
            return;
        }
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());

        BlockHitResult blockHit = level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double blockDistSq = blockHit.getType() == HitResult.Type.MISS
                ? Double.MAX_VALUE : from.distanceToSqr(blockHit.getLocation());

        LivingEntity hitTarget = null;
        Vec3 hitPos = null;
        double hitDistSq = Double.MAX_VALUE;
        AABB search = new AABB(from, to).inflate(1.0);
        List<LivingEntity> candidates = level().getEntitiesOfClass(LivingEntity.class, search,
                e -> e.isAlive() && e != resolveOwner() && !e.isSpectator());
        for (LivingEntity candidate : candidates) {
            Optional<Vec3> clip = candidate.getBoundingBox().inflate(0.3).clip(from, to);
            if (clip.isPresent()) {
                double d = from.distanceToSqr(clip.get());
                if (d < hitDistSq) {
                    hitDistSq = d;
                    hitTarget = candidate;
                    hitPos = clip.get();
                }
            }
        }

        if (hitTarget != null && hitDistSq <= blockDistSq) {
            setPos(hitPos.x, hitPos.y, hitPos.z);
            onHitLiving(hitTarget, hitPos);
            discard();
            return;
        }
        if (blockHit.getType() != HitResult.Type.MISS) {
            Vec3 loc = blockHit.getLocation();

            Vec3 dir = getDeltaMovement().normalize();
            setPos(loc.x + dir.x * 0.1, loc.y + dir.y * 0.1, loc.z + dir.z * 0.1);
            entityData.set(STUCK, true);
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        setPos(to.x, to.y, to.z);
    }

    private void onHitLiving(LivingEntity target, Vec3 hitPos) {
        LivingEntity shooter = resolveOwner();
        if (shooter == null || blade.isEmpty()) return;
        if (emptySlot) {
            BladeDamage.applyEmptyHit(level(), shooter, target);
            return;
        }
        ISlashBladeState state = CapabilitySlashBlade.get(blade).orElse(null);
        if (state == null) return;
        Vec3 direction = getDeltaMovement().lengthSqr() > 0
                ? getDeltaMovement().normalize() : shooter.getLookAngle();
        BladeDamage.applyBladeHit(level(), shooter, blade, state, target, hitPos, direction);
    }

    private void expire() {
        LivingEntity shooter = resolveOwner();
        if (shooter != null && !blade.isEmpty()) {
            if (emptySlot) {

                BladeDamage.spawnLifetimeJudgementCutFixed(
                        level(), shooter, position(), 1.0, 0xD02020);
            } else {
                ISlashBladeState state = CapabilitySlashBlade.get(blade).orElse(null);
                if (state != null) {
                    BladeDamage.spawnLifetimeJudgementCut(level(), shooter, blade, state, position());
                }
            }
        }
        discard();
    }

    @Nullable
    private LivingEntity resolveOwner() {
        if (owner != null && !owner.isRemoved()) return owner;
        if (ownerUuid != null && level() instanceof net.minecraft.server.level.ServerLevel server) {
            Entity e = server.getEntity(ownerUuid);
            if (e instanceof LivingEntity living) {
                owner = living;
                return living;
            }
        }
        return null;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        age = tag.getInt("Age");
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        if (tag.contains("Blade", CompoundTag.TAG_COMPOUND)) {
            blade = ItemStack.of(tag.getCompound("Blade"));
            entityData.set(DISPLAY_STACK, makeDisplayStack(blade));
        }
        entityData.set(STUCK, tag.getBoolean("Stuck"));
        emptySlot = tag.getBoolean("EmptySlot");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", age);
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        if (!blade.isEmpty()) tag.put("Blade", blade.save(new CompoundTag()));
        tag.putBoolean("Stuck", isStuck());
        tag.putBoolean("EmptySlot", emptySlot);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return true;
    }
}
