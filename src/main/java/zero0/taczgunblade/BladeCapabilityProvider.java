package zero0.taczgunblade;

import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class BladeCapabilityProvider implements ICapabilitySerializable<CompoundTag> {
    private final ItemStack gun;
    private final DerivedBladeState state;
    private final LazyOptional<ISlashBladeState> optional;

    public BladeCapabilityProvider(ItemStack gun) {
        this.gun = gun;
        this.state = new DerivedBladeState(gun);
        this.optional = LazyOptional.of(() -> state);
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (cap == CapabilitySlashBlade.BLADESTATE && BladeSlot.hasBlade(gun)) {
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {

        return new CompoundTag();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
    }
}
