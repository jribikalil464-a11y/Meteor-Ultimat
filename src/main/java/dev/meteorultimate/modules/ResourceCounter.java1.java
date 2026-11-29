package dev.meteorultimate.modules;

import dev.meteorultimate.MeteorUltimate;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Counts only user-selected item types in the player's local inventory. */
public class ResourceCounter extends Module {
    private static final int RECOUNT_INTERVAL_TICKS = 10;
    private static final int MAX_BREAKDOWN_ENTRIES = 4;

    private final SettingGroup sg = settings.getDefaultGroup();
    private final Setting<List<Item>> trackedItems = sg.add(new ItemListSetting.Builder()
        .name("tracked-items").description("Items to count in your inventory. Select them explicitly.")
        .defaultValue().build());
    private final Setting<Boolean> showBreakdown = sg.add(new BoolSetting.Builder()
        .name("show-breakdown")
        .description("Show each tracked item with its own count instead of one total.")
        .defaultValue(false).build());
    private final Setting<Boolean> showChange = sg.add(new BoolSetting.Builder()
        .name("show-session-change")
        .description("Show how many items were gained or lost since the module was enabled.")
        .defaultValue(false).build());
    private final Setting<Boolean> includeOffhand = sg.add(new BoolSetting.Builder()
        .name("include-offhand")
        .description("Also count the item in your offhand.")
        .defaultValue(false).build());

    private final Map<Item, Integer> counts = new LinkedHashMap<>();
    private int total;
    private int baseline = -1;
    private int lastTrackedSize = -1;
    private int timer;
    private String infoText = "Counting";

    public ResourceCounter() {
        super(MeteorUltimate.CATEGORY, "resource-counter", "Counts selected resources in the local player inventory.");
    }

    @Override
    public void onActivate() {
        baseline = -1;
        lastTrackedSize = -1;
        timer = RECOUNT_INTERVAL_TICKS; // force a count on the first tick
        infoText = "Counting";
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) {
            infoText = "No player";
            return;
        }
        if (++timer < RECOUNT_INTERVAL_TICKS) return;
        timer = 0;
        recount();
    }

    @Override
    public String getInfoString() {
        return infoText;
    }

    private void recount() {
        List<Item> tracked = trackedItems.get();
        if (tracked.isEmpty()) {
            infoText = "Select items";
            baseline = -1;
            lastTrackedSize = -1;
            return;
        }

        counts.clear();
        total = 0;
        for (int slot = 0; slot < 36; slot++) countStack(mc.player.getInventory().getStack(slot), tracked);
        if (includeOffhand.get()) countStack(mc.player.getOffHandStack(), tracked);

        // Start a fresh baseline when counting begins or the tracked list changes size.
        if (baseline < 0 || lastTrackedSize != tracked.size()) {
            baseline = total;
            lastTrackedSize = tracked.size();
        }

        StringBuilder text = new StringBuilder();
        if (showBreakdown.get()) {
            if (counts.isEmpty()) {
                text.append('0');
            } else {
                int shown = 0;
                for (Map.Entry<Item, Integer> entry : counts.entrySet()) {
                    if (shown == MAX_BREAKDOWN_ENTRIES) break;
                    if (shown > 0) text.append(", ");
                    text.append(entry.getKey().getName().getString()).append(' ').append(entry.getValue());
                    shown++;
                }
                if (counts.size() > shown) text.append(", +").append(counts.size() - shown).append(" more");
            }
        } else {
            text.append(total).append(" tracked");
        }

        if (showChange.get()) {
            int delta = total - baseline;
            text.append(" (").append(delta >= 0 ? "+" : "").append(delta).append(')');
        }

        infoText = text.toString();
    }

    private void countStack(ItemStack stack, List<Item> tracked) {
        if (stack.isEmpty() || !tracked.contains(stack.getItem())) return;
        counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
        total += stack.getCount();
    }
}
