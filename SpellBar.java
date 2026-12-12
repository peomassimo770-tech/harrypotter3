package it.hpmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** Barra rapida degli incantesimi: copre l'hotbar quando è attiva. */
public final class SpellBar {
    private SpellBar() {}

    private static String abbr(String name) {
        String[] parts = name.split(" ");
        if (parts.length > 1) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length && i < 3; i++) sb.append(parts[i].charAt(0));
            return sb.toString().toUpperCase();
        }
        return name.substring(0, Math.min(3, name.length())).toUpperCase();
    }

    public static void render(DrawContext ctx, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!ClientData.spellBar || mc.player == null || mc.options.hudHidden || mc.player.isSpectator()) return;

        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        int x = w / 2 - 91;
        int y = h - 22;
        TextRenderer tr = mc.textRenderer;

        // copre completamente l'hotbar normale
        ctx.fillGradient(x - 1, y - 1, x + 183, y + 23, 0xFF1A1024, 0xFF0B0614);
        ctx.drawBorder(x - 1, y - 1, 184, 24, 0xFFD4AF37);

        String held = "";
        ItemStack st = mc.player.getMainHandStack();
        if (!(st.getItem() instanceof WandItem)) st = mc.player.getOffHandStack();
        if (st.getItem() instanceof WandItem) held = WandItem.getSpellId(st);

        for (int i = 0; i < 9; i++) {
            int sx = x + 1 + i * 20;
            int sy = y + 1;
            String id = ClientData.slots[i];
            ctx.fill(sx, sy, sx + 20, sy + 20, 0x55000000);
            if (id != null && Spells.get(id) != null) {
                int col = Spells.color(id);
                ctx.fillGradient(sx + 2, sy + 2, sx + 18, sy + 18, 0xFF000000 | col, 0xFF000000 | ((col >> 1) & 0x7F7F7F));
                ctx.getMatrices().push();
                ctx.getMatrices().translate(sx + 4f, sy + 9f, 0f);
                ctx.getMatrices().scale(0.75f, 0.75f, 1f);
                ctx.drawText(tr, abbr(Spells.get(id).name()), 0, 0, 0xFFFFFFFF, true);
                ctx.getMatrices().pop();
                if (id.equals(held)) ctx.drawBorder(sx, sy, 20, 20, 0xFFFFFFFF);
            }
            ctx.getMatrices().push();
            ctx.getMatrices().translate(sx + 3f, sy + 3f, 0f);
            ctx.getMatrices().scale(0.6f, 0.6f, 1f);
            ctx.drawText(tr, String.valueOf(i + 1), 0, 0, 0xFFCCCCCC, true);
            ctx.getMatrices().pop();
        }

        Spells.Spell cur = held.isEmpty() ? null : Spells.get(held);
        Text label = cur != null
            ? Text.literal(cur.name())
            : Text.literal("Barra incantesimi - tieni la bacchetta e premi 1-9");
        int col = cur != null ? (0xFF000000 | Spells.color(held)) : 0xFFAAAAAA;
        ctx.drawCenteredTextWithShadow(tr, label, w / 2, h - 64, col);
    }
}
