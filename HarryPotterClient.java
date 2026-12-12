package it.hpmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class HarryPotterClient implements ClientModInitializer {
    public static KeyBinding MENU_KEY;
    public static KeyBinding BAR_KEY;

    @Override
    public void onInitializeClient() {
        MENU_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.hpmod.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.hpmod"));
        BAR_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.hpmod.bar", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.hpmod"));

        ClientData.load();
        WandItem.openMenu = HarryPotterClient::openMenu;

        // All'inizio del tick, prima che Minecraft legga i tasti 1-9: se la barra incantesimi è attiva li prendiamo noi.
        ClientTickEvents.START_CLIENT_TICK.register(HarryPotterClient::onStartTick);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (MENU_KEY.wasPressed()) openMenu();
        });

        HudRenderCallback.EVENT.register(SpellBar::render);

        ClientPlayNetworking.registerGlobalReceiver(HarryPotterMod.SYNC, (client, handler, buf, sender) -> {
            int level = buf.readVarInt();
            int n = buf.readVarInt();
            Set<String> unlocked = new HashSet<>();
            for (int i = 0; i < n; i++) unlocked.add(buf.readString());
            client.execute(() -> {
                ClientData.level = level;
                ClientData.unlocked = unlocked;
                ClientData.autoFill();
                if (client.currentScreen instanceof SpellScreen sc) sc.refresh();
            });
        });
    }

    private static void onStartTick(MinecraftClient mc) {
        if (mc.player == null) return;
        while (BAR_KEY.wasPressed()) {
            if (mc.currentScreen == null && !mc.player.isSpectator()) ClientData.spellBar = !ClientData.spellBar;
        }
        if (ClientData.spellBar && mc.currentScreen == null && !mc.player.isSpectator()) {
            for (int i = 0; i < 9; i++) {
                while (mc.options.hotbarKeys[i].wasPressed()) chooseSlot(mc, i);
            }
        }
    }

    private static void chooseSlot(MinecraftClient mc, int i) {
        String id = ClientData.slots[i];
        if (id == null) return;
        boolean wand = mc.player.getMainHandStack().getItem() instanceof WandItem
            || mc.player.getOffHandStack().getItem() instanceof WandItem;
        if (!wand) {
            mc.player.sendMessage(Text.literal("Tieni la bacchetta in mano"), true);
            return;
        }
        PacketByteBuf b = PacketByteBufs.create();
        b.writeString(id);
        ClientPlayNetworking.send(HarryPotterMod.SELECT, b);
    }

    public static void openMenu() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        ClientPlayNetworking.send(HarryPotterMod.REQUEST, PacketByteBufs.create());
        mc.setScreen(new SpellScreen());
    }
}
