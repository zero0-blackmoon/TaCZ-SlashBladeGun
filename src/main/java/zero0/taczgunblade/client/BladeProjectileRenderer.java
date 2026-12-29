package zero0.taczgunblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.client.renderer.SlashBladeTEISR;
import mods.flammpfeil.slashblade.client.renderer.model.BladeModelManager;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import mods.flammpfeil.slashblade.item.SwordType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import zero0.taczgunblade.entity.BladeProjectileEntity;

public class BladeProjectileRenderer extends EntityRenderer<BladeProjectileEntity> {
    private SlashBladeTEISR teisr;

    public BladeProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BladeProjectileEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {

        if (entity.tickCount <= 1 && !entity.isStuck()) return;
        ItemStack display = entity.getDisplayStack();
        if (display.isEmpty()) return;
        if (teisr == null) {
            Minecraft mc = Minecraft.getInstance();
            teisr = new SlashBladeTEISR(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        ResourceLocation model = CapabilitySlashBlade.get(display)
                .filter(state -> !state.isEmpty())
                .map(state -> state.getModel().orElseGet(() -> teisr.stackDefaultModel(display)))
                .orElseGet(() -> teisr.stackDefaultModel(display));
        ResourceLocation texture = CapabilitySlashBlade.get(display)
                .filter(state -> !state.isEmpty())
                .map(state -> state.getTexture().orElseGet(() -> teisr.stackDefaultTexture(display)))
                .orElseGet(() -> teisr.stackDefaultTexture(display));
        if (BlackMumei.TEXTURE.equals(texture)) {

            BlackMumei.displayStack();
        }
        WavefrontObject object = BladeModelManager.getInstance().getModel(model);
        String group = SwordType.from(display).contains(SwordType.BROKEN)
                ? "blade_damaged" : "blade";

        pose.pushPose();

        pose.mulPose(Axis.YP.rotationDegrees(90.0f - yaw));
        pose.mulPose(Axis.ZP.rotationDegrees(entity.getXRot()));

        pose.translate(-0.38, 0.0, 0.0);
        pose.scale(3.0f, 3.0f, 3.0f);
        pose.scale(0.003125f, 0.003125f, 0.003125f);
        pose.translate(130.0f, 0.0f, 0.0f);
        BladeRenderState.renderOverrided(display, object, group, texture, pose, buffer, light);
        BladeRenderState.renderOverridedLuminous(display, object, group + "_luminous",
                texture, pose, buffer, light);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BladeProjectileEntity entity) {
        return new ResourceLocation("minecraft", "textures/misc/white.png");
    }
}
