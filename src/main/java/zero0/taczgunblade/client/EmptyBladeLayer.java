package zero0.taczgunblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.client.renderer.layers.LayerMainBlade;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import mods.flammpfeil.slashblade.util.TimeValueHelper;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.item.ItemStack;
import zero0.taczgunblade.BladeSlot;

public class EmptyBladeLayer
        extends LayerMainBlade<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public EmptyBladeLayer(
            RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    public void renderFirstPerson(PoseStack pose, MultiBufferSource buffer,
                                  int light, AbstractClientPlayer player,
                                  float partialTick) {
        ItemStack display = BlackMumei.displayStack();
        if (display.isEmpty()) return;
        ISlashBladeState state = CapabilitySlashBlade.get(display).orElse(null);
        if (state == null) return;

        ClientMotion.MotionRecord last = ClientMotion.lastMotion(player.getUUID());
        if (last != null
                && ClientMotion.resolveComboFrame(player, partialTick) != null) {
            state.setComboSeq(last.combo());
            state.setLastActionTime(last.actionTime());
        } else {
            state.setComboSeq(ComboStateRegistry.NONE.getId());
            state.setLastActionTime(player.level() != null
                    ? player.level().getGameTime() : 0L);
        }

        float amount = ClientMotion.reloadBehindAmount(player, partialTick);
        float e = amount * amount * (3.0f - 2.0f * amount);
        state.setFirstPersonOffset(new net.minecraft.world.phys.Vec3(
                0.20 * e, -0.55 * e, 0.35 * e));

        ItemStack gun = player.getMainHandItem();
        int selected = player.getInventory().selected;
        try {
            player.getInventory().setItem(selected, display);
            mods.flammpfeil.slashblade.client.renderer.model.BladeModel.user =
                    player;
            mods.flammpfeil.slashblade.client.renderer.model
                    .BladeFirstPersonRender.getInstance()
                    .render(pose, buffer, light);
        } finally {
            player.getInventory().setItem(selected, gun);
            state.setFirstPersonOffset(net.minecraft.world.phys.Vec3.ZERO);
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack gun = player.getMainHandItem();
        if (!BladeSlot.isGunblade(gun) || BladeSlot.hasBlade(gun)) return;
        float amount = ClientMotion.reloadBehindAmount(player, partialTick);
        if (amount <= 0.0f) {
            renderEmpty(pose, buffer, light, player, partialTick);
            return;
        }
        pose.pushPose();
        ReloadBladeLayer.applyBehindTransform(pose, amount);
        renderEmpty(pose, buffer, light, player, partialTick);
        pose.popPose();
    }

    private void renderEmpty(PoseStack pose, MultiBufferSource buffer, int light,
                             AbstractClientPlayer player, float partialTick) {
        ItemStack display = BlackMumei.displayStack();
        if (display.isEmpty()) return;
        ISlashBladeState state = CapabilitySlashBlade.get(display).orElse(null);
        if (state == null) return;

        ComboState combo = ComboStateRegistry.STANDBY.get();
        double timeMs = TimeValueHelper.getMSecFromFrames(combo.getStartFrame());
        ClientMotion.ComboFrame frame =
                ClientMotion.resolveComboFrame(player, partialTick);
        if (frame != null) {
            combo = frame.combo();
            timeMs = frame.timeMs();
        }

        renderMainBlade(pose, buffer, light, player, partialTick,
                display, state, combo, timeMs);
    }
}
