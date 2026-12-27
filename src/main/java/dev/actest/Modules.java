package dev.actest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class Modules {
    public static boolean autoHit = false;
    public static boolean autoTarget = false;
    public static boolean bhop = false;
    public static boolean autoTotem = false;
    public static boolean autoSprint = false;
    public static boolean fly = false;
    public static boolean scaffold = false;
    public static boolean trigger = false;
    public static boolean autoCrit = false;
    public static boolean reach = false;
    private static double reachOrig = Double.NaN;
    public static boolean trigShield = false;
    public static boolean trigWeb = false;
    public static boolean trigLava = false;
    public static boolean trigDrain = false;
    public static boolean targetPlayers = true;
    public static boolean targetMobs = true;
    private static final double BASE_SPEED = 0.28;
    private static final float BASE_FLY_SPEED = 0.05F;
    private static int hitTicks = 0;
    private static int totemTicks = 0;
    private static boolean jumpForced = false;
    private static boolean warned = false;
    private static int trigCd = 0;
    private static int drainTicks = 0;
    private static BlockPos lavaPos = null;
    private static int lavaAge = 0;
    private static boolean flyAppliedByUs = false;

    private Modules() {
    }

    public static boolean anyOn() {
        return autoHit
            || autoTarget
            || bhop
            || autoTotem
            || autoSprint
            || fly
            || scaffold
            || autoCrit
            || reach
            || trigger
            || trigShield
            || trigWeb
            || trigLava
            || trigDrain;
    }

    public static void disableAll() {
        autoHit = false;
        autoTarget = false;
        bhop = false;
        autoTotem = false;
        autoSprint = false;
        hitTicks = 0;
        fly = false;
        scaffold = false;
        autoCrit = false;
        reach = false;
        trigger = false;
        trigShield = false;
        trigWeb = false;
        trigLava = false;
        trigDrain = false;
        lavaPos = null;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) {
            disableAll();
        } else if (!Guard.allowed(mc)) {
            if (anyOn()) {
                disableAll();
                if (!warned) {
                    warned = true;
                    p.sendSystemMessage(Component.literal("[ACTest] Gesperrt: Dieser Server steht nicht in config/actest.json (allowedServers)."));
                }
            }

            releaseJump(mc);
            applyReach(p);
            applyFly(p);
        } else {
            warned = false;
            applyFly(p);
            if (mc.gui.screen() != null) {
                releaseJump(mc);
            } else {
                boolean fwd = mc.options.keyUp.isDown();
                boolean back = mc.options.keyDown.isDown();
                boolean left = mc.options.keyLeft.isDown();
                boolean right = mc.options.keyRight.isDown();
                boolean manualMove = fwd || back || left || right;
                if (autoSprint && fwd) {
                    mc.options.keySprint.setDown(true);
                }

                if (bhop && manualMove) {
                    if (p.onGround()) {
                        mc.options.keyJump.setDown(true);
                        jumpForced = true;
                    } else {
                        releaseJump(mc);
                    }

                    boost(p, fwd, back, left, right);
                } else {
                    releaseJump(mc);
                }

                if (autoTotem && ++totemTicks >= 4) {
                    totemTicks = 0;
                    tryTotem(mc, p);
                }

                LivingEntity nearest = autoTarget ? nearestTarget(mc, p) : null;
                if (autoTarget && nearest != null && !manualMove) {
                    followTarget(p, nearest);
                }

                if (scaffold) {
                    tryScaffold(mc, p);
                }

                applyReach(p);
                triggerBot(mc, p);
                if (autoHit) {
                    hitTicks++;
                    autoHit(mc, p);
                } else {
                    hitTicks = 0;
                }
            }
        }
    }

    private static void tryScaffold(Minecraft mc, LocalPlayer p) {
        ActestConfig cfg = ActestConfig.get();
        int slot = findBlockSlot(p);
        if (slot >= 0) {
            List<BlockPos> targets = new ArrayList<>();
            targets.add(BlockPos.containing(p.getX(), p.getY() - 0.1, p.getZ()));
            Vec3 mv = p.getDeltaMovement();
            double hx = mv.x;
            double hz = mv.z;
            if (hx * hx + hz * hz < 4.0E-4) {
                Vec3 look = p.getLookAngle();
                hx = look.x;
                hz = look.z;
            }

            double hl = Math.sqrt(hx * hx + hz * hz);
            if (hl > 1.0E-4) {
                hx /= hl;
                hz /= hl;

                for (int i = 1; i <= cfg.scaffoldAhead; i++) {
                    targets.add(BlockPos.containing(p.getX() + hx * i, p.getY() - 0.1, p.getZ() + hz * i));
                }
            }

            int prev = p.getInventory().getSelectedSlot();
            boolean switched = prev != slot;
            if (switched) {
                p.getInventory().setSelectedSlot(slot);
            }

            int placed = 0;

            for (BlockPos target : targets) {
                if (placed >= cfg.scaffoldPerTick) {
                    break;
                }

                if (placeAt(mc, p, target)) {
                    placed++;
                }
            }

            if (placed > 0) {
                swingUse(p);
            }

            if (switched) {
                p.getInventory().setSelectedSlot(prev);
            }
        }
    }

    private static int findBlockSlot(LocalPlayer p) {
        Inventory inv = p.getInventory();
        if (inv.getItem(inv.getSelectedSlot()).getItem() instanceof BlockItem) {
            return inv.getSelectedSlot();
        }

        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).getItem() instanceof BlockItem) {
                return i;
            }
        }

        return -1;
    }

    private static boolean placeAt(Minecraft mc, LocalPlayer p, BlockPos target) {
        BlockState ts = mc.level.getBlockState(target);
        if (!ts.isAir() && !ts.canBeReplaced()) {
            return false;
        }

        Direction[] order = new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

        for (Direction d : order) {
            BlockPos n = target.relative(d);
            BlockState ns = mc.level.getBlockState(n);
            if (!ns.isAir() && ns.getFluidState().isEmpty()) {
                Direction face = d.getOpposite();
                Vec3 hitPos = new Vec3(n.getX() + 0.5 + face.getStepX() * 0.5, n.getY() + 0.5 + face.getStepY() * 0.5, n.getZ() + 0.5 + face.getStepZ() * 0.5);
                mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, new BlockHitResult(hitPos, face, n, false));
                return true;
            }
        }

        return false;
    }

    private static void swingAttack(LocalPlayer p) {
        p.swing(InteractionHand.MAIN_HAND, p.getMainHandItem().getAttackAnimation(), false);
    }

    private static void swingUse(LocalPlayer p) {
        p.swing(InteractionHand.MAIN_HAND, p.getMainHandItem().getInteractAnimation(), false);
    }

    private static void applyReach(LocalPlayer p) {
        AttributeInstance inst = p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (inst != null) {
            if (reach) {
                if (Double.isNaN(reachOrig)) {
                    reachOrig = inst.getBaseValue();
                }

                double want = ActestConfig.get().reachTenths / 10.0;
                if (inst.getBaseValue() != want) {
                    inst.setBaseValue(want);
                }
            } else if (!Double.isNaN(reachOrig)) {
                inst.setBaseValue(reachOrig);
                reachOrig = Double.NaN;
            }
        }
    }

    public static void onAttack(Minecraft mc, Player attacker) {
        if (autoCrit && mc.player != null && attacker == mc.player) {
            if (Guard.allowed(mc) && mc.getConnection() != null) {
                LocalPlayer p = mc.player;
                if (p.onGround() && !p.isInWater() && !p.isInLava() && !p.onClimbable() && !p.isPassenger()) {
                    double x = p.getX();
                    double y = p.getY();
                    double z = p.getZ();
                    mc.getConnection().send(new Pos(x, y + 0.0625, z, false, false));
                    mc.getConnection().send(new Pos(x, y, z, false, false));
                }
            }
        }
    }

    private static int findSlot(LocalPlayer p, Predicate<ItemStack> match) {
        Inventory inv = p.getInventory();

        for (int i = 0; i < 9; i++) {
            if (match.test(inv.getItem(i))) {
                return i;
            }
        }

        return -1;
    }

    private static boolean withSlot(LocalPlayer p, int slot, BooleanSupplier action) {
        int prev = p.getInventory().getSelectedSlot();
        if (prev != slot) {
            p.getInventory().setSelectedSlot(slot);
        }

        boolean ok = action.getAsBoolean();
        if (prev != slot) {
            p.getInventory().setSelectedSlot(prev);
        }

        return ok;
    }

    private static boolean aimUse(Minecraft mc, LocalPlayer p, Vec3 pt) {
        float oy = p.getYRot();
        float ox = p.getXRot();
        Vec3 eye = p.getEyePosition();
        double dx = pt.x - eye.x;
        double dy = pt.y - eye.y;
        double dz = pt.z - eye.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        p.setYRot((float)Math.toDegrees(Math.atan2(-dx, dz)));
        p.setXRot((float)(-Math.toDegrees(Math.atan2(dy, h))));
        InteractionResult r = mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
        p.setYRot(oy);
        p.setXRot(ox);
        return r.consumesAction();
    }

    private static void triggerBot(Minecraft mc, LocalPlayer p) {
        if (trigCd > 0) {
            trigCd--;
        }

        if (lavaPos != null) {
            lavaAge++;
        }

        if (trigLava || trigDrain) {
            cleanup(mc, p);
        }

        if (trigger) {
            if (mc.hitResult instanceof EntityHitResult ehr) {
                if (ehr.getEntity() instanceof LivingEntity target && isTarget(target, p, 36.0)) {
                    if (trigShield && target.isBlocking()) {
                        int axe = findSlot(p, s -> s.is(ItemTags.AXES));
                        if (axe >= 0 && p.getAttackStrengthScale(0.5F) >= 0.95F) {
                            withSlot(p, axe, () -> {
                                mc.gameMode.attack(p, target);
                                return true;
                            });
                            swingAttack(p);
                            return;
                        }
                    }

                    if (trigWeb && trigCd == 0) {
                        int web = findSlot(p, s -> s.is(Items.COBWEB));
                        if (web >= 0 && withSlot(p, web, () -> placeAt(mc, p, target.blockPosition()))) {
                            swingUse(p);
                            trigCd = 20;
                            return;
                        }
                    }

                    if (trigLava && trigCd == 0 && lavaPos == null) {
                        int lava = findSlot(p, s -> s.is(Items.LAVA_BUCKET));
                        if (lava >= 0) {
                            Vec3 pt = new Vec3(target.getX(), target.getY() - 0.05, target.getZ());
                            if (withSlot(p, lava, () -> aimUse(mc, p, pt))) {
                                lavaPos = target.blockPosition();
                                lavaAge = 0;
                                trigCd = 20;
                                return;
                            }
                        }
                    }

                    if (p.getAttackStrengthScale(0.5F) >= 0.95F) {
                        int sword = findSlot(p, s -> s.is(ItemTags.SWORDS));
                        if (sword >= 0) {
                            withSlot(p, sword, () -> {
                                mc.gameMode.attack(p, target);
                                return true;
                            });
                        } else {
                            mc.gameMode.attack(p, target);
                        }

                        swingAttack(p);
                    }
                }
            }
        }
    }

    private static void cleanup(Minecraft mc, LocalPlayer p) {
        if (trigCd <= 0) {
            int bucket = findSlot(p, s -> s.is(Items.BUCKET));
            if (bucket >= 0) {
                if (trigLava && lavaPos != null && lavaAge >= 30) {
                    BlockPos lp = lavaPos;
                    lavaPos = null;
                    FluidState fs = mc.level.getBlockState(lp).getFluidState();
                    if (fs.is(FluidTags.LAVA) && fs.isSource() && p.getEyePosition().distanceToSqr(Vec3.atCenterOf(lp)) < 16.0) {
                        withSlot(p, bucket, () -> aimUse(mc, p, Vec3.atCenterOf(lp)));
                        trigCd = 10;
                        return;
                    }
                }

                if (trigDrain && ++drainTicks >= 5) {
                    drainTicks = 0;
                    BlockPos base = p.blockPosition();
                    BlockPos best = null;
                    double bestD = 16.0;

                    for (int dx = -4; dx <= 4; dx++) {
                        for (int dy = -3; dy <= 3; dy++) {
                            for (int dz = -4; dz <= 4; dz++) {
                                BlockPos bp = base.offset(dx, dy, dz);
                                FluidState fs = mc.level.getBlockState(bp).getFluidState();
                                if (fs.is(FluidTags.WATER) && fs.isSource()) {
                                    double d = p.getEyePosition().distanceToSqr(Vec3.atCenterOf(bp));
                                    if (d < bestD) {
                                        bestD = d;
                                        best = bp;
                                    }
                                }
                            }
                        }
                    }

                    if (best != null) {
                        Vec3 c = Vec3.atCenterOf(best);
                        withSlot(p, bucket, () -> aimUse(mc, p, c));
                        trigCd = 6;
                    }
                }
            }
        }
    }

    private static void releaseJump(Minecraft mc) {
        if (jumpForced) {
            mc.options.keyJump.setDown(false);
            jumpForced = false;
        }
    }

    private static void applyFly(LocalPlayer p) {
        if (fly) {
            if (!p.getAbilities().mayfly) {
                p.getAbilities().mayfly = true;
                flyAppliedByUs = true;
            }

            p.getAbilities().flying = true;
            p.getAbilities().setFlyingSpeed(BASE_FLY_SPEED * (ActestConfig.get().flySpeedTenths / 10.0F));
            p.onUpdateAbilities();
        } else if (flyAppliedByUs) {
            p.getAbilities().flying = false;
            p.getAbilities().mayfly = false;
            p.getAbilities().setFlyingSpeed(BASE_FLY_SPEED);
            p.onUpdateAbilities();
            flyAppliedByUs = false;
        }
    }

    private static void boost(LocalPlayer p, boolean fwd, boolean back, boolean left, boolean right) {
        if (!p.isInWater()) {
            double forward = (fwd ? 1 : 0) - (back ? 1 : 0);
            double strafe = (left ? 1 : 0) - (right ? 1 : 0);
            double len = Math.sqrt(forward * forward + strafe * strafe);
            if (len != 0.0) {
                forward /= len;
                strafe /= len;
                double yaw = Math.toRadians(p.getYRot());
                double dx = -Math.sin(yaw) * forward + Math.cos(yaw) * strafe;
                double dz = Math.cos(yaw) * forward + Math.sin(yaw) * strafe;
                double speed = BASE_SPEED * (ActestConfig.get().bhopSpeedTenths / 10.0);
                Vec3 v = p.getDeltaMovement();
                p.setDeltaMovement(dx * speed, v.y, dz * speed);
            }
        }
    }

    private static void followTarget(LocalPlayer p, LivingEntity target) {
        Vec3 to = target.position().subtract(p.position());
        double distSq = to.x * to.x + to.z * to.z;
        double targetYaw = Math.toDegrees(Math.atan2(-to.x, to.z));
        float yawDiff = (float)Mth_wrapDegrees(targetYaw - p.getYRot());
        p.setYRot(p.getYRot() + yawDiff * 0.35F);
        double stopDistSq = 6.25;
        if (distSq > stopDistSq) {
            double yaw = Math.toRadians(p.getYRot());
            double speed = BASE_SPEED;
            double dx = -Math.sin(yaw) * speed;
            double dz = Math.cos(yaw) * speed;
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(dx, v.y, dz);
        }
    }

    private static double Mth_wrapDegrees(double d) {
        double r = d % 360.0;
        if (r >= 180.0) {
            r -= 360.0;
        }

        if (r < -180.0) {
            r += 360.0;
        }

        return r;
    }

    private static boolean isTarget(Entity e, LocalPlayer p, double rangeSq) {
        if (e != p && e instanceof LivingEntity && ((LivingEntity)e).isAlive()) {
            if (e instanceof Player) {
                if (!targetPlayers || e.isSpectator()) {
                    return false;
                }
            } else {
                if (!(e instanceof Mob)) {
                    return false;
                }

                if (!targetMobs) {
                    return false;
                }
            }

            return p.distanceToSqr(e) <= rangeSq;
        } else {
            return false;
        }
    }

    private static LivingEntity nearestTarget(Minecraft mc, LocalPlayer p) {
        double range = ActestConfig.get().hitRangeTenths / 10.0;
        double rangeSq = range * range;
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;

        for (Entity e : mc.level.getEntities(p, p.getBoundingBox().inflate(range), ex -> isTarget(ex, p, rangeSq))) {
            double d = p.distanceToSqr(e);
            if (d < bestD) {
                bestD = d;
                best = (LivingEntity)e;
            }
        }

        return best;
    }

    private static void autoHit(Minecraft mc, LocalPlayer p) {
        ActestConfig cfg = ActestConfig.get();
        if (hitTicks >= cfg.hitInterval) {
            double range = cfg.hitRangeTenths / 10.0;
            double rangeSq = range * range;
            List<Entity> found = new ArrayList<>(mc.level.getEntities(p, p.getBoundingBox().inflate(range), e -> isTarget(e, p, rangeSq)));
            if (!found.isEmpty()) {
                found.sort((a, b) -> Double.compare(p.distanceToSqr(a), p.distanceToSqr(b)));
                hitTicks = 0;
                int count = Math.min(cfg.maxTargets, found.size());

                for (int i = 0; i < count; i++) {
                    mc.gameMode.attack(p, found.get(i));
                }

                swingAttack(p);
            }
        }
    }

    private static void tryTotem(Minecraft mc, LocalPlayer p) {
        if (!p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            Inventory inv = p.getInventory();
            MultiPlayerGameMode gm = mc.gameMode;

            for (int i = 0; i < 36; i++) {
                if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                    int slot = i < 9 ? 36 + i : i;
                    gm.handleContainerInput(p.containerMenu.containerId, slot, 40, ContainerInput.SWAP, p);
                    return;
                }
            }
        }
    }
}
