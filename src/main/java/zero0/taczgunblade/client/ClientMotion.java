package zero0.taczgunblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.client.renderer.model.BladeModelManager;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import mods.flammpfeil.slashblade.compat.playerAnim.VmdAnimation;
import mods.flammpfeil.slashblade.event.BladeMotionEvent;
import mods.flammpfeil.slashblade.event.client.PlayerAnimationInitEvent;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;
import zero0.taczgunblade.BladeSlot;
import zero0.taczgunblade.GunCombos;

import java.awt.Color;

public final class ClientMotion {
    private ClientMotion() {}

    private static final org.apache.logging.log4j.Logger LOGGER =
            org.apache.logging.log4j.LogManager.getLogger("TaCZGunblade");

    private static final boolean PLAYER_ANIMATOR_PRESENT = detectPlayerAnimator();
    private static boolean warnedNoPlayerAnimator;

    private static boolean detectPlayerAnimator() {
        try {
            Class.forName("dev.kosmx.playerAnim.api.layered.AnimationStack",
                    false, ClientMotion.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    private static long swingStartTick = -100;
    private static int swingStep;

    private static final java.util.Map<java.util.UUID, float[]> RELOAD_BEHIND =
            new java.util.HashMap<>();
    private static long reloadHintTick = -100;
    private static int lockTargetId = -1;

    public record MotionRecord(ResourceLocation combo, long actionTime) {}
    private static final java.util.Map<java.util.UUID, MotionRecord> LAST_MOTION =
            new java.util.HashMap<>();

    private static final java.util.Map<java.util.UUID, Long> LAST_FIRE_MOTION_TICK =
            new java.util.HashMap<>();
    private static boolean postingLocal;

    public static MotionRecord lastMotion(java.util.UUID uuid) {
        return LAST_MOTION.get(uuid);
    }

    public static void onShoot() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        swingStartTick = mc.level.getGameTime();

        int step = swingStep;
        swingStep = (swingStep + 1) % GunCombos.FIRE_STEPS.size();

        postLocalMotion(GunCombos.FIRE_STEPS.get(step).id());
    }

    private static void postLocalMotion(ResourceLocation combo) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        ensureAnimations();
        postingLocal = true;
        try {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                    new BladeMotionEvent(mc.player, combo, mc.level.getGameTime()));
        } finally {
            postingLocal = false;
        }
    }

    public static void onBladeMotion(BladeMotionEvent event) {
        ResourceLocation combo = event.getCombo();
        if (combo == null) {
            return;
        }
        LivingEntity entity = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (!zero0.taczgunblade.TaCZGunblade.MOD_ID.equals(combo.getNamespace())) {

            ItemStack gun = entity.getMainHandItem();
            if (BladeSlot.isGunblade(gun) && BladeSlot.hasBlade(gun)) {
                LAST_MOTION.put(entity.getUUID(),
                        new MotionRecord(combo, event.getActionTime()));
                CapabilitySlashBlade.get(gun).ifPresent(state -> {
                    state.setComboSeq(combo);
                    state.setLastActionTime(event.getActionTime());
                });
            }
            return;
        }

        if (combo.getPath().startsWith("gun_combo") && mc.level != null) {
            long now = mc.level.getGameTime();
            Long last = LAST_FIRE_MOTION_TICK.get(entity.getUUID());

            if (last != null && now >= last
                    && now - last < GunCombos.MOTION_RESTART_INTERVAL) {
                event.setCanceled(true);
                return;
            }
            LAST_FIRE_MOTION_TICK.put(entity.getUUID(), now);
        }
        boolean local = mc.player != null && entity == mc.player;
        if (local && !postingLocal) {
            MotionRecord last = LAST_MOTION.get(entity.getUUID());
            long window = 3;
            if (last != null && last.combo().equals(combo)
                    && Math.abs(event.getActionTime() - last.actionTime()) <= window) {
                event.setCanceled(true);
                return;
            }
        }
        LAST_MOTION.put(entity.getUUID(),
                new MotionRecord(combo, event.getActionTime()));
        ItemStack gun = entity.getMainHandItem();
        if (BladeSlot.isGunblade(gun) && BladeSlot.hasBlade(gun)) {
            CapabilitySlashBlade.get(gun).ifPresent(state -> {
                state.setComboSeq(combo);
                state.setLastActionTime(event.getActionTime());
            });
        }

        if (playBodyMotion(event)) {
            event.setCanceled(true);
        }
    }

