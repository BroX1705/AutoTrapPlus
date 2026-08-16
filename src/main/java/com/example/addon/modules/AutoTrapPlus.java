package com.example.addon.modules;

import java.util.List;
import java.util.ArrayList;

import com.example.addon.AddonTemplate;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.orbit.EventHandler;

import net.minecraft.item.Items;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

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
            .defaultValue(TargetMode.Players)
            .build()
    );
    private TrapPositions getTrapPositions(LivingEntity target) {
        var box = target.getBoundingBox();

        int minX = (int) Math.floor(box.minX);
        int maxX = (int) Math.floor(box.maxX);

        int minZ = (int) Math.floor(box.minZ);
        int maxZ = (int) Math.floor(box.maxZ);

        double centerX = (box.minX + box.maxX) / 2.0;
        double centerZ = (box.minZ + box.maxZ) / 2.0;

        BlockPos feet = BlockPos.ofFloored(
            centerX,
            box.minY,
            centerZ
        );

        BlockPos head = BlockPos.ofFloored(
            centerX,
            box.maxY,
            centerZ
        );

        BlockPos floor = feet.down();
        BlockPos roof = head.up();

        return new TrapPositions(
            minX,
            maxX,
            minZ,
            maxZ,

            floor,
            feet,
            head,
            roof,

            box.minY,
            box.maxY
        );
    }
    public record TrapPositions(
        int minX,
        int maxX,

        int minZ,
        int maxZ,

        BlockPos floor,
        BlockPos feet,
        BlockPos head,
        BlockPos roof,

        double minY,
        double maxY
    ) {}
    private List<BlockPos> getNorthWall(TrapPositions trap) {
        List<BlockPos> blocks = new java.util.ArrayList<>();

        for (int x = trap.minX(); x <= trap.maxX(); x++) {
            blocks.add(
                new BlockPos(
                    x,
                    trap.head().getY(),
                    trap.minZ() - 1
                )
            );
        }

        return blocks;
    }
    private List<BlockPos> getEastWall(TrapPositions trap) {
        List<BlockPos> blocks = new java.util.ArrayList<>();

        for (int z = trap.minZ(); z <= trap.maxZ(); z++) {
            blocks.add(
                new BlockPos(
                    trap.maxX() + 1,
                    trap.head().getY(),
                    z
                )
            );
        }

        return blocks;
    }
    private List<BlockPos> getSouthWall(TrapPositions trap) {
        List<BlockPos> blocks = new java.util.ArrayList<>();

        for (int x = trap.minX(); x <= trap.maxX(); x++) {
            blocks.add(
                new BlockPos(
                    x,
                    trap.head().getY(),
                    trap.maxZ() + 1
                )
            );
        }

        return blocks;
    }
    private List<BlockPos> getWestWall(TrapPositions trap) {
        List<BlockPos> blocks = new java.util.ArrayList<>();

        for (int z = trap.minZ(); z <= trap.maxZ(); z++) {
            blocks.add(
                new BlockPos(
                    trap.minX() - 1,
                    trap.head().getY(),
                    z
                )
            );
        }

        return blocks;
    }
    private List<BlockPos> getFloor(TrapPositions trap) {
        List<BlockPos> blocks = new java.util.ArrayList<>();

        for (int x = trap.minX(); x <= trap.maxX(); x++) {
            for (int z = trap.minZ(); z <= trap.maxZ(); z++) {
                blocks.add(
                    new BlockPos(
                        x,
                        trap.floor().getY(),
                        z
                    )
                );
            }
        }

        return blocks;
    }
    private List<BlockPos> getRoof(TrapPositions trap) {
        List<BlockPos> blocks = new java.util.ArrayList<>();

        for (int x = trap.minX(); x <= trap.maxX(); x++) {
            for (int z = trap.minZ(); z <= trap.maxZ(); z++) {
                blocks.add(
                    new BlockPos(
                        x,
                        trap.roof().getY(),
                        z
                    )
                );
            }
        }

        return blocks;
    }
    private List<BlockPos> getPlacementOrder(
        TrapPositions trap,
        LivingEntity target
    ) {
        Vec3d v = target.getVelocity();

        double speed = Math.sqrt(v.x * v.x + v.z * v.z);

        List<BlockPos> blocks = new ArrayList<>();

        if (speed > speedThreshold.get()) {

            // Fluchtrichtung zuerst

            if (v.x > 0) {
                blocks.addAll(getEastWall(trap));
            } else {
                blocks.addAll(getWestWall(trap));
            }

            if (v.z > 0) {
                blocks.addAll(getSouthWall(trap));
            } else {
                blocks.addAll(getNorthWall(trap));
            }

            // Dann Dach + Boden

            blocks.addAll(getRoof(trap));
            blocks.addAll(getFloor(trap));

            // Danach die restlichen Seiten

            if (v.x > 0) {
                blocks.addAll(getWestWall(trap));
            } else {
                blocks.addAll(getEastWall(trap));
            }

            if (v.z > 0) {
                blocks.addAll(getNorthWall(trap));
            } else {
                blocks.addAll(getSouthWall(trap));
            }
        }
        else {
            blocks.addAll(getRoof(trap));

            blocks.addAll(getEastWall(trap));
            blocks.addAll(getWestWall(trap));

            blocks.addAll(getSouthWall(trap));
            blocks.addAll(getNorthWall(trap));

            blocks.addAll(getFloor(trap));
        }

        return blocks;
    }
    @EventHandler
    private void onRender(Render3DEvent event) {
        LivingEntity target = getTarget();

        if (target == null) return;

        TrapPositions trap = getTrapPositions(target);

        renderTrap(event, trap);
    }
    private void renderTrap(Render3DEvent event, TrapPositions trap) {
        Color sideFill = new Color(255, 255, 0, 30);
        Color sideLine = new Color(255, 255, 0, 255);
        Color roofFill = new Color(255, 0, 0, 30);
        Color roofLine = new Color(255, 0, 0, 255);
        Color floorFill= new Color(0, 255, 0, 30);
        Color floorLine = new Color(0, 255, 0, 255);

        for (BlockPos pos : getNorthWall(trap)) {
            renderBlock(event, pos, sideFill, sideLine);
        }
        for (BlockPos pos : getSouthWall(trap)) {
            renderBlock(event, pos, sideFill, sideLine);
        }
        for (BlockPos pos : getEastWall(trap)) {
            renderBlock(event, pos, sideFill, sideLine);
        }
        for (BlockPos pos : getWestWall(trap)) {
            renderBlock(event, pos, sideFill, sideLine);
        }
        for (BlockPos pos : getRoof(trap)) {
            renderBlock(event, pos, roofFill, roofLine);
        }
        for (BlockPos pos : getFloor(trap)) {
            renderBlock(event, pos, floorFill, floorLine);
        }

    }
    private void renderBlock(
        Render3DEvent event,
        BlockPos pos,
        Color side,
        Color line
    ) {
        event.renderer.box(
            pos,
            side,
            line,
            ShapeMode.Both,
            0
        );
    }
    private void placeTrap(TrapPositions trap, LivingEntity target) {
        for (BlockPos pos : getPlacementOrder(trap, target)) {
            place(pos);
        }
    }
    private void place(BlockPos pos) {
        if (!mc.world.getBlockState(pos).isAir()) return;
        if (!mc.world.getBlockState(pos).isReplaceable()) return;
        BlockUtils.place(
                pos,
                InvUtils.findInHotbar(Items.OBSIDIAN),
                false,
                100,
                true,
                true
            );
        }
    @EventHandler
    private void onTick(TickEvent.Pre event) {
        LivingEntity target = getTarget();

        if (target == null) return;

        TrapPositions trap = getTrapPositions(target);

        placeTrap(trap, target);
    }
    @Override
    public void onActivate() {
        info("AutoTrap+ enabled");
        LivingEntity target = getTarget();
        if (target == null) return;

        Vec3d v = target.getVelocity();

        //Vec3d predictedPos = target.getPos().add(
        //    v.multiply(predictionTicks.get())
        //    v.multiply(predictionTicks.get())
        //);

        //info("Velocity X: " + String.format("%.2f", v.x));
        //info("Velocity Y: " + String.format("%.2f", v.y));
        //info("Velocity Z: " + String.format("%.2f", v.z));

        //info("Current: " + target.getBlockPos().toShortString());
        //info("Predicted: " + BlockPos.ofFloored(predictedPos).toShortString());
    }
    public enum TargetMode {
        Players,
        Hostile,
        All
    }
    private final Setting<Double> predictionTicks = sgGeneral.add(
        new DoubleSetting.Builder()
            .name("prediction-ticks")
            .description("How many Ticks ahead to predict Movement")
            .defaultValue(3)
            .min(1)
            .sliderMax(10)
            .build()
    );
    private final Setting<Double> speedThreshold = sgGeneral.add(
        new DoubleSetting.Builder()
            .name("speed-threshold")
            .description("Minimal Squared Speed Value, at which the AutoTrap will switch to Prediction Mode")
            .defaultValue(0.15)
            .min(0.1)
            .sliderMax(5)
            .build()
    );
    private final Setting<Integer> range = sgGeneral.add(
        new IntSetting.Builder()
            .name("range")
            .defaultValue(5)
            .min(1)
            .sliderMax(10)
            .build()
    );
    private final Setting<Boolean> trapFriends = sgGeneral.add(
        new BoolSetting.Builder()
            .name("trap-friends")
            .description("Allows trapping friends.")
            .defaultValue(false)
            .build()
    );
    private LivingEntity getTarget() {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;

        for (var entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (!living.isAlive()) continue;
            if (entity == mc.player) continue;
            if (entity instanceof PlayerEntity player) {
                if (!trapFriends.get()
                    && Friends.get().isFriend(player)) {
                    continue;
                }
            }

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
