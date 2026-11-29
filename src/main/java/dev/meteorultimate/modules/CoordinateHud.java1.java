package dev.meteorultimate.modules;

import dev.meteorultimate.MeteorUltimate;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;

/** Compact coordinates and dimension readout in Meteor's module list. */
public class CoordinateHud extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();
    private final Setting<Boolean> showY = sg.add(new BoolSetting.Builder()
        .name("show-y").description("Include the vertical coordinate.").defaultValue(true).build());
    private final Setting<Boolean> showDimension = sg.add(new BoolSetting.Builder()
        .name("show-dimension").description("Include the current dimension name.").defaultValue(true).build());
    private final Setting<Boolean> showConversion = sg.add(new BoolSetting.Builder()
        .name("show-dimension-conversion")
        .description("In the Overworld show the matching Nether X/Z (divided by 8); in the Nether show the Overworld X/Z (multiplied by 8).")
        .defaultValue(false).build());
    private final Setting<Boolean> showDirection = sg.add(new BoolSetting.Builder()
        .name("show-direction")
        .description("Include the direction you are facing as N, E, S or W.")
        .defaultValue(false).build());

    public CoordinateHud() {
        super(MeteorUltimate.CATEGORY, "coordinate-hud", "Shows current coordinates and dimension in the module list.");
    }

    @Override public String getInfoString() {
        if (mc.player == null || mc.world == null) return "No world";

        int x = mc.player.getBlockX();
        int y = mc.player.getBlockY();
        int z = mc.player.getBlockZ();

        StringBuilder text = new StringBuilder();
        if (showY.get()) text.append(x).append(' ').append(y).append(' ').append(z);
        else text.append(x).append(' ').append(z);

        String dimension = mc.world.getRegistryKey().getValue().getPath();
        if (showDimension.get()) text.append(" | ").append(dimension);

        if (showConversion.get()) {
            if (dimension.equals("overworld")) {
                text.append(" | nether ").append(Math.floorDiv(x, 8)).append(' ').append(Math.floorDiv(z, 8));
            } else if (dimension.equals("the_nether")) {
                text.append(" | overworld ").append(x * 8).append(' ').append(z * 8);
            }
        }

        if (showDirection.get()) {
            // NORTH, EAST, SOUTH, WEST -> first letter only.
            text.append(" | ").append(mc.player.getHorizontalFacing().name().charAt(0));
        }

        return text.toString();
    }
}
