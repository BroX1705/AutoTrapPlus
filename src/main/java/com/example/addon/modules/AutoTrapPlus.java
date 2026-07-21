package com.example.addon.modules;

import com.example.addon.AddonTemplate;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;

public class AutoTrapPlus extends Module {
    public AutoTrapPlus() {
        super(
            AddonTemplate.CATEGORY,
            "auto-trap-plus",
            "AutoTrap+"
        );
    }
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<TargetMode> targetMode = sgGeneral.add(
        new EnumSetting.Builder<TargetMode>()
            .name("target-mode")
            .defaultValue(TargetMode.Hostile)
            .build()
    );
    private TrapPositions getTrapPositions(LivingEntity target) {
        var box = target.getBoundingBox();

        double centerX = (box.minX + box.maxX) / 2.0;
        double centerZ = (box.minZ + box.maxZ) / 2.0;

        BlockPos feet = BlockPos.ofFloored(centerX, box.minY, centerZ);
        BlockPos head = BlockPos.ofFloored(centerX, box.maxY, centerZ);
        BlockPos floor = feet.down();
        BlockPos roof = head.up();
        return new TrapPositions(
            floor,
            feet,
            head,
            roof,
            head.north(),
            head.south(),
            head.east(),
            head.west(),
            box.minY,
            box.maxY
        );
    }
    public record TrapPositions(
        BlockPos floor,
        BlockPos feet,
        BlockPos head,
        BlockPos roof,

        BlockPos north,
        BlockPos south,
        BlockPos east,
        BlockPos west,

        double minY,
        double maxY
    ){}
    @EventHandler
    private void onRender(Render3DEvent event) {
        LivingEntity target = getTarget();

        if (target == null) return;

        TrapPositions trap = getTrapPositions(target);

        renderTrap(event, trap);
    }
    private void renderTrap(Render3DEvent event, TrapPositions trap) {
        renderBlock(event, trap.floor());
        renderBlock(event, trap.roof());

        renderBlock(event, trap.north());
        renderBlock(event, trap.south());
        renderBlock(event, trap.east());
        renderBlock(event, trap.west());
    }
    private void renderBlock(Render3DEvent event, BlockPos pos) {
        event.renderer.box(
            pos,
            new Color(255, 0, 0, 25),
            new Color(255, 0, 0, 255),
            ShapeMode.Both,
            0
        );
    }
    @Override
    public void onActivate() {
        LivingEntity target = getTarget();

        if (target == null) {
            info("No target found.");
            return;
        }

        double distance = mc.player.distanceTo(target);

        TrapPositions trap = getTrapPositions(target);

        info("Target: " + target.getName().getString());
        info("Distance: " + String.format("%.1f", distance));
        info("Box minY: " + trap.minY());
        info("Box maxY: " + trap.maxY());
        info("Floor: " + trap.floor().toShortString());
        info("Roof: " + trap.roof().toShortString());
        info("North: " + trap.north().toShortString());
        info("East: " + trap.east().toShortString());
        info("South: " + trap.south().toShortString());
        info("West: " + trap.west().toShortString());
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
