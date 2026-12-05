package com.example.spearswap;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class SpearSwapConfig {
    public static final int MIN_INTERVAL = 1;
    public static final int MAX_INTERVAL = 40;

    /** Пауза между выпадами в тиках (20 тиков = 1 сек). Меньше = быстрее. */
    public static int lungeIntervalTicks = 10;
    /** Вернуть прошлый слот при отпускании клавиши. */
    public static boolean swapBackOnRelease = true;

    /** Подсвечивать копьё белым, пока работает режим. */
    public static boolean whiteSpear = true;
    /** Очень быстрый свап: копьё берётся в руку только на выпад и сразу убирается обратно. */
    public static boolean quickSwap = true;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("spearswap.properties");
    }

    public static void load() {
        Path p = path();
        if (!Files.exists(p)) {
            save();
            return;
        }
        try (InputStream in = Files.newInputStream(p)) {
            Properties props = new Properties();
            props.load(in);
            lungeIntervalTicks = clamp(Integer.parseInt(
                    props.getProperty("lungeIntervalTicks", "10").trim()));
            swapBackOnRelease = Boolean.parseBoolean(
                    props.getProperty("swapBackOnRelease", "true").trim());
            whiteSpear = Boolean.parseBoolean(
                    props.getProperty("whiteSpear", "true").trim());
            quickSwap = Boolean.parseBoolean(
                    props.getProperty("quickSwap", "true").trim());
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        Properties props = new Properties();
        props.setProperty("lungeIntervalTicks", String.valueOf(lungeIntervalTicks));
        props.setProperty("swapBackOnRelease", String.valueOf(swapBackOnRelease));
        props.setProperty("whiteSpear", String.valueOf(whiteSpear));
        props.setProperty("quickSwap", String.valueOf(quickSwap));
        try (OutputStream out = Files.newOutputStream(path())) {
            props.store(out, "Spear Swap. lungeIntervalTicks: 1..40 (lower = faster)");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static int clamp(int v) {
        return Math.max(MIN_INTERVAL, Math.min(MAX_INTERVAL, v));
    }
}
