package zero0.taczgunblade;

import mods.flammpfeil.slashblade.ability.SlayerStyleArts;
import mods.flammpfeil.slashblade.event.handler.InputCommandEvent;
import mods.flammpfeil.slashblade.util.InputCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumSet;

@Mod.EventBusSubscriber(modid = TaCZGunblade.MOD_ID)
public class ServerEvents {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void filterInput(InputCommandEvent event) {
        ServerPlayer player = event.getEntity();
        if (!BladeSlot.isGunblade(player.getMainHandItem())) {
            LockOn.clear(player);
            return;
        }
        EnumSet<InputCommand> old = event.getOld();
        EnumSet<InputCommand> current = event.getCurrent();

        boolean sneakWas = old.contains(InputCommand.SNEAK);
        boolean sneakNow = current.contains(InputCommand.SNEAK);
        if (sneakNow && !sneakWas) {
            LockOn.acquire(player);
        } else if (!sneakNow && sneakWas) {
            LockOn.clear(player);
        }

        boolean sprintWas = old.contains(InputCommand.SPRINT);
        boolean sprintNow = current.contains(InputCommand.SPRINT);
        if (sprintNow && !sprintWas && BladeSlot.hasBlade(player.getMainHandItem())) {

            SlayerStyleArts.getInstance().processInputCommands(
                    player, player.serverLevel(), EnumSet.copyOf(current));
        }

        current.remove(InputCommand.M_DOWN);
        current.remove(InputCommand.SPRINT);
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        SlashArtsTrigger.tickShadowTasks();
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        ItemStack offhand = event.player.getOffhandItem();
        if (BladeSlot.isGunblade(offhand)) {

            event.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            if (!event.player.getInventory().add(offhand)) {
                event.player.drop(offhand, false);
            }
        }
    }
}
