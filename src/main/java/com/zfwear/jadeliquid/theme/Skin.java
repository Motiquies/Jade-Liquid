package com.zfwear.jadeliquid.theme;

import java.nio.file.Files;
import java.nio.file.Path;

import com.zfwear.jadeliquid.JadeLiquidConfig;

import net.neoforged.fml.loading.FMLPaths;

/**
 * 服务器菜单的两套皮肤色值。
 *
 * <p>色值与整合包里 motiquies-menus 的 {@code WebsiteScene.Skin} 一致；默认读
 * {@code config/motiquies-menu-theme.txt}（{@code dark} / {@code light}），和服务器菜单同步。</p>
 */
public final class Skin {
    public static final int PAPER = 0;
    public static final int HEADER = 1;
    public static final int INK = 2;
    public static final int MUTED = 3;
    public static final int CONTROL = 4;
    public static final int PALE = 5;
    public static final int SUNLIGHT = 6;
    public static final int WARM = 7;
    public static final int AQUA = 8;
    public static final int MIDDLE = 9;
    public static final int BLUE = 10;
    public static final int SELECTION = 11;
    public static final int LINE = 12;

    private static final int[] LIGHT = {
        0xFFFDFDFD, // paper
        0xFFF8FBFB, // header
        0xFF232F34, // ink
        0xFF60757A, // muted
        0xFF27575C, // control
        0xFFC8F7F7, // pale
        0xFF45E0E1, // sunlight
        0xFFFFEDC9, // warm
        0xFF2EBABC, // aqua
        0xFF24B9D2, // middle
        0xFF438CFF, // blue
        0xFFE5F5F6, // selection
        0xFFB7DFE0  // line
    };

    private static final int[] DARK = {
        0xFF0E1013, // paper
        0xFF151A1E, // header
        0xFFE9EDF0, // ink
        0xFFBCC9CE, // muted
        0xFFC3E4E7, // control
        0xFF36525E, // pale
        0xFF43C3C4, // sunlight
        0xFF667B9F, // warm
        0xFF25848B, // aqua
        0xFF277F9C, // middle
        0xFF497ABA, // blue
        0xFF253239, // selection
        0xFF40676B  // line
    };

    /** 主题文件最多每半秒读一次，避免每帧碰磁盘。 */
    private static final long CHECK_INTERVAL_NANOS = 500_000_000L;

    private static volatile boolean dark;
    private static long checkedAt;

    private Skin() {
    }

    public static boolean dark() {
        long now = System.nanoTime();
        if (now - checkedAt > CHECK_INTERVAL_NANOS) {
            checkedAt = now;
            reload();
        }
        return dark;
    }

    private static void reload() {
        try {
            SkinMode mode = JadeLiquidConfig.SKIN.get();
            if (mode == SkinMode.DARK) {
                dark = true;
                return;
            }
            if (mode == SkinMode.LIGHT) {
                dark = false;
                return;
            }
            Path file = FMLPaths.CONFIGDIR.get().resolve("motiquies-menu-theme.txt");
            dark = Files.isRegularFile(file) && "dark".equals(Files.readString(file).strip());
        } catch (Throwable ignored) {
            // 读不到就保持上一次的结果
        }
    }

    public static int color(int which) {
        return (dark() ? DARK : LIGHT)[which];
    }

    public static int withAlpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(((color >>> 24) & 0xFF) * alpha)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int mix(int a, int b, double t) {
        double k = Math.max(0.0D, Math.min(1.0D, t));
        int ar = (a >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF;
        int ab = a & 0xFF;
        int br = (b >> 16) & 0xFF;
        int bg = (b >> 8) & 0xFF;
        int bb = b & 0xFF;
        int r = (int) Math.round(ar + (br - ar) * k);
        int g = (int) Math.round(ag + (bg - ag) * k);
        int bl = (int) Math.round(ab + (bb - ab) * k);
        return (0xFF << 24) | (r << 16) | (g << 8) | bl;
    }
}