    private static boolean playBodyMotion(BladeMotionEvent event) {
        LivingEntity entity = event.getEntity();
        if (!PLAYER_ANIMATOR_PRESENT) {

            return true;
        }
        try {
            ensureAnimations();
            Class<?> overrider = Class.forName(
                    "mods.flammpfeil.slashblade.compat.playerAnim.PlayerAnimationOverrider");
            Object instance = overrider.getMethod("getInstance").invoke(null);
            overrider.getMethod("onBladeAnimationStart", BladeMotionEvent.class)
                    .invoke(instance, event);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("Direct body-motion playback failed for {}; "
                    + "leaving event for the normal overrider path", event.getCombo(), e);
            return false;
        }
    }

    private static final java.util.Set<Object> WRAPPED_RENDERERS =
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void ensureReloadLayer(Object renderer) {
        if (renderer == null || WRAPPED_RENDERERS.contains(renderer)) return;
        WRAPPED_RENDERERS.add(renderer);
        try {
            java.lang.reflect.Field layersField = null;
            for (Class<?> c = renderer.getClass(); c != null; c = c.getSuperclass()) {
                for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                    if (java.util.List.class.isAssignableFrom(f.getType())) {
                        layersField = f;
                        break;
                    }
                }
                if (layersField != null) break;
            }
            if (layersField == null) return;
            layersField.setAccessible(true);
            java.util.List layers = (java.util.List) layersField.get(renderer);
            for (int i = 0; i < layers.size(); i++) {
                Object layer = layers.get(i);
                if (layer instanceof mods.flammpfeil.slashblade.client.renderer.layers.LayerMainBlade
                        && !(layer instanceof ReloadBladeLayer)
                        && !(layer instanceof EmptyBladeLayer)) {
                    layers.set(i, new ReloadBladeLayer(
                            (net.minecraft.client.renderer.entity.RenderLayerParent) renderer,
                            (mods.flammpfeil.slashblade.client.renderer.layers.LayerMainBlade) layer));
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Failed to wrap SlashBlade main blade layer; "
                    + "third-person reload behind-the-back move will not show", e);
        }
    }

