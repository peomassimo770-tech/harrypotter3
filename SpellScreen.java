package it.hpmod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/** Libro degli incantesimi: pagina a parte con categorie, lista, dettagli e sblocco con l'esperienza. */
public class SpellScreen extends Screen {
    private static final String[] CATS = {"Tutti", "Attacco", "Difesa", "Utilità", "Controllo", "Oscuri"};
    private static final int ROW_H = 18;

    private int cat = 0;
    private int scroll = 0;
    private String sel = "";
    private int px, py, pw, ph, listX, listY, listW, rows, detailX, detailW;

    public SpellScreen() {
        super(Text.literal("Libro degli incantesimi"));
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            ItemStack main = mc.player.getMainHandStack();
            if (main.getItem() instanceof WandItem) ClientData.selected = WandItem.getSpellId(main);
        }
        sel = ClientData.selected.isEmpty() ? "lumos" : ClientData.selected;
    }

    private List<Spells.Spell> filtered() {
        List<Spells.Spell> r = new ArrayList<>();
        for (Spells.Spell s : Spells.all()) {
            if (cat == 0 || SpellInfo.category(s.id()).equals(CATS[cat])) r.add(s);
        }
        return r;
    }

    private boolean isUnlocked(String id) {
        return Spells.cost(id) == 0 || ClientData.unlocked.contains(id);
    }

    public void refresh() {
        this.clearChildren();
        this.init();
    }

    private int[] tabW() {
        int[] w = new int[CATS.length];
        for (int i = 0; i < CATS.length; i++) w[i] = textRenderer.getWidth(CATS[i]) + 14;
        return w;
    }

    private int tabX(int i) {
        int x = px + 10;
        int[] w = tabW();
        for (int j = 0; j < i; j++) x += w[j] + 3;
        return x;
    }

    @Override
    protected void init() {
        pw = Math.min(width - 16, 380);
        ph = Math.min(height - 16, 232);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        listX = px + 10;
        listY = py + 54;
        listW = 150;
        rows = Math.max(1, (ph - 54 - 12) / ROW_H);
        detailX = listX + listW + 14;
        detailW = px + pw - 10 - detailX;

        int max = Math.max(0, filtered().size() - rows);
        scroll = Math.max(0, Math.min(scroll, max));

        boolean un = isUnlocked(sel);
        boolean equipped = sel.equals(ClientData.selected);
        Text label = un
            ? Text.literal(equipped ? "Equipaggiata" : "Equipaggia")
            : Text.literal("Sblocca - " + Spells.cost(sel) + " livelli");
        ButtonWidget act = ButtonWidget.builder(label, b -> act())
            .dimensions(detailX, py + ph - 32, detailW, 20).build();
        act.active = !(un && equipped) && (un || ClientData.level >= Spells.cost(sel));
        addDrawableChild(act);

        if (un) {
            int bw = (detailW - 8) / 9;
            for (int i = 0; i < 9; i++) {
                final int slot = i;
                boolean here = sel.equals(ClientData.slots[i]);
                addDrawableChild(ButtonWidget.builder(
                        Text.literal(here ? "[" + (i + 1) + "]" : String.valueOf(i + 1)),
                        b -> {
                            ClientData.assign(slot, sel);
                            refresh();
                        })
                    .dimensions(detailX + 4 + i * bw, py + ph - 46, bw - 1, 12).build());
            }
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("X"), b -> close())
            .dimensions(px + pw - 22, py + 6, 16, 16).build());
    }

    private void act() {
        PacketByteBuf b = PacketByteBufs.create();
        b.writeString(sel);
        if (isUnlocked(sel)) {
            ClientData.selected = sel;
            ClientPlayNetworking.send(HarryPotterMod.SELECT, b);
        } else {
            ClientPlayNetworking.send(HarryPotterMod.UNLOCK, b);
        }
        refresh();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0) {
            int[] tw = tabW();
            for (int i = 0; i < CATS.length; i++) {
                int x = tabX(i);
                if (mx >= x && mx < x + tw[i] && my >= py + 30 && my < py + 46) {
                    cat = i;
                    scroll = 0;
                    List<Spells.Spell> l = filtered();
                    if (!l.isEmpty() && l.stream().noneMatch(s -> s.id().equals(sel))) sel = l.get(0).id();
                    refresh();
                    return true;
                }
            }
            List<Spells.Spell> list = filtered();
            for (int i = 0; i < rows; i++) {
                int idx = scroll + i;
                if (idx >= list.size()) break;
                int y = listY + i * ROW_H;
                if (mx >= listX && mx < listX + listW && my >= y && my < y + ROW_H - 1) {
                    sel = list.get(idx).id();
                    refresh();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        int max = Math.max(0, filtered().size() - rows);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(amount)));
        return true;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx);
        long now = System.currentTimeMillis();
        double t = now / 400.0;

        // ---- pannello
        ctx.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, 0xAA000000);
        ctx.fillGradient(px, py, px + pw, py + ph, 0xFF2A1B3D, 0xFF120A1E);
        ctx.drawBorder(px, py, pw, ph, 0xFFD4AF37);
        ctx.drawBorder(px + 3, py + 3, pw - 6, ph - 6, 0x66D4AF37);
        for (int i = 0; i < 28; i++) {
            int sx = px + 5 + (i * 53) % (pw - 10);
            int sy = py + 5 + (i * 97) % (ph - 10);
            int a = (int) (40 + 60 * (0.5 + 0.5 * Math.sin(now / 500.0 + i)));
            ctx.fill(sx, sy, sx + 1, sy + 1, (a << 24) | 0xFFFFFF);
        }

        // ---- titolo e livelli
        ctx.drawCenteredTextWithShadow(textRenderer,
            Text.literal("Libro degli Incantesimi").formatted(Formatting.GOLD, Formatting.BOLD),
            px + pw / 2, py + 10, 0xFFD700);
        ctx.drawText(textRenderer, "Livelli: " + ClientData.level, px + 12, py + 12, 0xFF55FF55, true);

        // ---- categorie
        int[] tw = tabW();
        for (int i = 0; i < CATS.length; i++) {
            int x = tabX(i);
            boolean on = i == cat;
            boolean hov = mx >= x && mx < x + tw[i] && my >= py + 30 && my < py + 46;
            if (on) ctx.fillGradient(x, py + 30, x + tw[i], py + 46, 0xFFD4AF37, 0xFF8A6A1E);
            else ctx.fill(x, py + 30, x + tw[i], py + 46, hov ? 0x66FFFFFF : 0x44000000);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(CATS[i]), x + tw[i] / 2, py + 34,
                on ? 0xFF1A1020 : 0xFFE8D8A8);
        }

        // ---- lista incantesimi
        List<Spells.Spell> list = filtered();
        for (int i = 0; i < rows; i++) {
            int idx = scroll + i;
            if (idx >= list.size()) break;
            Spells.Spell s = list.get(idx);
            int y = listY + i * ROW_H;
            boolean hov = mx >= listX && mx < listX + listW && my >= y && my < y + ROW_H - 1;
            boolean isSel = s.id().equals(sel);
            int col = Spells.color(s.id());
            boolean un = isUnlocked(s.id());
            if (isSel) ctx.fillGradient(listX, y, listX + listW, y + ROW_H - 1, (0x88 << 24) | col, (0x22 << 24) | col);
            else ctx.fill(listX, y, listX + listW, y + ROW_H - 1, hov ? 0x33FFFFFF : 0x22000000);
            ctx.fill(listX, y, listX + 3, y + ROW_H - 1, 0xFF000000 | col);
            ctx.drawText(textRenderer, s.name(), listX + 7, y + 5, un ? 0xFFFFFFFF : 0xFF9A9AAA, true);
            String right = un ? "OK" : String.valueOf(Spells.cost(s.id()));
            int rc = un ? 0xFF55FF55 : (ClientData.level >= Spells.cost(s.id()) ? 0xFFFFD700 : 0xFFFF6060);
            ctx.drawText(textRenderer, right, listX + listW - textRenderer.getWidth(right) - 5, y + 5, rc, true);
        }
        if (list.size() > rows) {
            int trackH = rows * ROW_H;
            int thumbH = Math.max(10, trackH * rows / list.size());
            int thumbY = listY + (trackH - thumbH) * scroll / Math.max(1, list.size() - rows);
            ctx.fill(listX + listW + 3, listY, listX + listW + 6, listY + trackH, 0x44000000);
            ctx.fill(listX + listW + 3, thumbY, listX + listW + 6, thumbY + thumbH, 0xFFD4AF37);
        }

        // ---- dettagli
        Spells.Spell cur = Spells.get(sel);
        if (cur != null) {
            int col = Spells.color(sel);
            int top = listY;
            ctx.fillGradient(detailX - 4, top, detailX + detailW + 4, py + ph - 8, 0x66000000, 0x33000000);
            ctx.drawBorder(detailX - 4, top, detailW + 8, py + ph - 8 - top, (0xAA << 24) | col);

            int cx = detailX + detailW - 24;
            int cy = top + 26;
            int pulse = (int) (9 + Math.sin(t) * 2);
            ctx.fill(cx - pulse, cy - pulse, cx + pulse, cy + pulse, (0x33 << 24) | col);
            ctx.fill(cx - 6, cy - 6, cx + 6, cy + 6, (0x88 << 24) | col);
            ctx.fill(cx - 3, cy - 3, cx + 3, cy + 3, 0xFFFFFFFF);
            for (int k = 0; k < 6; k++) {
                double a = t * 1.5 + k * Math.PI / 3;
                int ox = (int) (Math.cos(a) * 16);
                int oy = (int) (Math.sin(a) * 16);
                ctx.fill(cx + ox - 1, cy + oy - 1, cx + ox + 1, cy + oy + 1, 0xFF000000 | col);
            }

            ctx.getMatrices().push();
            ctx.getMatrices().translate(detailX + 4f, top + 6f, 0f);
            ctx.getMatrices().scale(1.4f, 1.4f, 1f);
            ctx.drawText(textRenderer, cur.name(), 0, 0, 0xFF000000 | col, true);
            ctx.getMatrices().pop();

            ctx.drawText(textRenderer, SpellInfo.category(sel), detailX + 4, top + 24, 0xFFAAAAAA, true);

            List<OrderedText> lines = textRenderer.wrapLines(StringVisitable.plain(SpellInfo.desc(sel)), detailW - 8);
            int y = top + 42;
            for (OrderedText l : lines) {
                if (y > py + ph - 82) break;
                ctx.drawText(textRenderer, l, detailX + 4, y, 0xFFEEEEEE, true);
                y += 10;
            }

            boolean un = isUnlocked(sel);
            String st;
            int sc;
            if (un) {
                st = sel.equals(ClientData.selected) ? "Equipaggiata" : "Sbloccata";
                sc = 0xFF55FF55;
            } else {
                int c = Spells.cost(sel);
                st = "Costo: " + c + " livelli" + (ClientData.level >= c ? "" : " (ti mancano " + (c - ClientData.level) + ")");
                sc = ClientData.level >= c ? 0xFFFFD700 : 0xFFFF6060;
            }
            ctx.drawText(textRenderer, st, detailX + 4, py + ph - 72, sc, true);
            if (un) {
                ctx.drawText(textRenderer, "Slot barra rapida (tasto V):", detailX + 4, py + ph - 58, 0xFFAAAAAA, true);
            }
        }

        super.render(ctx, mx, my, delta);
    }
}
