package zero0.taczgunblade.network;

import com.tacz.guns.api.entity.IGunOperator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import zero0.taczgunblade.BladeSlot;
import zero0.taczgunblade.menu.BladeSlotMenu;

import java.util.UUID;
import java.util.function.Supplier;

public class OpenBladeSlotPacket {
    public OpenBladeSlotPacket() {}
    public OpenBladeSlotPacket(FriendlyByteBuf buf) {}
    public void encode(FriendlyByteBuf buf) {}

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            ItemStack gun = player.getMainHandItem();
            if (!BladeSlot.isGunblade(gun)) return;

            IGunOperator.fromLivingEntity(player).cancelReload();
            player.stopUsingItem();
            UUID uuid = BladeSlot.ensureUuid(gun);
            NetworkHooks.openScreen(player,
                    new SimpleMenuProvider(
                            (id, inv, p) -> new BladeSlotMenu(id, inv, uuid),
                            Component.translatable("gui.taczgunblade.blade_slot")),
                    buf -> buf.writeUUID(uuid));
        });
        ctx.get().setPacketHandled(true);
    }
}
