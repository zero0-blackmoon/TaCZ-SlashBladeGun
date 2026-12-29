package zero0.taczgunblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.client.renderer.layers.LayerMainBlade;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.item.ItemStack;

public class ReloadBladeLayer
        extends LayerMainBlade<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private final LayerMainBlade<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>
            delegate;

    public ReloadBladeLayer(
            RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
            LayerMainBlade<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> delegate) {
        super(parent);
        this.delegate = delegate;
    }

    public static void applyBehindTransform(PoseStack pose, float amount) {
        float e = amount * amount * (3.0f - 2.0f * amount);
        if (e <= 0.0f) return;

        pose.translate(0.0, -0.35 * e, 0.12 * e);
        pose.mulPose(com.mojang.math.Axis.YN.rotationDegrees(120.0f * e));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        float amount = ClientMotion.reloadBehindAmount(player, partialTick);
        if (amount <= 0.0f || delegate == null) {
            if (delegate != null) {
                delegate.render(pose, buffer, light, player, limbSwing,
                        limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
            }
            return;
        }
        pose.pushPose();
        applyBehindTransform(pose, amount);
        delegate.render(pose, buffer, light, player, limbSwing,
                limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
        pose.popPose();
    }

}
