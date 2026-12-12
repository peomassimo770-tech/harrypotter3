package it.hpmod;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Dati lato client: sblocchi ricevuti dal server e barra rapida degli incantesimi. */
public final class ClientData {
    public static int level = 0;
    public static Set<String> unlocked = new HashSet<>();
    public static String selected = "";

    /** true = al posto dell'hotbar si vede la barra degli incantesimi. */
    public static boolean spellBar = false;
    public static final String[] slots = new String[9];
    public static boolean slotsEdited = false;

    private ClientData() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("hpmod_slots.txt");
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            List<String> l = Files.readAllLines(f);
            if (l.isEmpty()) return;
            slotsEdited = l.get(0).trim().equals("1");
            for (int i = 0; i < 9 && i + 1 < l.size(); i++) {
                String s = l.get(i + 1).trim();
                slots[i] = (s.isEmpty() || Spells.get(s) == null) ? null : s;
            }
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            List<String> l = new ArrayList<>();
            l.add(slotsEdited ? "1" : "0");
            for (String s : slots) l.add(s == null ? "" : s);
            Files.write(file(), l);
        } catch (Exception ignored) {
        }
    }

    public static void assign(int slot, String id) {
        for (int k = 0; k < 9; k++) {
            if (id.equals(slots[k])) slots[k] = null;
        }
        slots[slot] = id;
        slotsEdited = true;
        save();
    }

    /** Finché non personalizzi la barra, riempie gli slot liberi con gli incantesimi sbloccati. */
    public static void autoFill() {
        if (slotsEdited) return;
        boolean changed = false;
        for (Spells.Spell s : Spells.all()) {
            boolean un = Spells.cost(s.id()) == 0 || unlocked.contains(s.id());
            if (!un) continue;
            boolean present = false;
            for (String x : slots) {
                if (s.id().equals(x)) present = true;
            }
            if (present) continue;
            for (int k = 0; k < 9; k++) {
                if (slots[k] == null) {
                    slots[k] = s.id();
                    changed = true;
                    break;
                }
            }
        }
        if (changed) save();
    }
}
