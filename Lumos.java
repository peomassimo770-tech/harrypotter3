package it.hpmod;

import net.minecraft.block.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Lumos: una piccola luce che segue la punta della bacchetta. */
public final class Lumos {
    private record Light(ServerWorld w, BlockPos pos) {}

    private static final Set<UUID> ACTIVE = new HashSet<>();
    private static final Map<UUID, Light> LIGHTS = new HashMap<>();

    private Lumos() {}

    public static void set(ServerPlayerEntity p, boolean on) {
        if (on) {
            ACTIVE.add(p.getUuid());
        } else {
            ACTIVE.remove(p.getUuid());
            clear(p.getUuid());
        }
    }

    private static void clear(UUID id) {
        Light l = LIGHTS.remove(id);
        if (l != null && l.w().getBlockState(l.pos()).isOf(Blocks.LIGHT)) {
            l.w().setBlockState(l.pos(), Blocks.AIR.getDefaultState());
        }
    }

    public static void clearAll() {
        for (UUID id : new ArrayList<>(LIGHTS.keySet())) clear(id);
        ACTIVE.clear();
    }

    public static void tick(MinecraftServer server) {
        for (UUID id : new ArrayList<>(LIGHTS.keySet())) {
            if (server.getPlayerManager().getPlayer(id) == null) {
                clear(id);
                ACTIVE.remove(id);
            }
        }
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            UUID id = p.getUuid();
            if (!ACTIVE.contains(id)) continue;
            boolean holding = p.getMainHandStack().getItem() instanceof WandItem
                || p.getOffHandStack().getItem() instanceof WandItem;
            if (!holding || !p.isAlive() || p.isSpectator()) {
                clear(id);
                continue;
            }
            ServerWorld w = p.getServerWorld();
            Vec3d tip = Spells.tipPos(p);
            BlockPos pos = BlockPos.ofFloored(tip);
            Light old = LIGHTS.get(id);
            if (old == null || old.w() != w || !old.pos().equals(pos)) {
                clear(id);
                BlockPos use = null;
                if (w.getBlockState(pos).isAir()) {
                    use = pos;
                } else {
                    BlockPos eye = BlockPos.ofFloored(p.getEyePos());
                    if (w.getBlockState(eye).isAir()) use = eye;
                }
                if (use != null) {
                    w.setBlockState(use, Blocks.LIGHT.getDefaultState().with(Properties.LEVEL_15, 12));
                    LIGHTS.put(id, new Light(w, use));
                }
            }
            if (p.age % 2 == 0) {
                w.spawnParticles(ParticleTypes.END_ROD, tip.x, tip.y, tip.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
            if (p.age % 6 == 0) {
                w.spawnParticles(ParticleTypes.GLOW, tip.x, tip.y, tip.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
    }
}
