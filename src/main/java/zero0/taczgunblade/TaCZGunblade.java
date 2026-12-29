package zero0.taczgunblade;

import com.tacz.guns.api.item.gun.GunItemManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;
import zero0.taczgunblade.entity.BladeProjectileEntity;
import zero0.taczgunblade.menu.BladeSlotMenu;
import zero0.taczgunblade.network.LockOnPacket;
import zero0.taczgunblade.network.OpenBladeSlotPacket;

@Mod(TaCZGunblade.MOD_ID)
public class TaCZGunblade {
    public static final String MOD_ID = "taczgunblade";
    public static final String GUN_ITEM_TYPE = "taczgunblade:gunblade";

    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);

    public static final RegistryObject<EntityType<BladeProjectileEntity>> BLADE_PROJECTILE =
            ENTITIES.register("blade_projectile", () ->
                    EntityType.Builder.<BladeProjectileEntity>of(BladeProjectileEntity::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build("blade_projectile"));

    public static final RegistryObject<GunbladeItem> GUNBLADE =
            ITEMS.register("gunblade", GunbladeItem::new);
    public static final RegistryObject<MenuType<BladeSlotMenu>> BLADE_SLOT_MENU =
            MENUS.register("blade_slot", () -> IForgeMenuType.create(
                    new net.minecraftforge.network.IContainerFactory<BladeSlotMenu>() {
                        @Override
                        public BladeSlotMenu create(int id, net.minecraft.world.entity.player.Inventory inv,
                                                    net.minecraft.network.FriendlyByteBuf buf) {
                            return new BladeSlotMenu(id, inv, buf);
                        }
                        @Override
                        public BladeSlotMenu create(int id, net.minecraft.world.entity.player.Inventory inv) {
                            return new BladeSlotMenu(id, inv, new java.util.UUID(0L, 0L));
                        }
                    }));

    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MOD_ID, "network"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public TaCZGunblade() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        MENUS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(TaCZGunblade::onRegister);
        CHANNEL.registerMessage(0, OpenBladeSlotPacket.class,
                OpenBladeSlotPacket::encode, OpenBladeSlotPacket::new, OpenBladeSlotPacket::handle);
        CHANNEL.registerMessage(1, LockOnPacket.class,
                LockOnPacket::encode, LockOnPacket::new, LockOnPacket::handle);
        GunCombos.register(modBus);
        SlashArtsTrigger.register();
    }

    private static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.ITEM)) {
            GunItemManager.registerGunItem(GUN_ITEM_TYPE, GUNBLADE);
        }
    }
}
