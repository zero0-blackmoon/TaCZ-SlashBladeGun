package zero0.taczgunblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.client.renderer.SlashBladeTEISR;
import mods.flammpfeil.slashblade.client.renderer.model.BladeFirstPersonRender;
import mods.flammpfeil.slashblade.client.renderer.model.BladeModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import zero0.taczgunblade.BladeSlot;

public class GunbladeRenderer extends BlockEntityWithoutLevelRenderer {
    private static EmptyBladeLayer sharedEmptyLayer;

    private SlashBladeTEISR teisr;
    private EmptyBladeLayer emptyLayer;

    public GunbladeRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    private SlashBladeTEISR teisr() {
        if (teisr == null) {
            Minecraft mc = Minecraft.getInstance();
            teisr = new SlashBladeTEISR(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        return teisr;
    }

    private EmptyBladeLayer emptyLayer(AbstractClientPlayer player) {
        if (emptyLayer == null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getEntityRenderDispatcher().getRenderer(player)
                    instanceof PlayerRenderer renderer) {
                emptyLayer = new EmptyBladeLayer(renderer);
            }
        }
        return emptyLayer;
    }

    private ItemStack displayStack(ItemStack gun) {
        ItemStack blade = BladeSlot.getBlade(gun);
        return blade.isEmpty() ? BlackMumei.displayStack() : blade;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        switch (context) {
            case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND ->
                    renderFirstPerson(stack, context, pose, buffer, light, overlay);
            case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {

            }
            default -> {
                ItemStack display = displayStack(stack);
                if (!display.isEmpty()) {
                    teisr().renderBlade(display, context, pose, buffer, light, overlay);
                }
            }
        }
    }

    private void renderFirstPerson(ItemStack gun, ItemDisplayContext context,
                                   PoseStack pose, MultiBufferSource buffer,
                                   int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (BladeSlot.hasBlade(gun)) {

            ClientMotion.resyncCombo(mc.player);

            BladeModel.user = mc.player;
            teisr().renderBlade(gun, context, pose, buffer, light, overlay);
        } else {
            EmptyBladeLayer layer = emptyLayer(mc.player);
            if (layer != null) {
                layer.renderFirstPerson(pose, buffer, light, mc.player,
                        mc.getFrameTime());
            }
        }
    }

    public static boolean renderHand(
            net.minecraftforge.client.event.RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return false;
        }
        ItemStack gun = mc.player.getMainHandItem();
        if (!BladeSlot.isGunblade(gun)) return false;
        ClientMotion.resyncCombo(mc.player);
        float reloadAmount = ClientMotion.reloadBehindAmount(
                mc.player, event.getPartialTick());
        if (BladeSlot.hasBlade(gun)) {

            BladeModel.user = mc.player;
            float e = reloadAmount * reloadAmount
                    * (3.0f - 2.0f * reloadAmount);
            mods.flammpfeil.slashblade.capability.slashblade
                    .CapabilitySlashBlade.get(gun).ifPresent(state ->
                            state.setFirstPersonOffset(
                                    new net.minecraft.world.phys.Vec3(
                                            0.20 * e, -0.55 * e, 0.35 * e)));
            try {
                BladeFirstPersonRender.getInstance().render(
                        event.getPoseStack(), event.getMultiBufferSource(),
                        event.getPackedLight());
            } finally {
                mods.flammpfeil.slashblade.capability.slashblade
                        .CapabilitySlashBlade.get(gun).ifPresent(state ->
                                state.setFirstPersonOffset(null));
            }
        } else {
            if (sharedEmptyLayer == null
                    && mc.getEntityRenderDispatcher().getRenderer(mc.player)
                            instanceof PlayerRenderer renderer) {
                sharedEmptyLayer = new EmptyBladeLayer(renderer);
            }
            if (sharedEmptyLayer != null) {
                sharedEmptyLayer.renderFirstPerson(event.getPoseStack(),
                        event.getMultiBufferSource(), event.getPackedLight(),
                        mc.player, event.getPartialTick());
            }
        }
        return true;
    }
}
