package zero0.taczgunblade.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import zero0.taczgunblade.BladeSlot;
import zero0.taczgunblade.TaCZGunblade;

import java.util.UUID;

public class BladeSlotMenu extends AbstractContainerMenu {
    private final UUID gunUuid;
    private final Player player;
    private final SimpleContainer bladeContainer = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            if (!player.level().isClientSide) {
                ItemStack gun = findGun();
                if (!gun.isEmpty()) {
                    BladeSlot.setBlade(gun, getItem(0));
                }
            }
        }
    };

    public BladeSlotMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, buf.readUUID());
    }

    public BladeSlotMenu(int containerId, Inventory inventory, UUID gunUuid) {
        super(TaCZGunblade.BLADE_SLOT_MENU.get(), containerId);
        this.player = inventory.player;
        this.gunUuid = gunUuid;

        ItemStack gun = findGun();
        if (!gun.isEmpty()) {
            bladeContainer.setItem(0, BladeSlot.getBlade(gun));
        }

        addSlot(new Slot(bladeContainer, 0, 80, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return BladeSlot.isBlade(stack);
            }
            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
    }

    private ItemStack findGun() {
        ItemStack main = player.getMainHandItem();
        if (BladeSlot.isGunblade(main) && gunUuid.equals(BladeSlot.getUuid(main))) {
            return main;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return !findGun().isEmpty();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index == 0) {
                if (!moveItemStackTo(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
            } else if (BladeSlot.isBlade(stack)) {
                if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
            } else {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            ItemStack gun = findGun();
            if (!gun.isEmpty()) {
                BladeSlot.setBlade(gun, bladeContainer.getItem(0));
            }
        }
    }
}
