package zero0.taczgunblade.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import zero0.taczgunblade.client.ClientMotion;

import java.util.function.Supplier;

public class LockOnPacket {
    private final int targetId;

    public LockOnPacket(int targetId) {
        this.targetId = targetId;
    }

    public LockOnPacket(FriendlyByteBuf buf) {
        this.targetId = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(targetId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientMotion.setLockTarget(targetId)));
        ctx.get().setPacketHandled(true);
    }
}
