package it.hpmod;

import java.util.HashMap;
import java.util.Map;

/** Categoria e descrizione di ogni incantesimo, usate dal libro. */
public final class SpellInfo {
    private static final Map<String, String[]> D = new HashMap<>();

    private SpellInfo() {}

    private static void i(String id, String cat, String desc) { D.put(id, new String[] {cat, desc}); }

    static {
        // Utilità
        i("lumos", "Utilità", "Accende una piccola luce sulla punta della bacchetta. Usa Nox per spegnerla.");
        i("nox", "Utilità", "Spegne la luce di Lumos.");
        i("lumos_maxima", "Utilità", "Un lampo di luce che illumina e rende visibili tutte le creature intorno a te.");
        i("fumos", "Utilità", "Una nube di fumo che acceca chi ti sta vicino.");
        i("avis", "Utilità", "Evoca uno stormo di uccelli.");
        i("orchideous", "Utilità", "Fa sbocciare fiori nel punto colpito.");
        i("alohomora", "Utilità", "Apre porte, botole e cancelli.");
        i("colloportus", "Utilità", "Chiude porte, botole e cancelli.");
        i("reparo", "Utilità", "Ripara l'oggetto tenuto nella mano secondaria.");
        i("aguamenti", "Utilità", "Fa scorrere acqua e spegne le fiamme.");
        i("accio", "Utilità", "Attira a te creature e oggetti.");
        i("ascendio", "Utilità", "Ti lancia in alto e ti fa cadere piano.");
        i("geminio", "Utilità", "Duplica l'oggetto a terra che stai puntando.");
        i("defodio", "Utilità", "Scava una piccola buca nel punto colpito.");
        i("muffliato", "Utilità", "Le creature intorno a te dimenticano di averti visto.");
        // Difesa
        i("protego", "Difesa", "Uno scudo che ti rende molto più resistente.");
        i("protego_maxima", "Difesa", "Uno scudo ampio: protegge i giocatori vicini e respinge i mostri.");
        i("expecto_patronum", "Difesa", "Il Patronus rigenera gli alleati e respinge i mostri.");
        i("episkey", "Difesa", "Cura le ferite leggere a te o a chi punti.");
        i("vulnera_sanentur", "Difesa", "Una guarigione potente con rigenerazione.");
        i("finite_incantatem", "Difesa", "Annulla tutti gli effetti su di te o sul bersaglio.");
        // Attacco
        i("incendio", "Attacco", "Dà fuoco al bersaglio o al blocco colpito.");
        i("glacius", "Attacco", "Congela il bersaglio, ghiaccia l'acqua e raffredda la lava.");
        i("expulso", "Attacco", "Una piccola esplosione che non rompe i blocchi.");
        i("reducto", "Attacco", "Un'esplosione che distrugge i blocchi.");
        i("bombarda", "Attacco", "Un'esplosione enorme.");
        i("confringo", "Attacco", "Un'esplosione di fuoco devastante.");
        i("ardemonio", "Attacco", "Una tempesta di fuoco maledetto che divora tutto.");
        i("stupefy", "Attacco", "Stordisce il bersaglio: lento, debole e ferito.");
        i("flipendo", "Attacco", "Colpisce e spinge indietro il bersaglio.");
        i("depulso", "Attacco", "Scaglia lontano il bersaglio.");
        i("descendo", "Attacco", "Schiaccia il bersaglio a terra.");
        i("diffindo", "Attacco", "Un taglio netto che ferisce il bersaglio.");
        i("serpensortia", "Attacco", "Evoca una creatura velenosa che attacca il bersaglio.");
        i("lumos_solem", "Attacco", "Un lampo di luce solare che brucia i non morti.");
        i("expelliarmus", "Attacco", "Disarma il bersaglio e lo spinge indietro.");
        i("furnunculus", "Attacco", "Riempie il bersaglio di foruncoli: veleno e dolore.");
        i("conjunctivitis", "Attacco", "Acceca il bersaglio.");
        i("jurem_juices", "Attacco", "Scaglia una fiala di succo di jurema, la pianta sacra dei riti brasiliani: "
            + "una nube viola che avvelena, stordisce e acceca chiunque la respiri.");
        // Controllo
        i("petrificus_totalus", "Controllo", "Paralizza il bersaglio.");
        i("impedimenta", "Controllo", "Rallenta il bersaglio.");
        i("incarcerous", "Controllo", "Imprigiona il bersaglio in una rete di corde.");
        i("immobulus", "Controllo", "Blocca sul posto tutte le creature vicine.");
        i("locomotor_mortis", "Controllo", "Blocca le gambe del bersaglio.");
        i("tarantallegra", "Controllo", "Costringe il bersaglio a saltare e barcollare senza controllo.");
        i("wingardium_leviosa", "Controllo", "Fa levitare il bersaglio.");
        i("levicorpus", "Controllo", "Solleva il bersaglio a testa in giù.");
        i("confundo", "Controllo", "Confonde il bersaglio e gli fa perdere l'obiettivo.");
        i("obliviate", "Controllo", "Cancella la memoria: il bersaglio dimentica chi attaccare.");
        i("rictusempra", "Controllo", "Il solletico magico: il bersaglio barcolla.");
        i("imperio", "Controllo", "Prende il controllo di un mostro e lo scaglia contro altri nemici.");
        // Oscuri
        i("crucio", "Oscuri", "Una maledizione che causa dolore atroce.");
        i("sectumsempra", "Oscuri", "Tagli profondi che sanguinano.");
        i("avada_kedavra", "Oscuri", "La maledizione che uccide all'istante.");
    }

    public static String category(String id) {
        String[] x = D.get(id);
        return x == null ? "Utilità" : x[0];
    }

    public static String desc(String id) {
        String[] x = D.get(id);
        return x == null ? "" : x[1];
    }
}
