package zero0.taczgunblade;

import mods.flammpfeil.slashblade.event.BladeMotionEvent;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

public final class GunCombos {
    private GunCombos() {}

    public static final ResourceLocation BLADE_MOTION_LOC =
            new ResourceLocation("slashblade", "combostate/motion.vmd");

    public static final ResourceLocation PLAYER_MOTION_LOC =
            new ResourceLocation("slashblade", "model/pa/player_motion.vmd");

    public static final ResourceLocation MOTION_LOC = PLAYER_MOTION_LOC;

    public static final int MOTION_TICKS = 10;

    public static final int MOTION_RESTART_INTERVAL = 8;

    public record Step(String name, int startFrame, int endFrame) {
        public ResourceLocation id() {
            return new ResourceLocation(TaCZGunblade.MOD_ID, name);
        }

        public double sliceTicks() {
            return (endFrame - startFrame) * 2.0 / 3.0;
        }

        public float speed() {
            return (float) (sliceTicks() / MOTION_TICKS);
        }
    }

    public static final List<Step> FIRE_STEPS = List.of(
            new Step("gun_combo_a1", 1, 41),
            new Step("gun_combo_a2", 100, 151),
            new Step("gun_combo_a3", 200, 306),
            new Step("gun_combo_a4", 500, 608),
            new Step("gun_combo_b1", 700, 787));

    public static final Step SHEATHE = new Step("gun_sheathe", 10, 41);
    public static final Step DRAW = new Step("gun_draw", 1, 41);

    private static final DeferredRegister<ComboState> COMBOS =
            DeferredRegister.create(ComboState.REGISTRY_KEY, TaCZGunblade.MOD_ID);

    static {
        for (Step step : FIRE_STEPS) {
            register(step, step.speed());
        }
        register(SHEATHE, 2.0f);
        register(DRAW, 2.2f);
    }

    private static RegistryObject<ComboState> register(Step step, float speed) {
        return COMBOS.register(step.name(), () -> ComboState.Builder.newInstance()
                .startAndEnd(step.startFrame(), step.endFrame())
                .speed(speed)
                .motionLoc(BLADE_MOTION_LOC)
                .build());
    }

    public static void register(IEventBus modBus) {
        COMBOS.register(modBus);
    }

    public static void postMotion(LivingEntity entity, ResourceLocation combo) {
        MinecraftForge.EVENT_BUS.post(
                new BladeMotionEvent(entity, combo, entity.level().getGameTime()));
    }
}
