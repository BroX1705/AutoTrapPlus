package com.example.addon.modules;

import com.example.addon.AddonTemplate;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

public class AutoTrapPlus extends Module {
    public AutoTrapPlus() {
        super(
            AddonTemplate.CATEGORY,
            "auto-trap-plus",
            "AutoTrap+"
        );
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        // Test
    }
}
