package zero0.taczgunblade;

import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;

public final class BladeSlot {
    public static final String LOADED_BLADE = "LoadedBlade";
    public static final String GUN_UUID = "GunbladeUuid";

    private BladeSlot() {}

    public static boolean isGunblade(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof GunbladeItem;
    }

    public static boolean isBlade(ItemStack stack) {
        if (stack.isEmpty() || stack.getCount() != 1) return false;
        return CapabilitySlashBlade.get(stack).map(s -> !s.isEmpty()).orElse(false);
    }

    public static boolean hasBlade(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        return tag != null && tag.contains(LOADED_BLADE, CompoundTag.TAG_COMPOUND);
    }

    public static ItemStack getBlade(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        if (tag == null || !tag.contains(LOADED_BLADE, CompoundTag.TAG_COMPOUND)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(tag.getCompound(LOADED_BLADE));
    }

    public static void setBlade(ItemStack gun, ItemStack blade) {
        if (blade.isEmpty()) {
            CompoundTag tag = gun.getTag();
            if (tag != null) tag.remove(LOADED_BLADE);
            mirrorEnchantments(gun, ItemStack.EMPTY);
            return;
        }
        ItemStack copy = blade.copy();
        copy.setCount(1);
        CapabilitySlashBlade.get(copy).ifPresent(state ->
                copy.getOrCreateTag().put("bladeState", state.serializeNBT()));
        gun.getOrCreateTag().put(LOADED_BLADE, copy.save(new CompoundTag()));
        mirrorEnchantments(gun, copy);
    }

    public static void writeBack(ItemStack gun, ItemStack blade, ISlashBladeState state) {
        blade.getOrCreateTag().put("bladeState", state.serializeNBT());
        gun.getOrCreateTag().put(LOADED_BLADE, blade.save(new CompoundTag()));
        mirrorEnchantments(gun, blade);
    }

    public static void mirrorEnchantments(ItemStack gun, ItemStack blade) {
        Map<Enchantment, Integer> ench = blade.isEmpty()
                ? Map.of() : EnchantmentHelper.getEnchantments(blade);
        ListTag list = new ListTag();
        for (Enchantment e : new Enchantment[]{Enchantments.THORNS, Enchantments.SOUL_SPEED}) {
            int lvl = ench.getOrDefault(e, 0);
            if (lvl > 0) {
                CompoundTag entry = new CompoundTag();
                entry.putString("id", String.valueOf(
                        net.minecraftforge.registries.ForgeRegistries.ENCHANTMENTS.getKey(e)));
                entry.putShort("lvl", (short) lvl);
                list.add(entry);
            }
        }
        if (list.isEmpty()) {
            CompoundTag tag = gun.getTag();
            if (tag != null) tag.remove("Enchantments");
        } else {
            gun.getOrCreateTag().put("Enchantments", list);
        }
    }

    public static ItemStack blackMumeiStack() {
        net.minecraft.world.item.Item mumei =
                net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                        new net.minecraft.resources.ResourceLocation("slashblade", "slashblade"));
        if (mumei == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(mumei);
        CapabilitySlashBlade.get(stack).ifPresent(state -> {
            state.setTexture(new net.minecraft.resources.ResourceLocation(
                    TaCZGunblade.MOD_ID, "black_mumei"));
            state.setNonEmpty();
            stack.getOrCreateTag().put("bladeState", state.serializeNBT());
        });
        return stack;
    }

    public static UUID ensureUuid(ItemStack gun) {
        CompoundTag tag = gun.getOrCreateTag();
        if (!tag.hasUUID(GUN_UUID)) {
            tag.putUUID(GUN_UUID, UUID.randomUUID());
        }
        return tag.getUUID(GUN_UUID);
    }

    @Nullable
    public static UUID getUuid(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        return tag != null && tag.hasUUID(GUN_UUID) ? tag.getUUID(GUN_UUID) : null;
    }
}
