package dev.meteorultimate.modules;

import dev.meteorultimate.MeteorUltimate;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lightweight system-level monitor: FPS, memory and how many Meteor Ultimate modules are active.
 * It warns when FPS stays low while other Ultimate modules are running. It does not profile
 * individual modules; it only tells you when it is worth turning some of them off.
 */
public class PerformanceMonitor extends Module {
    private static final double BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0;

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> lowFps = sg.add(new IntSetting.Builder()
        .name("low-fps-threshold")
        .description("Warn when FPS stays below this value while other Meteor Ultimate modules are active.")
        .defaultValue(30).range(5, 240).sliderRange(10, 120).build());

    private final Setting<Integer> sampleSeconds = sg.add(new IntSetting.Builder()
        .name("sample-seconds")
        .description("How many seconds FPS must stay low before a warning is shown.")
        .defaultValue(5).range(2, 60).sliderRange(2, 30).build());

    private final Setting<Integer> warningCooldown = sg.add(new IntSetting.Builder()
        .name("warning-cooldown-seconds")
        .description("Minimum seconds between two low-FPS warnings.")
        .defaultValue(60).range(10, 600).sliderRange(10, 300).build());

    private final Setting<Boolean> showMemory = sg.add(new BoolSetting.Builder()
        .name("show-memory")
        .description("Include used and maximum memory in the module list text.")
        .defaultValue(true).build());

    private int tickCounter;
    private int lowSeconds;
    private int cooldownSeconds;
    private String infoText = "Measuring";

    public PerformanceMonitor() {
        super(MeteorUltimate.CATEGORY, "performance-monitor",
            "Shows FPS and memory and warns when FPS stays low while other Meteor Ultimate modules are active.");
    }

    @Override
    public void onActivate() {
        tickCounter = 0;
        lowSeconds = 0;
        cooldownSeconds = 0;
        infoText = "Measuring";
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;

        // Sample once per second (20 ticks) so the monitor itself stays almost free.
        if (++tickCounter < 20) return;
        tickCounter = 0;

        List<String> activeNames = activeUltimateModules();
        int fps = mc.getCurrentFps();

        StringBuilder text = new StringBuilder();
        text.append("FPS ").append(fps).append(" | ").append(activeNames.size()).append(" active");
        if (showMemory.get()) {
            Runtime runtime = Runtime.getRuntime();
            double used = (runtime.totalMemory() - runtime.freeMemory()) / BYTES_PER_GB;
            double max = runtime.maxMemory() / BYTES_PER_GB;
            text.append(" | ").append(String.format(Locale.ROOT, "%.1f/%.1f GB", used, max));
        }
        infoText = text.toString();

        if (cooldownSeconds > 0) cooldownSeconds--;

        if (fps < lowFps.get() && !activeNames.isEmpty()) lowSeconds++;
        else lowSeconds = 0;

        if (lowSeconds >= sampleSeconds.get() && cooldownSeconds == 0) {
            warning("%s", "FPS has been below " + lowFps.get() + " for " + lowSeconds
                + " seconds. Active Meteor Ultimate modules: " + String.join(", ", activeNames)
                + ". Consider turning some of them off.");
            cooldownSeconds = warningCooldown.get();
            lowSeconds = 0;
        }
    }

    @Override
    public String getInfoString() {
        return infoText;
    }

    private List<String> activeUltimateModules() {
        List<String> names = new ArrayList<>();
        for (Module module : Modules.get().getAll()) {
            if (module != this && module.category == MeteorUltimate.CATEGORY && module.isActive()) names.add(module.name);
        }
        return names;
    }
}
