package zero0.taczgunblade.client;

import com.mojang.blaze3d.platform.NativeImage;
import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import zero0.taczgunblade.TaCZGunblade;

import java.io.InputStream;
import java.util.Optional;

public final class BlackMumei {
    private BlackMumei() {}

    public static final ResourceLocation TEXTURE =
            new ResourceLocation(TaCZGunblade.MOD_ID, "black_mumei");
    private static final ResourceLocation SOURCE =
            new ResourceLocation("slashblade", "model/blade.png");

    private static boolean registered;
    private static ItemStack cachedStack;

    public static ItemStack displayStack() {
        ensureTexture();
        if (cachedStack == null) {
            Item mumei = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation("slashblade", "slashblade"));
            cachedStack = mumei != null ? new ItemStack(mumei) : ItemStack.EMPTY;
            if (!cachedStack.isEmpty()) {
                CapabilitySlashBlade.get(cachedStack).ifPresent(state -> {
                    state.setTexture(TEXTURE);
                    state.setNonEmpty();
                });
            }
        }
        return cachedStack;
    }

    private static void ensureTexture() {
        if (registered) return;
        registered = true;
        Minecraft mc = Minecraft.getInstance();
        try {
            Optional<Resource> resource = mc.getResourceManager().getResource(SOURCE);
            if (resource.isEmpty()) return;
            NativeImage image;
            try (InputStream in = resource.get().open()) {
                image = NativeImage.read(in);
            }
            recolor(image);
            mc.getTextureManager().register(TEXTURE, new DynamicTexture(image));
        } catch (Exception e) {

        }
    }

    private static void recolor(NativeImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        int[][] px = new int[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                px[y][x] = image.getPixelRGBA(x, y);
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = px[y][x];
                int a = (p >>> 24) & 0xFF;
                int b = (p >>> 16) & 0xFF;
                int g = (p >>> 8) & 0xFF;
                int r = p & 0xFF;
                double lum = 0.299 * r + 0.587 * g + 0.114 * b;

                double black = clamp(lum * 0.10);
                double outR = black, outG = black, outB = black;

                if (Math.abs(r - g) < 12 && Math.abs(g - b) < 12 && r > 55) {
                    double t = clamp01((r - 55) / 120.0);
                    double val = 8 + Math.pow(t, 1.15) * 88;
                    outR = val * 0.92;
                    outG = val * 0.96;
                    outB = val * 1.10;
                }

                if (r > 180 && g > 80 && b < 140) {
                    double scale = clampRange(lum / 170.0, 0.4, 1.2);
                    outR = 212 * scale;
                    outG = 175 * scale;
                    outB = 55 * scale;
                }

                if (x <= 20 && y <= 31) {
                    if (lum > 45) {
                        double scale = clampRange(lum / 170.0, 0.85, 1.15);
                        outR = 210 * scale;
                        outG = 32 * scale;
                        outB = 32 * scale;
                    } else {
                        outR = r;
                        outG = g;
                        outB = b;
                    }
                }

                if (b > 150 && g > 150 && r < 120) {
                    outR = 212;
                    outG = 175;
                    outB = 55;
                }

                image.setPixelRGBA(x, y, pack(a, outR, outG, outB));
            }
        }

        for (int y = 30; y <= 31 && y < h; y++) {
            for (int x = 9; x <= 12 && x < w; x++) {
                image.setPixelRGBA(x, y, pack(255, 36, 11, 2));
            }
        }
    }

    private static int pack(int a, double r, double g, double b) {
        return (a << 24)
                | ((int) clamp(b) << 16)
                | ((int) clamp(g) << 8)
                | (int) clamp(r);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(255, v));
    }

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double clampRange(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
