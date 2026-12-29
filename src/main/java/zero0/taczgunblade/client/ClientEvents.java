package zero0.taczgunblade.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.api.event.common.GunFinishReloadEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import zero0.taczgunblade.BladeSlot;
import zero0.taczgunblade.TaCZGunblade;
import zero0.taczgunblade.network.OpenBladeSlotPacket;

@Mod.EventBusSubscriber(modid = TaCZGunblade.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientEvents {
    public static final KeyMapping OPEN_BLADE_SLOT = new KeyMapping(
            "key.taczgunblade.open_blade_slot",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories.taczgunblade");

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_BLADE_SLOT);
    }

    @SubscribeEvent
    public static void registerRenderers(
            net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TaCZGunblade.BLADE_PROJECTILE.get(), BladeProjectileRenderer::new);
    }

    @SubscribeEvent
    public static void addLayers(
            net.minecraftforge.client.event.EntityRenderersEvent.AddLayers event) {

        for (String skin : new String[]{"default", "slim"}) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer =
                    event.getSkin(skin);
            if (renderer == null) continue;
            try {

                java.lang.reflect.Method addLayer = null;
                for (String name : new String[]{"addLayer", "m_115326_"}) {
                    try {
                        addLayer = net.minecraft.client.renderer.entity.LivingEntityRenderer.class
                                .getDeclaredMethod(name,
                                        net.minecraft.client.renderer.entity.layers.RenderLayer.class);
                        break;
                    } catch (NoSuchMethodException ignored) {
                    }
                }
                if (addLayer != null) {
                    addLayer.setAccessible(true);
                    addLayer.invoke(renderer, new EmptyBladeLayer(renderer));
                }
            } catch (ReflectiveOperationException e) {

            }
        }
    }

    @SubscribeEvent
    public static void clientSetup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {

        com.tacz.guns.api.client.other.ThirdPersonManager.register(
                "taczgunblade_none",
                new com.tacz.guns.api.client.other.IThirdPersonAnimation() {
                    @Override
                    public void animateGunHold(net.minecraft.world.entity.LivingEntity entity,
                                               net.minecraft.client.model.geom.ModelPart rightArm,
                                               net.minecraft.client.model.geom.ModelPart leftArm,
                                               net.minecraft.client.model.geom.ModelPart head,
                                               net.minecraft.client.model.geom.ModelPart body) {
                    }

                    @Override
                    public void animateGunAim(net.minecraft.world.entity.LivingEntity entity,
                                              net.minecraft.client.model.geom.ModelPart rightArm,
                                              net.minecraft.client.model.geom.ModelPart leftArm,
                                              net.minecraft.client.model.geom.ModelPart head,
                                              net.minecraft.client.model.geom.ModelPart body,
                                              float aimingProgress) {
                    }
                });
        ClientMotion.registerAnimations();
        event.enqueueWork(() ->
                net.minecraft.client.gui.screens.MenuScreens.register(
                        TaCZGunblade.BLADE_SLOT_MENU.get(), BladeSlotScreen::new));
    }

    @Mod.EventBusSubscriber(modid = TaCZGunblade.MOD_ID, value = Dist.CLIENT)
    public static class ForgeEvents {
        @SubscribeEvent
        public static void clientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            while (OPEN_BLADE_SLOT.consumeClick()) {
                if (mc.player != null && mc.screen == null
                        && BladeSlot.isGunblade(mc.player.getMainHandItem())) {
                    TaCZGunblade.CHANNEL.sendToServer(new OpenBladeSlotPacket());
                }
            }
        }

        @SubscribeEvent
        public static void onGunFire(GunFirePostEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.getLogicalSide() != LogicalSide.CLIENT) return;
            if (mc.player != null && event.getShooter() == mc.player
                    && BladeSlot.isGunblade(event.getGunItemStack())) {
                ClientMotion.onShoot();
            }
        }

        @SubscribeEvent
        public static void onGunReload(GunReloadEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.getLogicalSide() != LogicalSide.CLIENT) return;
            if (mc.player != null && event.getEntity() == mc.player
                    && BladeSlot.isGunblade(event.getGunItemStack())) {
                ClientMotion.onReloadStart();
            }
        }

        @SubscribeEvent
        public static void onGunFinishReload(GunFinishReloadEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.getLogicalSide() != LogicalSide.CLIENT) return;
            if (mc.player != null && event.getEntity() == mc.player
                    && BladeSlot.isGunblade(event.getGunItemStack())) {
                ClientMotion.onReloadFinish();
            }
        }

        @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
        public static void onBladeMotion(
                mods.flammpfeil.slashblade.event.BladeMotionEvent event) {
            ClientMotion.onBladeMotion(event);
        }

        @SubscribeEvent
        public static void renderBodyRotation(
                net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
            ClientMotion.renderBodyRotation(event);
        }

        @SubscribeEvent
        public static void renderLockCircle(
                net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
            ClientMotion.renderLockCircle(event);
        }

        @SubscribeEvent
        public static void lockOnCamera(TickEvent.RenderTickEvent event) {
            ClientMotion.lockOnCamera(event);
        }

        @SubscribeEvent
        public static void tooltipDamage(
                net.minecraftforge.client.event.RenderTooltipEvent.GatherComponents event) {
            net.minecraft.world.item.ItemStack gun = event.getItemStack();
            if (!BladeSlot.isGunblade(gun)) return;
            com.tacz.guns.api.item.IGun iGun =
                    com.tacz.guns.api.item.IGun.getIGunOrNull(gun);
            if (iGun == null) return;
            net.minecraft.world.item.ItemStack blade = BladeSlot.getBlade(gun);
            double attack = blade.isEmpty()
                    ? 1.0 : zero0.taczgunblade.BladeDamage.weaponAttack(blade);
            double multiplier =
                    com.tacz.guns.config.sync.SyncConfig.DAMAGE_BASE_MULTIPLIER.get();
            float value = (float) (multiplier > 0 ? attack / multiplier : attack);
            com.tacz.guns.api.TimelessAPI.getCommonGunIndex(iGun.getGunId(gun))
                    .ifPresent(index -> {
                        try {
                            java.lang.reflect.Field field = index.getGunData()
                                    .getBulletData().getClass()
                                    .getDeclaredField("damageAmount");
                            field.setAccessible(true);
                            field.setFloat(index.getGunData().getBulletData(), value);
                        } catch (ReflectiveOperationException ignored) {

                        }
                    });
        }

        @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
        public static void renderHand(
                net.minecraftforge.client.event.RenderHandEvent event) {
            if (GunbladeRenderer.renderHand(event)) {
                event.setCanceled(true);
            }
        }
    }
}
