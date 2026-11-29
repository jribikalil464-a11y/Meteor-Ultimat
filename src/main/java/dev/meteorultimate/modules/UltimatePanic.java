package dev.meteorultimate.modules;

import dev.meteorultimate.MeteorUltimate;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

import java.util.ArrayList;
import java.util.List;

/** One-shot switch: turns off every other active Meteor Ultimate module, then switches itself off. */
public class UltimatePanic extends Module {
    public UltimatePanic() {
        super(MeteorUltimate.CATEGORY, "ultimate-panic",
            "Turns off every other active Meteor Ultimate module at once. Bind it to a key for emergencies.");
    }

    @Override
    public void onActivate() {
        // Copy first: toggling modules changes the active list while we iterate.
        List<Module> active = new ArrayList<>();
        for (Module module : Modules.get().getAll()) {
            if (module != this && module.category == MeteorUltimate.CATEGORY && module.isActive()) active.add(module);
        }

        for (Module module : active) module.toggle();

        if (active.isEmpty()) info("No other Meteor Ultimate module was active.");
        else info("Turned off " + active.size() + " Meteor Ultimate modules.");

        // One-shot: switch this module off again.
        toggle();
    }
}
