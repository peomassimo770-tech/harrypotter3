package it.hpmod;

import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Scie magiche animate: una doppia spirale luminosa che viaggia dalla punta della bacchetta al bersaglio. */
public final class Trails {
    private static final class Trail {
        ServerWorld w;
        Vec3d start, dir, u, v;
        double len, pos;
        int color, tick;
        ParticleEffect accent;
    }

    private static final List<Trail> ACTIVE = new ArrayList<>();

    private Trails() {}

    public static void launch(ServerWorld w, Vec3d start, Vec3d dir, double len, int color, ParticleEffect accent) {
        Trail t = new Trail();
        t.w = w;
        t.start = start;
        t.dir = dir;
        t.len = len;
        t.color = color;
        t.accent = accent;
        Vec3d a = Math.abs(dir.y) < 0.9 ? new Vec3d(0, 1, 0) : new Vec3d(1, 0, 0);
        t.u = dir.crossProduct(a).normalize();
        t.v = dir.crossProduct(t.u).normalize();
        ACTIVE.add(t);
    }

    public static void tick() {
        Iterator<Trail> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Trail t = it.next();
            step(t);
            if (t.pos >= t.len) {
                impact(t);
                it.remove();
            }
        }
    }

    private static void step(Trail t) {
        double end = Math.min(t.len, t.pos + 3.0);
        ParticleEffect main = new DustColorTransitionParticleEffect(
            Spells.rgb(t.color), Spells.rgb(0xFFFFFF), 1.1f);
        ParticleEffect core = new DustParticleEffect(Spells.rgb(t.color), 1.6f);
        int i = 0;
        for (double d = t.pos; d < end; d += 0.3, i++) {
            Vec3d c = t.start.add(t.dir.multiply(d));
            double ang = d * 1.8 + t.tick * 0.7;
            double r = 0.2 + 0.05 * Math.sin(d * 0.7);
            for (int s = 0; s < 2; s++) {
                double a = ang + s * Math.PI;
                Vec3d o = t.u.multiply(Math.cos(a) * r).add(t.v.multiply(Math.sin(a) * r));
                Vec3d q = c.add(o);
                t.w.spawnParticles(main, q.x, q.y, q.z, 1, 0, 0, 0, 0);
            }
            t.w.spawnParticles(core, c.x, c.y, c.z, 1, 0.02, 0.02, 0.02, 0);
            if (i % 3 == 0) {
                t.w.spawnParticles(t.accent, c.x, c.y, c.z, 1, 0.06, 0.06, 0.06, 0.01);
            }
        }
        t.pos = end;
        t.tick++;
    }

    private static void impact(Trail t) {
        Vec3d c = t.start.add(t.dir.multiply(t.len));
        ParticleEffect d = new DustParticleEffect(Spells.rgb(t.color), 2f);
        t.w.spawnParticles(d, c.x, c.y, c.z, 40, 0.5, 0.5, 0.5, 0.1);
        t.w.spawnParticles(t.accent, c.x, c.y, c.z, 25, 0.4, 0.4, 0.4, 0.15);
        t.w.spawnParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2 / 24;
            t.w.spawnParticles(d, c.x + Math.cos(a) * 0.9, c.y, c.z + Math.sin(a) * 0.9, 1, 0, 0, 0, 0);
            t.w.spawnParticles(d, c.x, c.y + Math.cos(a) * 0.9, c.z + Math.sin(a) * 0.9, 1, 0, 0, 0, 0);
        }
        t.w.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST,
            SoundCategory.PLAYERS, 0.8f, 1.2f);
    }
}
