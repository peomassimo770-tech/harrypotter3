package it.hpmod;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.Arm;
import net.minecraft.world.World;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Spells {
    public interface Cast { void run(ServerWorld w, ServerPlayerEntity p); }
    public interface OnTarget { void run(ServerWorld w, ServerPlayerEntity p, LivingEntity t); }
    public interface OnBlock { void run(ServerWorld w, ServerPlayerEntity p, BlockHitResult h); }
    public record Spell(String id, String name, Cast cast) {}

    private static final double RANGE = 32;
    private static final Map<String, Spell> MAP = new LinkedHashMap<>();

    private Spells() {}

    public static Spell get(String id) { return MAP.get(id); }
    public static List<Spell> all() { return new ArrayList<>(MAP.values()); }
    public static Collection<String> ids() { return MAP.keySet(); }

    public static Spell next(String id) {
        List<Spell> l = all();
        int i = 0;
        for (int k = 0; k < l.size(); k++) {
            if (l.get(k).id().equals(id)) i = k + 1;
        }
        return l.get(i % l.size());
    }

    /** Costo in livelli di esperienza per sbloccare l'incantesimo (0 = gratis). */
    public static int cost(String id) {
        return switch (id) {
            case "lumos", "nox" -> 0;
            case "lumos_maxima", "finite_incantatem", "reparo", "avis", "orchideous",
                 "alohomora", "colloportus" -> 3;
            case "accio", "depulso", "flipendo", "impedimenta", "rictusempra", "aguamenti", "fumos" -> 5;
            case "expulso" -> 6;
            case "protego", "wingardium_leviosa", "levicorpus", "expelliarmus", "episkey" -> 8;
            case "stupefy", "confundo", "glacius", "incendio" -> 10;
            case "diffindo", "petrificus_totalus", "incarcerous", "obliviate" -> 12;
            case "reducto", "serpensortia" -> 15;
            case "expecto_patronum", "bombarda" -> 20;
            case "imperio", "crucio", "sectumsempra" -> 25;
            case "avada_kedavra" -> 30;
            case "ascendio", "descendo" -> 5;
            case "muffliato", "conjunctivitis" -> 6;
            case "tarantallegra", "geminio", "furnunculus", "locomotor_mortis" -> 8;
            case "immobulus", "defodio" -> 10;
            case "vulnera_sanentur", "lumos_solem" -> 12;
            case "protego_maxima", "confringo" -> 18;
            case "jurem_juices" -> 22;
            case "ardemonio" -> 28;
            default -> 5;
        };
    }

    // ---------------------------------------------------------------- helpers

    private static String curId = "";

    private static void add(String id, String name, Cast c) {
        MAP.put(id, new Spell(id, name, (w, p) -> {
            curId = id;
            c.run(w, p);
        }));
    }

    public static Vector3f rgb(int c) {
        return new Vector3f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f);
    }

    /** Colore magico dell'incantesimo (usato da scie, particelle e libro). */
    public static int color(String id) {
        return switch (id) {
            case "stupefy", "expelliarmus", "incendio", "confringo", "ardemonio", "bombarda" -> 0xFF4020;
            case "reducto", "expulso" -> 0xFF9A30;
            case "crucio" -> 0xE01020;
            case "sectumsempra" -> 0xA00018;
            case "avada_kedavra", "serpensortia", "orchideous", "furnunculus" -> 0x30FF40;
            case "glacius", "aguamenti", "protego", "protego_maxima", "impedimenta", "immobulus",
                 "locomotor_mortis", "petrificus_totalus" -> 0x40B8FF;
            case "imperio", "confundo", "obliviate", "levicorpus", "tarantallegra", "rictusempra" -> 0xB050FF;
            case "jurem_juices" -> 0x8A2BE2;
            case "accio", "flipendo", "depulso", "descendo", "wingardium_leviosa", "episkey",
                 "vulnera_sanentur", "expecto_patronum", "lumos", "lumos_maxima", "lumos_solem",
                 "nox", "ascendio" -> 0xFFE070;
            default -> 0xE8E8FF;
        };
    }

    /** Punta della bacchetta (mano principale). */
    public static Vec3d tipPos(ServerPlayerEntity p) {
        Vec3d look = p.getRotationVec(1f);
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0));
        right = right.lengthSquared() < 1.0E-4 ? new Vec3d(1, 0, 0) : right.normalize();
        double side = p.getMainArm() == Arm.RIGHT ? 1 : -1;
        return p.getEyePos().add(look.multiply(0.9)).add(right.multiply(0.3 * side)).add(0, -0.3, 0);
    }

    /** Anelli luminosi attorno al lanciatore. */
    private static void halo(ServerWorld w, ServerPlayerEntity p) {
        ParticleEffect d = new DustParticleEffect(rgb(color(curId)), 1.4f);
        for (int ring = 0; ring < 4; ring++) {
            double r = 0.6 + ring * 0.6;
            double y = p.getY() + 0.1 + ring * 0.55;
            for (int i = 0; i < 20; i++) {
                double a = i * Math.PI * 2 / 20;
                w.spawnParticles(d, p.getX() + Math.cos(a) * r, y, p.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }
    }

    private static void msg(ServerPlayerEntity p, String t) { p.sendMessage(Text.literal(t), true); }

    private static void bolt(ServerWorld w, ServerPlayerEntity p, ParticleEffect accent) {
        Vec3d start = tipPos(p);
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1f);
        Vec3d impact = eye.add(look.multiply(RANGE));
        Entity e = entityTarget(p, RANGE);
        if (e != null) {
            impact = e.getPos().add(0, e.getHeight() / 2, 0);
        } else {
            BlockHitResult b = blockTarget(p, RANGE, false);
            if (b != null) impact = b.getPos();
        }
        Vec3d d = impact.subtract(start);
        if (d.length() < 0.5) {
            impact = eye.add(look.multiply(2));
            d = impact.subtract(start);
        }
        Trails.launch(w, start, d.normalize(), d.length(), color(curId), accent);
        w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.PLAYERS, 1f, 1.2f);
    }

    private static BlockHitResult blockTarget(ServerPlayerEntity p, double r, boolean fluids) {
        HitResult h = p.raycast(r, 1f, fluids);
        return h.getType() == HitResult.Type.BLOCK ? (BlockHitResult) h : null;
    }

    private static Entity entityTarget(ServerPlayerEntity p, double r) {
        Vec3d s = p.getEyePos();
        Vec3d l = p.getRotationVec(1f);
        Vec3d e = s.add(l.multiply(r));
        Box box = p.getBoundingBox().stretch(l.multiply(r)).expand(1.0);
        EntityHitResult h = ProjectileUtil.raycast(p, s, e, box,
            en -> !en.isSpectator() && (en.canHit() || en instanceof ItemEntity), r * r);
        if (h == null) return null;
        BlockHitResult b = blockTarget(p, r, false);
        if (b != null && b.getPos().squaredDistanceTo(s) < h.getPos().squaredDistanceTo(s)) return null;
        return h.getEntity();
    }

    private static LivingEntity targetOrSelf(ServerPlayerEntity p) {
        Entity e = entityTarget(p, RANGE);
        return e instanceof LivingEntity l ? l : p;
    }

    private static Vec3d aim(ServerPlayerEntity p) {
        Entity e = entityTarget(p, RANGE);
        if (e != null) return e.getPos().add(0, e.getHeight() / 2, 0);
        BlockHitResult b = blockTarget(p, RANGE, false);
        if (b != null) return b.getPos();
        return p.getEyePos().add(p.getRotationVec(1f).multiply(RANGE));
    }

    private static void push(Entity t, Vec3d dir, double power, double up) {
        Vec3d v = dir.normalize().multiply(power).add(0, up, 0);
        t.setVelocity(v);
        t.velocityModified = true;
        if (t instanceof ServerPlayerEntity sp) {
            sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(t));
        }
    }

    private static Vec3d dirFrom(Entity from, Entity to) { return to.getPos().subtract(from.getPos()); }

    private static void hurt(ServerWorld w, ServerPlayerEntity p, LivingEntity t, float amount) {
        t.damage(w.getDamageSources().indirectMagic(p, p), amount);
    }

    private static void fx(LivingEntity e, StatusEffect f, int ticks, int amp) {
        e.addStatusEffect(new StatusEffectInstance(f, ticks, amp));
    }

    private static void burst(ServerWorld w, Entity e, ParticleEffect pe, int n) {
        w.spawnParticles(pe, e.getX(), e.getBodyY(0.5), e.getZ(), n, 0.4, 0.6, 0.4, 0.05);
    }

    private static void boom(ServerWorld w, ServerPlayerEntity p, float power, World.ExplosionSourceType type) {
        Vec3d a = aim(p);
        w.createExplosion(p, a.x, a.y, a.z, power, type);
    }

    /** Incantesimo che colpisce un essere vivente puntato. */
    private static void target(String id, String name, ParticleEffect pe, OnTarget a) {
        add(id, name, (w, p) -> {
            bolt(w, p, pe);
            Entity e = entityTarget(p, RANGE);
            if (e instanceof LivingEntity t) {
                burst(w, t, pe, 15);
                a.run(w, p, t);
            } else {
                msg(p, "Nessun bersaglio");
            }
        });
    }

    /** Incantesimo che colpisce un blocco puntato. */
    private static void block(String id, String name, ParticleEffect pe, OnBlock a) {
        add(id, name, (w, p) -> {
            bolt(w, p, pe);
            BlockHitResult b = blockTarget(p, RANGE, false);
            if (b != null) a.run(w, p, b);
            else msg(p, "Nessun blocco");
        });
    }

    private static void setOpen(ServerWorld w, ServerPlayerEntity p, BlockHitResult h, boolean open) {
        BlockPos pos = h.getBlockPos();
        BlockState s = w.getBlockState(pos);
        Block b = s.getBlock();
        if (b instanceof DoorBlock d) {
            d.setOpen(p, w, s, pos, open);
        } else if ((b instanceof TrapdoorBlock || b instanceof FenceGateBlock) && s.contains(Properties.OPEN)) {
            w.setBlockState(pos, s.with(Properties.OPEN, open), 10);
        }
    }

    // --------------------------------------------------------------- incantesimi

    public static void init() {
        // ---- Luce e utilità
        add("lumos", "Lumos", (w, p) -> {
            Lumos.set(p, true);
            Vec3d t = tipPos(p);
            w.spawnParticles(ParticleTypes.END_ROD, t.x, t.y, t.z, 12, 0.08, 0.08, 0.08, 0.02);
        });
        add("nox", "Nox", (w, p) -> {
            Lumos.set(p, false);
            Vec3d t = tipPos(p);
            w.spawnParticles(ParticleTypes.SMOKE, t.x, t.y, t.z, 8, 0.05, 0.05, 0.05, 0.01);
        });
        add("lumos_maxima", "Lumos Maxima", (w, p) -> {
            w.spawnParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 80, 3, 1.5, 3, 0.05);
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(20), x -> x != p)) {
                fx(e, StatusEffects.GLOWING, 400, 0);
            }
        });
        add("fumos", "Fumos", (w, p) -> {
            w.spawnParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 150, 3, 1.5, 3, 0.02);
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(8), x -> x != p)) {
                fx(e, StatusEffects.BLINDNESS, 100, 0);
            }
        });

        // ---- Difesa e cura
        add("protego", "Protego", (w, p) -> {
            fx(p, StatusEffects.RESISTANCE, 200, 3);
            fx(p, StatusEffects.ABSORPTION, 200, 2);
            halo(w, p);
            w.spawnParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1, p.getZ(), 80, 0.8, 1, 0.8, 0.5);
        });
        add("expecto_patronum", "Expecto Patronum", (w, p) -> {
            w.spawnParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 150, 2, 1.5, 2, 0.05);
            halo(w, p);
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(10), x -> x != p)) {
                if (e instanceof Monster) {
                    fx(e, StatusEffects.WEAKNESS, 200, 1);
                    push(e, dirFrom(p, e), 1.2, 0.3);
                } else if (e instanceof PlayerEntity) {
                    fx(e, StatusEffects.REGENERATION, 200, 1);
                }
            }
            fx(p, StatusEffects.REGENERATION, 200, 1);
            fx(p, StatusEffects.RESISTANCE, 200, 1);
        });
        add("episkey", "Episkey", (w, p) -> {
            LivingEntity t = targetOrSelf(p);
            t.heal(8f);
            burst(w, t, ParticleTypes.HAPPY_VILLAGER, 20);
        });
        add("finite_incantatem", "Finite Incantatem", (w, p) -> {
            LivingEntity t = targetOrSelf(p);
            t.clearStatusEffects();
            burst(w, t, ParticleTypes.ENCHANT, 25);
        });
        add("reparo", "Reparo", (w, p) -> {
            ItemStack s = p.getOffHandStack();
            if (s.isDamageable()) {
                s.setDamage(0);
                msg(p, "Reparo! Oggetto riparato");
            } else {
                msg(p, "Tieni l'oggetto da riparare nella mano secondaria");
            }
        });

        // ---- Evocazioni e trasfigurazioni
        add("avis", "Avis", (w, p) -> {
            for (int i = 0; i < 5; i++) {
                EntityType.PARROT.spawn(w, p.getBlockPos().up(2), SpawnReason.MOB_SUMMONED);
            }
        });
        add("serpensortia", "Serpensortia", (w, p) -> {
            bolt(w, p, ParticleTypes.SOUL);
            MobEntity m = EntityType.CAVE_SPIDER.spawn(w, BlockPos.ofFloored(aim(p)), SpawnReason.MOB_SUMMONED);
            Entity t = entityTarget(p, RANGE);
            if (m != null && t instanceof LivingEntity le) m.setTarget(le);
        });
        block("orchideous", "Orchideous", ParticleTypes.HAPPY_VILLAGER, (w, p, h) -> {
            Block[] flowers = {Blocks.POPPY, Blocks.DANDELION, Blocks.BLUE_ORCHID, Blocks.ALLIUM,
                Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY};
            BlockPos o = h.getBlockPos().offset(h.getSide());
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos q = o.add(dx, 0, dz);
                    BlockState s = flowers[w.random.nextInt(flowers.length)].getDefaultState();
                    if (w.getBlockState(q).isAir() && s.canPlaceAt(w, q)) w.setBlockState(q, s);
                }
            }
        });

        // ---- Porte
        block("alohomora", "Alohomora", ParticleTypes.ENCHANTED_HIT, (w, p, h) -> setOpen(w, p, h, true));
        block("colloportus", "Colloportus", ParticleTypes.ENCHANTED_HIT, (w, p, h) -> setOpen(w, p, h, false));

        // ---- Elementi
        add("aguamenti", "Aguamenti", (w, p) -> {
            bolt(w, p, ParticleTypes.SPLASH);
            Entity e = entityTarget(p, RANGE);
            if (e != null) {
                e.extinguish();
                return;
            }
            BlockHitResult b = blockTarget(p, RANGE, false);
            if (b != null) {
                BlockPos q = b.getBlockPos().offset(b.getSide());
                if (w.getBlockState(q).isAir()) w.setBlockState(q, Blocks.WATER.getDefaultState());
            }
        });
        add("incendio", "Incendio", (w, p) -> {
            bolt(w, p, ParticleTypes.FLAME);
            Entity e = entityTarget(p, RANGE);
            if (e != null) {
                e.setOnFireFor(8);
                return;
            }
            BlockHitResult b = blockTarget(p, RANGE, false);
            if (b != null) {
                BlockPos q = b.getBlockPos().offset(b.getSide());
                BlockState fire = Blocks.FIRE.getDefaultState();
                if (w.getBlockState(q).isAir() && fire.canPlaceAt(w, q)) w.setBlockState(q, fire);
            }
        });
        add("glacius", "Glacius", (w, p) -> {
            bolt(w, p, ParticleTypes.SNOWFLAKE);
            Entity e = entityTarget(p, RANGE);
            if (e instanceof LivingEntity t) {
                fx(t, StatusEffects.SLOWNESS, 200, 3);
                t.setFrozenTicks(300);
                return;
            }
            BlockHitResult b = blockTarget(p, RANGE, true);
            if (b != null) {
                BlockPos pos = b.getBlockPos();
                Block bl = w.getBlockState(pos).getBlock();
                if (bl == Blocks.WATER) w.setBlockState(pos, Blocks.ICE.getDefaultState());
                else if (bl == Blocks.LAVA) w.setBlockState(pos, Blocks.OBSIDIAN.getDefaultState());
            }
        });

        // ---- Esplosioni
        add("expulso", "Expulso", (w, p) -> {
            bolt(w, p, ParticleTypes.ELECTRIC_SPARK);
            boom(w, p, 2.5f, World.ExplosionSourceType.NONE);
        });
        add("reducto", "Reducto", (w, p) -> {
            bolt(w, p, ParticleTypes.ELECTRIC_SPARK);
            boom(w, p, 2.5f, World.ExplosionSourceType.TNT);
        });
        add("bombarda", "Bombarda", (w, p) -> {
            bolt(w, p, ParticleTypes.FLAME);
            boom(w, p, 5f, World.ExplosionSourceType.TNT);
        });

        // ---- Movimento
        add("accio", "Accio", (w, p) -> {
            bolt(w, p, ParticleTypes.WITCH);
            Entity e = entityTarget(p, RANGE);
            if (e == null) {
                msg(p, "Nessun bersaglio");
                return;
            }
            push(e, p.getEyePos().subtract(e.getPos()), 1.3, 0.2);
        });
        target("depulso", "Depulso", ParticleTypes.CRIT, (w, p, t) -> push(t, dirFrom(p, t), 2.2, 0.4));
        target("flipendo", "Flipendo", ParticleTypes.CRIT, (w, p, t) -> {
            hurt(w, p, t, 2f);
            push(t, dirFrom(p, t), 1.6, 0.3);
        });
        target("wingardium_leviosa", "Wingardium Leviosa", ParticleTypes.END_ROD,
            (w, p, t) -> fx(t, StatusEffects.LEVITATION, 100, 1));
        target("levicorpus", "Levicorpus", ParticleTypes.END_ROD, (w, p, t) -> {
            fx(t, StatusEffects.LEVITATION, 80, 0);
            fx(t, StatusEffects.SLOWNESS, 80, 2);
        });

        // ---- Controllo e maledizioni minori
        target("expelliarmus", "Expelliarmus", ParticleTypes.CRIT, (w, p, t) -> {
            ItemStack s = t.getMainHandStack();
            if (!s.isEmpty()) {
                t.dropStack(s.copy());
                t.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            push(t, dirFrom(p, t), 1.2, 0.2);
        });
        target("stupefy", "Stupefy", ParticleTypes.ELECTRIC_SPARK, (w, p, t) -> {
            hurt(w, p, t, 2f);
            fx(t, StatusEffects.SLOWNESS, 100, 9);
            fx(t, StatusEffects.WEAKNESS, 100, 1);
        });
        target("petrificus_totalus", "Petrificus Totalus", ParticleTypes.ENCHANTED_HIT, (w, p, t) -> {
            fx(t, StatusEffects.SLOWNESS, 200, 6);
            fx(t, StatusEffects.JUMP_BOOST, 200, 128);
            fx(t, StatusEffects.WEAKNESS, 200, 1);
        });
        target("impedimenta", "Impedimenta", ParticleTypes.SOUL, (w, p, t) -> fx(t, StatusEffects.SLOWNESS, 100, 3));
        target("incarcerous", "Incarcerous", ParticleTypes.ENCHANTED_HIT, (w, p, t) -> {
            fx(t, StatusEffects.SLOWNESS, 200, 6);
            BlockPos pos = t.getBlockPos();
            if (w.getBlockState(pos).isAir()) w.setBlockState(pos, Blocks.COBWEB.getDefaultState());
        });
        target("confundo", "Confundo", ParticleTypes.NOTE, (w, p, t) -> {
            fx(t, StatusEffects.NAUSEA, 200, 0);
            fx(t, StatusEffects.BLINDNESS, 60, 0);
            if (t instanceof MobEntity m) m.setTarget(null);
        });
        target("obliviate", "Obliviate", ParticleTypes.ENCHANT, (w, p, t) -> {
            if (t instanceof MobEntity m) m.setTarget(null);
            t.setAttacker(null);
            fx(t, StatusEffects.NAUSEA, 100, 0);
        });
        target("imperio", "Imperio", ParticleTypes.SOUL_FIRE_FLAME, (w, p, t) -> {
            if (t instanceof MobEntity m) {
                List<LivingEntity> others = w.getEntitiesByClass(LivingEntity.class,
                    m.getBoundingBox().expand(20), e -> e != m && e != p && e instanceof Monster);
                m.setTarget(others.isEmpty() ? null : others.get(0));
            } else {
                fx(t, StatusEffects.SLOWNESS, 100, 1);
                fx(t, StatusEffects.NAUSEA, 100, 0);
            }
        });
        target("rictusempra", "Rictusempra", ParticleTypes.NOTE, (w, p, t) -> {
            fx(t, StatusEffects.NAUSEA, 200, 0);
            fx(t, StatusEffects.SLOWNESS, 100, 1);
        });

        // ---- Maledizioni oscure e tagli
        target("diffindo", "Diffindo", ParticleTypes.CRIT, (w, p, t) -> hurt(w, p, t, 5f));
        target("crucio", "Crucio", ParticleTypes.DAMAGE_INDICATOR, (w, p, t) -> {
            hurt(w, p, t, 3f);
            fx(t, StatusEffects.NAUSEA, 200, 0);
            fx(t, StatusEffects.WEAKNESS, 200, 1);
        });
        target("sectumsempra", "Sectumsempra", ParticleTypes.DAMAGE_INDICATOR, (w, p, t) -> {
            hurt(w, p, t, 8f);
            fx(t, StatusEffects.WITHER, 60, 1);
        });
        target("avada_kedavra", "Avada Kedavra", ParticleTypes.SOUL_FIRE_FLAME, (w, p, t) -> hurt(w, p, t, 1000f));

        // ---- Nuovi incantesimi
        add("ascendio", "Ascendio", (w, p) -> {
            w.spawnParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 30, 0.4, 0.1, 0.4, 0.05);
            push(p, p.getRotationVec(1f), 0.4, 1.0);
            fx(p, StatusEffects.SLOW_FALLING, 120, 0);
            halo(w, p);
        });
        target("descendo", "Descendo", ParticleTypes.CRIT, (w, p, t) -> {
            hurt(w, p, t, 3f);
            push(t, new Vec3d(0, -1, 0), 2.0, 0);
        });
        add("immobulus", "Immobulus", (w, p) -> {
            halo(w, p);
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(12), x -> x != p)) {
                fx(e, StatusEffects.SLOWNESS, 100, 9);
                burst(w, e, ParticleTypes.ENCHANTED_HIT, 10);
            }
        });
        target("tarantallegra", "Tarantallegra", ParticleTypes.NOTE, (w, p, t) -> {
            fx(t, StatusEffects.JUMP_BOOST, 150, 4);
            fx(t, StatusEffects.NAUSEA, 150, 0);
        });
        add("vulnera_sanentur", "Vulnera Sanentur", (w, p) -> {
            LivingEntity t = targetOrSelf(p);
            t.heal(14f);
            fx(t, StatusEffects.REGENERATION, 100, 2);
            burst(w, t, ParticleTypes.HAPPY_VILLAGER, 30);
        });
        add("protego_maxima", "Protego Maxima", (w, p) -> {
            halo(w, p);
            fx(p, StatusEffects.RESISTANCE, 300, 2);
            fx(p, StatusEffects.ABSORPTION, 300, 3);
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(10), x -> x != p)) {
                if (e instanceof PlayerEntity) {
                    fx(e, StatusEffects.RESISTANCE, 300, 2);
                    fx(e, StatusEffects.ABSORPTION, 300, 3);
                } else if (e instanceof Monster) {
                    push(e, dirFrom(p, e), 1.5, 0.3);
                }
            }
        });
        add("lumos_solem", "Lumos Solem", (w, p) -> {
            halo(w, p);
            w.spawnParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 200, 4, 2, 4, 0.1);
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(14), x -> x != p)) {
                if (e.isUndead()) {
                    e.setOnFireFor(8);
                    hurt(w, p, e, 6f);
                }
            }
        });
        add("ardemonio", "Ardemonio", (w, p) -> {
            bolt(w, p, ParticleTypes.FLAME);
            Vec3d a = aim(p);
            BlockPos c = BlockPos.ofFloored(a);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (dx * dx + dz * dz > 9) continue;
                    for (int dy = -1; dy <= 1; dy++) {
                        BlockPos q = c.add(dx, dy, dz);
                        BlockState f = Blocks.FIRE.getDefaultState();
                        if (w.getBlockState(q).isAir() && f.canPlaceAt(w, q)) w.setBlockState(q, f);
                    }
                }
            }
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, new Box(c).expand(4), x -> x != p)) {
                e.setOnFireFor(10);
                hurt(w, p, e, 4f);
            }
            w.spawnParticles(ParticleTypes.FLAME, a.x, a.y + 1, a.z, 150, 2, 1.5, 2, 0.1);
            w.spawnParticles(ParticleTypes.LAVA, a.x, a.y + 1, a.z, 40, 2, 1, 2, 0.1);
        });
        add("geminio", "Geminio", (w, p) -> {
            bolt(w, p, ParticleTypes.ENCHANT);
            Entity e = entityTarget(p, RANGE);
            if (e instanceof ItemEntity ie) {
                w.spawnEntity(new ItemEntity(w, ie.getX(), ie.getY() + 0.3, ie.getZ(), ie.getStack().copy()));
                burst(w, ie, ParticleTypes.ENCHANT, 20);
            } else {
                msg(p, "Punta un oggetto a terra");
            }
        });
        block("defodio", "Defodio", ParticleTypes.CRIT, (w, p, h) -> {
            BlockPos c = h.getBlockPos();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos q = c.add(dx, dy, dz);
                        BlockState bs = w.getBlockState(q);
                        float hd = bs.getHardness(w, q);
                        if (!bs.isAir() && hd >= 0 && hd <= 30) w.breakBlock(q, true, p);
                    }
                }
            }
        });
        add("muffliato", "Muffliato", (w, p) -> {
            halo(w, p);
            for (MobEntity m : w.getEntitiesByClass(MobEntity.class, p.getBoundingBox().expand(12), x -> true)) {
                m.setTarget(null);
                burst(w, m, ParticleTypes.NOTE, 6);
            }
        });
        target("conjunctivitis", "Conjunctivitis", ParticleTypes.WITCH, (w, p, t) -> {
            fx(t, StatusEffects.BLINDNESS, 200, 0);
            hurt(w, p, t, 1f);
        });
        target("furnunculus", "Furnunculus", ParticleTypes.SPORE_BLOSSOM_AIR, (w, p, t) -> {
            fx(t, StatusEffects.POISON, 120, 1);
            hurt(w, p, t, 2f);
        });
        target("locomotor_mortis", "Locomotor Mortis", ParticleTypes.ENCHANTED_HIT, (w, p, t) -> {
            fx(t, StatusEffects.SLOWNESS, 200, 5);
            fx(t, StatusEffects.JUMP_BOOST, 200, 128);
        });
        add("confringo", "Confringo", (w, p) -> {
            bolt(w, p, ParticleTypes.FLAME);
            Vec3d a = aim(p);
            w.createExplosion(p, a.x, a.y, a.z, 3.5f, true, World.ExplosionSourceType.TNT);
        });
        add("jurem_juices", "Jurem Juices", (w, p) -> {
            bolt(w, p, ParticleTypes.WITCH);
            Vec3d a = aim(p);
            AreaEffectCloudEntity c = new AreaEffectCloudEntity(w, a.x, a.y, a.z);
            c.setOwner(p);
            c.setRadius(3.5f);
            c.setDuration(160);
            c.setColor(0x7B2FBE);
            c.setParticleType(ParticleTypes.WITCH);
            c.addEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 1));
            c.addEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 200, 0));
            c.addEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
            c.addEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 1));
            c.addEffect(new StatusEffectInstance(StatusEffects.WITHER, 40, 0));
            w.spawnEntity(c);
            Entity e = entityTarget(p, RANGE);
            if (e instanceof LivingEntity t) hurt(w, p, t, 6f);
            ParticleEffect d = new DustParticleEffect(rgb(0x8A2BE2), 2f);
            w.spawnParticles(d, a.x, a.y + 0.5, a.z, 60, 1.2, 0.6, 1.2, 0.05);
            w.spawnParticles(ParticleTypes.DRIPPING_OBSIDIAN_TEAR, a.x, a.y + 1.5, a.z, 30, 1.2, 0.5, 1.2, 0.0);
        });
    }
}
