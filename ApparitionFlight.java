package it.hpmod;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Apparizione: volo libero (come la fly) in cui il corpo sparisce e resta solo il fumo nero.
 * Quando termina il giocatore riappare subito e il fumo resta nell'aria per 10 secondi, svanendo piano piano.
 */
public final class ApparitionFlight {
    public static final String TAG = "hpmod_apparition";
    private static final float FLY_SPEED = 0.1f; // normale = 0.05
    private static final int LINGER_TICKS = 200; // 10 secondi

    private static final Map<UUID, Vec3d> ACTIVE = new HashMap<>();

    private static final class Cloud {
        ServerWorld w;
        Vec3d pos;
        int left = LINGER_TICKS;
    }

    private static final List<Cloud> CLOUDS = new ArrayList<>();

    private ApparitionFlight() {}

    private static ParticleEffect black(float size) {
        return new DustParticleEffect(new Vector3f(0.02f, 0.02f, 0.02f), size);
    }

    public static boolean isActive(ServerPlayerEntity p) {
        return ACTIVE.containsKey(p.getUuid());
    }

    public static void toggle(ServerPlayerEntity p) {
        if (isActive(p)) stop(p, true);
        else start(p);
    }

    /** Nasconde (o rimostra) armatura e oggetti in mano agli altri giocatori: resta solo il fumo. */
    private static void sendGear(ServerPlayerEntity p, boolean hidden) {
        List<Pair<EquipmentSlot, ItemStack>> l = new ArrayList<>();
        for (EquipmentSlot s : EquipmentSlot.values()) {
            l.add(Pair.of(s, hidden ? ItemStack.EMPTY : p.getEquippedStack(s).copy()));
        }
        EntityEquipmentUpdateS2CPacket pk = new EntityEquipmentUpdateS2CPacket(p.getId(), l);
        for (ServerPlayerEntity o : p.getServerWorld().getPlayers()) {
            if (o != p) o.networkHandler.sendPacket(pk);
        }
    }

    private static void start(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        ACTIVE.put(p.getUuid(), p.getPos());
        p.addCommandTag(TAG);
        p.getAbilities().allowFlying = true;
        p.getAbilities().flying = true;
        p.getAbilities().setFlySpeed(FLY_SPEED);
        p.fallDistance = 0;
        p.sendAbilitiesUpdate();
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 30, 0, false, false, false));
        sendGear(p, true);
        burst(w, p);
        w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1f, 0.5f);
        p.sendMessage(Text.literal("Apparizione: sei fumo nero. Clicca di nuovo per riapparire"), true);
    }

    public static void stop(ServerPlayerEntity p, boolean notify) {
        boolean was = ACTIVE.remove(p.getUuid()) != null || p.getCommandTags().contains(TAG);
        if (!was) return;
        p.removeCommandTag(TAG);
        p.removeStatusEffect(StatusEffects.INVISIBILITY);
        boolean keep = p.isCreative() || p.isSpectator();
        p.getAbilities().allowFlying = keep;
        if (!keep) p.getAbilities().flying = false;
        p.getAbilities().setFlySpeed(0.05f);
        if (notify) {
            ServerWorld w = p.getServerWorld();
            p.sendAbilitiesUpdate();
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200, 0));
            sendGear(p, false);
            burst(w, p);
            // il fumo resta nell'aria per 10 secondi, poi svanisce
            Cloud c = new Cloud();
            c.w = w;
            c.pos = p.getPos();
            CLOUDS.add(c);
            w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1f, 0.5f);
            p.sendMessage(Text.literal("Sei riapparso"), true);
        }
    }

    public static void stopAll(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) stop(p, false);
        ACTIVE.clear();
        CLOUDS.clear();
    }

    private static void burst(ServerWorld w, ServerPlayerEntity p) {
        double x = p.getX(), y = p.getY(), z = p.getZ();
        for (int i = 0; i < 70; i++) {
            double a = i * 0.5;
            double h = i * 0.035;
            double r = 1.1 * (1 - h / 3.2);
            w.spawnParticles(black(2.2f), x + Math.cos(a) * r, y + h, z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            w.spawnParticles(black(2.2f), x + Math.cos(a + Math.PI) * r, y + h, z + Math.sin(a + Math.PI) * r, 1, 0, 0, 0, 0);
        }
        w.spawnParticles(black(2.4f), x, y + 1, z, 90, 0.7, 1.0, 0.7, 0.02);
        w.spawnParticles(ParticleTypes.LARGE_SMOKE, x, y + 1, z, 40, 0.6, 0.9, 0.6, 0.03);
        w.spawnParticles(ParticleTypes.SQUID_INK, x, y + 1, z, 30, 0.6, 0.9, 0.6, 0.05);
    }

    public static void tick(MinecraftServer server) {
        for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null) {
                ACTIVE.remove(id);
                continue;
            }
            if (!p.isAlive()) {
                stop(p, false);
                continue;
            }
            ServerWorld w = p.getServerWorld();
            // mantiene volo e invisibilità anche se altre cose li azzerano
            if (!p.getAbilities().allowFlying) {
                p.getAbilities().allowFlying = true;
                p.sendAbilitiesUpdate();
            }
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 30, 0, false, false, false));
            if (p.age % 5 == 0) sendGear(p, true);
            p.fallDistance = 0;

            double x = p.getX(), y = p.getY(), z = p.getZ();
            // il corpo è invisibile: la sagoma è fatta di fumo nero
            w.spawnParticles(black(2.4f), x, y + 0.9, z, 28, 0.4, 0.8, 0.4, 0.02);
            w.spawnParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.9, z, 6, 0.35, 0.7, 0.35, 0.01);
            double a = p.age * 0.6;
            for (int s = 0; s < 3; s++) {
                double aa = a + s * Math.PI * 2 / 3;
                double hh = 0.2 + ((p.age + s * 7) % 20) * 0.09;
                w.spawnParticles(black(1.6f), x + Math.cos(aa) * 0.8, y + hh, z + Math.sin(aa) * 0.8, 1, 0, 0, 0, 0);
            }
            // scia dietro
            Vec3d last = ACTIVE.get(id);
            Vec3d now = p.getPos();
            if (last != null) {
                Vec3d d = now.subtract(last);
                double len = d.length();
                if (len > 0.05 && len < 20) {
                    for (double s = 0; s < len; s += 0.4) {
                        Vec3d q = last.add(d.multiply(s / len));
                        w.spawnParticles(black(2.4f), q.x, q.y + 0.9, q.z, 4, 0.3, 0.5, 0.3, 0.01);
                    }
                }
            }
            ACTIVE.put(id, now);
        }

        // nuvole di fumo rimaste: 10 secondi, sempre più rade
        Iterator<Cloud> it = CLOUDS.iterator();
        while (it.hasNext()) {
            Cloud c = it.next();
            double density = c.left / (double) LINGER_TICKS;
            int count = (int) Math.ceil(30 * density);
            c.w.spawnParticles(black(2.4f), c.pos.x, c.pos.y + 0.9, c.pos.z, count, 0.9, 0.9, 0.9, 0.01);
            if (c.left % 2 == 0 && density > 0.3) {
                c.w.spawnParticles(ParticleTypes.LARGE_SMOKE, c.pos.x, c.pos.y + 0.9, c.pos.z, 2, 0.8, 0.8, 0.8, 0.01);
            }
            c.left--;
            if (c.left <= 0) it.remove();
        }
    }
}
