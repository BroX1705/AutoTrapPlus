package com.example.addon.modules;

import com.example.addon.AddonTemplate;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.mob.HostileEntity;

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
        LivingEntity target = getTarget();

        if (target == null) return;
    }
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<TargetMode> targetMode = sgGeneral.add(
        new EnumSetting.Builder<TargetMode>()
            .name("target-mode")
            .defaultValue(TargetMode.Hostile)
            .build()
    );
    @Override
    public void onActivate() {
        LivingEntity target = getTarget();

        if (target == null) {
            info("No target found.");
            return;
        }

        info("Target: " + target.getName().getString());
        var box = target.getBoundingBox();
    }
    public enum TargetMode {
        Players,
        Hostile,
        All
    }
    private final Setting<Double> range = sgGeneral.add(
        new DoubleSetting.Builder()
            .name("range")
            .defaultValue(5)
            .min(1)
            .sliderMax(20)
            .build()
    );
    private LivingEntity getTarget() {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;

        for (var entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;

            if (entity == mc.player) continue;

            if (!matchesTarget(living)) continue;

            double distance = mc.player.distanceTo(living);

            if (distance > range.get()) continue;

            if (distance < bestDistance) {
                best = living;
                bestDistance = distance;
            }
        }

        return best;
    }
    private boolean matchesTarget(LivingEntity entity) {
        return switch (targetMode.get()) {
            case Players -> entity instanceof PlayerEntity;
            case Hostile -> entity instanceof HostileEntity;
            case All -> true;
        };
    }
}