    public static void renderBodyRotation(
            net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        if (event.getRenderer() instanceof
                net.minecraft.client.renderer.entity.player.PlayerRenderer) {
            ensureReloadLayer(event.getRenderer());
        }
        LivingEntity entity = event.getEntity();
        ItemStack gun = entity.getMainHandItem();
        if (!BladeSlot.isGunblade(gun)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        MotionRecord last = LAST_MOTION.get(entity.getUUID());
        resyncCombo(entity);
        if (PLAYER_ANIMATOR_PRESENT) return;
        float sbYaw = 0.0f;
        if (last != null && "gun_combo_a4".equals(last.combo().getPath())) {
            float elapsed = (mc.level.getGameTime() - last.actionTime())
                    + event.getPartialTick();

            float turns = Mth.clamp(elapsed - 3.0f, 0.0f, 5.0f);
            sbYaw = 72.0f * turns;
            if (elapsed >= GunCombos.MOTION_TICKS) sbYaw = 0.0f;
        }
        PoseStack pose = event.getPoseStack();
        float partial = event.getPartialTick();
        float bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0f - bodyYaw));
        mods.flammpfeil.slashblade.event.client.UserPoseOverrider
                .anotherPoseRotP(pose, entity, partial);
        if (sbYaw != 0.0f) {
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(sbYaw));
        }
        mods.flammpfeil.slashblade.event.client.UserPoseOverrider
                .anotherPoseRotN(pose, entity, partial);
        pose.mulPose(com.mojang.math.Axis.YN.rotationDegrees(180.0f - bodyYaw));
    }

    public static void resyncCombo(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        ItemStack gun = entity.getMainHandItem();
        if (!BladeSlot.isGunblade(gun) || !BladeSlot.hasBlade(gun)) return;
        MotionRecord last = LAST_MOTION.get(entity.getUUID());
        if (last == null) return;
        long elapsed = mc.level.getGameTime() - last.actionTime();

        if (elapsed < -2 || elapsed > motionWindowTicks(last.combo())) return;
        CapabilitySlashBlade.get(gun).ifPresent(state -> {
            if (!last.combo().equals(state.getComboSeq())
                    || state.getLastActionTime() != last.actionTime()) {
                state.setComboSeq(last.combo());
                state.setLastActionTime(last.actionTime());
            }
        });
    }

    private static long motionWindowTicks(ResourceLocation combo) {
        ComboState state = ComboStateRegistry.REGISTRY.get().getValue(combo);
        long timeoutTicks = state != null
                ? state.getTimeoutMS() / 50L : GunCombos.MOTION_TICKS;
        return timeoutTicks + 4;
    }

    public static void onReloadStart() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        reloadHintTick = mc.level.getGameTime();
    }

    public static void onReloadFinish() {

        reloadHintTick = -100;
    }

    public static float reloadBehindAmount(LivingEntity entity, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0.0f;
        ItemStack gun = entity.getMainHandItem();
        float[] state = RELOAD_BEHIND.computeIfAbsent(entity.getUUID(),
                k -> new float[]{0.0f, -1000.0f});
        float now = mc.level.getGameTime() + partialTick;
        float target = 0.0f;
        if (BladeSlot.isGunblade(gun)) {
            try {
                com.tacz.guns.api.entity.ReloadState reload =
                        com.tacz.guns.api.entity.IGunOperator
                                .fromLivingEntity(entity).getSynReloadState();
                if (reload != null && reload.getStateType().isReloading()) {
                    target = reload.getStateType().isReloadFinishing()
                            ? Mth.clamp(reload.getCountDown() / 500.0f, 0.0f, 1.0f)
                            : 1.0f;
                } else if (entity == mc.player
                        && now - reloadHintTick >= 0 && now - reloadHintTick < 5) {
                    target = 1.0f;
                }
            } catch (RuntimeException | LinkageError e) {
                target = 0.0f;
            }
        }
        float dt = now - state[1];
        if (dt < 0.0f || dt > 2.0f) dt = dt < 0.0f ? 0.0f : 2.0f;
        state[1] = now;
        float step = dt * 0.1f;
        if (state[0] < target) state[0] = Math.min(target, state[0] + step);
        else if (state[0] > target) state[0] = Math.max(target, state[0] - step);
        return state[0];
    }

    public record ComboFrame(ComboState combo, double timeMs) {}

    public static ComboFrame resolveComboFrame(LivingEntity entity, float partialTick) {
        MotionRecord record = LAST_MOTION.get(entity.getUUID());
        if (record == null || entity.level() == null) return null;
        ComboState motion = ComboStateRegistry.REGISTRY.get().getValue(record.combo());
        if (motion == null) return null;
        double rawElapsedTicks =
                (entity.level().getGameTime() - record.actionTime()) - 1 + partialTick;
        double elapsedTicks = Math.max(0.0, rawElapsedTicks);
        double speed = motion.getSpeed() > 0 ? motion.getSpeed() : 1.0;
        double durationMs = Math.abs(mods.flammpfeil.slashblade.util.TimeValueHelper
                .getMSecFromFrames(motion.getEndFrame() - motion.getStartFrame())) / speed;
        double elapsedMs = mods.flammpfeil.slashblade.util.TimeValueHelper
                .getMSecFromTicks(elapsedTicks);

        if (rawElapsedTicks < -1.0 || elapsedMs > durationMs) return null;
        double timeMs = mods.flammpfeil.slashblade.util.TimeValueHelper
                .getMSecFromFrames(motion.getStartFrame())
                + Math.min(elapsedMs, durationMs) * speed;
        return new ComboFrame(motion, timeMs);
    }

    public static float swingProgress(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return -1;
        float elapsed = (mc.level.getGameTime() - swingStartTick) + partialTick;
        if (elapsed < 0 || elapsed >= 4) return -1;
        return elapsed / 4.0f;
    }

    public static int swingStep() {
        return swingStep;
    }

    public static void setLockTarget(int targetId) {
        lockTargetId = targetId;
    }

    public static void registerAnimations() {
        if (!PLAYER_ANIMATOR_PRESENT) {
            if (!warnedNoPlayerAnimator) {
                warnedNoPlayerAnimator = true;
                LOGGER.info("playerAnimator not found: using the native "
                        + "no-playerAnimator swing path for TaCZ-Gunblade "
                        + "(blade-layer hardpoints + "
                        + "UserPoseOverrider transform, final stage only).");
            }
            return;
        }
        ModList.get().getModContainerById("slashblade").ifPresent(container -> {
            if (container instanceof net.minecraftforge.fml.javafmlmod.FMLModContainer fml) {
                fml.getEventBus().addListener(ClientMotion::onAnimationInit);
            }
        });
        ensureAnimations();
    }

    public static void ensureAnimations() {
        if (!PLAYER_ANIMATOR_PRESENT) return;
        try {
            Class<?> overrider = Class.forName(
                    "mods.flammpfeil.slashblade.compat.playerAnim.PlayerAnimationOverrider");
            Object instance = overrider.getMethod("getInstance").invoke(null);
            @SuppressWarnings("unchecked")
            java.util.Map<ResourceLocation, java.util.function.Supplier<Object>> map =
                    (java.util.Map<ResourceLocation, java.util.function.Supplier<Object>>)
                            overrider.getMethod("getAnimation").invoke(instance);
            for (GunCombos.Step step : GunCombos.FIRE_STEPS) {
                map.put(step.id(), () -> new VmdAnimation(
                        GunCombos.PLAYER_MOTION_LOC, step.startFrame(), step.endFrame(), false));
            }
        } catch (ReflectiveOperationException | LinkageError e) {

            LOGGER.warn("Failed to register gun swing animations into "
                    + "SlashBlade's animation map", e);
        }
    }

    private static void onAnimationInit(PlayerAnimationInitEvent event) {
        for (GunCombos.Step step : GunCombos.FIRE_STEPS) {
            registerAnim(event, step);
        }
    }

    private static void registerAnim(PlayerAnimationInitEvent event, GunCombos.Step step) {
        java.util.function.Supplier<Object> supplier = () -> new VmdAnimation(
                GunCombos.PLAYER_MOTION_LOC, step.startFrame(), step.endFrame(), false);
        try {
            event.getClass()
                    .getMethod("register", net.minecraft.resources.ResourceLocation.class,
                            java.util.function.Supplier.class)
                    .invoke(event, step.id(), supplier);
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Failed to register swing animation for {}", step.id(), e);
        }
    }

    private static LivingEntity lockTarget() {
        if (lockTargetId < 0) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        Entity entity = mc.level.getEntity(lockTargetId);
        return entity instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    public static void lockOnCamera(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (!mc.options.keyShift.isDown()) return;
        ItemStack gun = mc.player.getMainHandItem();
        if (!BladeSlot.isGunblade(gun) || !BladeSlot.hasBlade(gun)) return;
        LivingEntity target = lockTarget();
        if (target == null) return;

        float oldYaw = mc.player.getYRot();
        float oldPitch = mc.player.getXRot();
        float oldHeadYaw = mc.player.getYHeadRot();
        Vec3 centre = target.position().add(0, target.getBbHeight() * 0.5, 0);
        mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, centre);
        float desiredYaw = mc.player.getYRot();
        float desiredPitch = mc.player.getXRot();

        float frame = Math.max(0.0f, mc.getFrameTime());
        float yawDiff = Math.abs(Mth.wrapDegrees(desiredYaw - oldYaw));
        float factor = Math.min(1.0f, 0.125f * frame * Math.min(1.0f, yawDiff * 0.5f + 0.25f));
        float yaw = oldYaw + Mth.wrapDegrees(desiredYaw - oldYaw) * factor;
        float pitch = Mth.lerp(factor, oldPitch, desiredPitch);
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.setYHeadRot(Mth.lerp(factor, oldHeadYaw, yaw));
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
    }

    public static void renderLockCircle(
            net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        LivingEntity target = lockTarget();
        if (target == null || event.getEntity() != target) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ItemStack gun = mc.player.getMainHandItem();
        if (!BladeSlot.isGunblade(gun) || !BladeSlot.hasBlade(gun)) return;

        WavefrontObject object = BladeModelManager.getInstance().getModel(
                new ResourceLocation("slashblade", "model/util/lockon.obj"));
        if (object == null) return;
        ResourceLocation texture =
                new ResourceLocation("slashblade", "model/util/lockon.png");

        ItemStack blade = BladeSlot.getBlade(gun);
        Color colour = CapabilitySlashBlade.get(blade)
                .map(state -> state.getEffectColor())
                .orElse(Color.WHITE);
        Color tinted = new Color((colour.getRGB() & 0x00FFFFFF) | 0xA8000000, true);

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        float partial = event.getPartialTick();
        float halfHeight = target.getBbHeight() * 0.5f;
        float health = target.getMaxHealth() > 0
                ? target.getHealth() / target.getMaxHealth() : 1.0f;

        pose.pushPose();
        pose.translate(0, halfHeight, 0);

        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        Vec3 centre = target.getPosition(partial).add(0, halfHeight, 0);
        Vec3 towardCam = cam.subtract(centre).scale(0.5);
        pose.translate(towardCam.x, towardCam.y, towardCam.z);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        float scale = 0.0025f;
        pose.scale(scale, -scale, scale);

        BladeRenderState.setCol(tinted);
        BladeRenderState.renderOverridedLuminous(ItemStack.EMPTY, object,
                "lockonBase", texture, pose, buffer, 15728864);
        pose.pushPose();
        pose.translate(0, 0, (1.0f - health) * 10.0f);
        BladeRenderState.setCol(new Color(0x20000000, true));
        BladeRenderState.renderOverridedLuminousDepthWrite(ItemStack.EMPTY, object,
                "lockonHealthMask", texture, pose, buffer, 15728864);
        pose.popPose();
        BladeRenderState.setCol(tinted);
        BladeRenderState.renderOverridedLuminousDepthWrite(ItemStack.EMPTY, object,
                "lockonHealth", texture, pose, buffer, 15728864);
        pose.popPose();
    }
}
