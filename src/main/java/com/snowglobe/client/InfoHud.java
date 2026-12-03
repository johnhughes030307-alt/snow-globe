package com.snowglobe.client;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** A compact, frosty info panel in the top-left corner. */
final class InfoHud {
    private InfoHud() {}

    private static final int BG = 0xB0101A3A;
    private static final int RED = 0xFFCC2234;
    private static final int WHITE = 0xFFFAFCFF;
    private static final int LABEL = 0xFF9FC4FF;
    private static final int VALUE = 0xFFFAFCFF;
    private static final int GOLD = 0xFFF6C846;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("h:mm a", Locale.US);

    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
    };
    private static final String[] SLOT_NAMES = {"Helmet", "Chest", "Legs", "Boots", "Hand"};

    private record Line(String label, String value, int valueColor) {}

    private record Bar(String label, float fraction) {}

    static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        SnowGlobeConfig cfg = SnowGlobeConfig.get();
        Font font = mc.font;

        // Sit below Festive Frost's Christmas countdown if that mod is installed.
        int x = 4;
        int y = FabricLoader.getInstance().isModLoaded("festivefrost") ? 24 : 4;

        if (cfg.showHud) {
            List<Line> lines = new ArrayList<>();
            if (cfg.hudCoords) {
                lines.add(new Line("XYZ", player.getBlockX() + " / " + player.getBlockY() + " / " + player.getBlockZ(), VALUE));
            }
            if (cfg.hudFacing) {
                lines.add(new Line("Facing", facing(player.getDirection()), VALUE));
            }
            if (cfg.hudBiome) {
                lines.add(new Line("Biome", prettyBiome(mc.level.getBiome(player.blockPosition()).getRegisteredName()), VALUE));
            }
            if (cfg.hudFpsPing) {
                lines.add(new Line("FPS", mc.getFps() + "  ·  " + ping(mc, player) + " ms", VALUE));
            }
            if (cfg.hudClock) {
                lines.add(new Line("Time", LocalTime.now().format(CLOCK), GOLD));
            }

            List<Bar> bars = new ArrayList<>();
            if (cfg.hudDurability) {
                for (int i = 0; i < SLOTS.length; i++) {
                    ItemStack stack = player.getItemBySlot(SLOTS[i]);
                    if (stack.isEmpty() || !stack.isDamageableItem() || stack.getMaxDamage() <= 0) continue;
                    float left = 1.0F - (float) stack.getDamageValue() / stack.getMaxDamage();
                    bars.add(new Bar(SLOT_NAMES[i], left));
                }
            }

            if (!lines.isEmpty() || !bars.isEmpty()) {
                y = drawPanel(graphics, font, x, y, lines, bars) + 3;
            }
        }

        // Toggle feedback toast.
        if (System.currentTimeMillis() < SnowGlobeClient.toastUntil) {
            String text = SnowGlobeClient.toastText;
            int w = font.width(text) + 10;
            int h = font.lineHeight + 6;
            graphics.fill(x, y, x + w, y + h, BG);
            graphics.outline(x, y, w, h, GOLD);
            graphics.text(font, text, x + 5, y + 4, GOLD, true);
        }
    }

    /** Draws the panel and returns its bottom y. */
    private static int drawPanel(GuiGraphicsExtractor g, Font font, int x, int y, List<Line> lines, List<Bar> bars) {
        int labelW = 0;
        for (Line l : lines) labelW = Math.max(labelW, font.width(l.label()));
        for (Bar b : bars) labelW = Math.max(labelW, font.width(b.label()));
        int valueW = 0;
        for (Line l : lines) valueW = Math.max(valueW, font.width(l.value()));
        valueW = Math.max(valueW, bars.isEmpty() ? 0 : 60 + 4 + font.width("100%"));

        int pad = 5;
        int rowH = font.lineHeight + 2;
        int w = pad + labelW + 6 + valueW + pad;
        int h = pad + (lines.size() + bars.size()) * rowH + pad - 2;
        if (!lines.isEmpty() && !bars.isEmpty()) h += 3;

        // Background + candy-cane top edge + frosty side lines.
        g.fill(x, y, x + w, y + h, BG);
        for (int i = 0; i < w; i++) {
            int c = ((i / 3) % 2 == 0) ? RED : WHITE;
            g.fill(x + i, y, x + i + 1, y + 2, c);
        }
        g.fill(x, y + 2, x + 1, y + h, 0x80CFE3FF);
        g.fill(x + w - 1, y + 2, x + w, y + h, 0x80CFE3FF);
        g.fill(x, y + h - 1, x + w, y + h, 0x80CFE3FF);

        int cy = y + pad;
        int vx = x + pad + labelW + 6;
        for (Line l : lines) {
            g.text(font, l.label(), x + pad, cy, LABEL, true);
            g.text(font, l.value(), vx, cy, l.valueColor(), true);
            cy += rowH;
        }
        if (!lines.isEmpty() && !bars.isEmpty()) {
            g.fill(x + pad, cy, x + w - pad, cy + 1, 0x40FFFFFF);
            cy += 3;
        }
        for (Bar b : bars) {
            g.text(font, b.label(), x + pad, cy, LABEL, true);
            int barY = cy + 2;
            int barW = 60;
            int filled = Math.round(barW * Math.max(0F, Math.min(1F, b.fraction())));
            int color = durabilityColor(b.fraction());
            g.fill(vx, barY, vx + barW, barY + 5, 0xFF26304A);
            g.fill(vx, barY, vx + filled, barY + 5, color);
            g.fill(vx, barY, vx + filled, barY + 1, 0x60FFFFFF);
            g.text(font, Math.round(b.fraction() * 100) + "%", vx + barW + 4, cy, color, true);
            cy += rowH;
        }
        return y + h;
    }

    private static int durabilityColor(float f) {
        if (f > 0.5F) return 0xFF46C46E;
        if (f > 0.2F) return 0xFFF6C846;
        return 0xFFE8343F;
    }

    private static String facing(Direction d) {
        return switch (d) {
            case NORTH -> "North (-Z)";
            case SOUTH -> "South (+Z)";
            case EAST -> "East (+X)";
            case WEST -> "West (-X)";
            default -> d.getName();
        };
    }

    private static int ping(Minecraft mc, LocalPlayer player) {
        ClientPacketListener connection = mc.getConnection();
        if (connection == null) return 0;
        PlayerInfo info = connection.getPlayerInfo(player.getUUID());
        return info == null ? 0 : info.getLatency();
    }

    /** "minecraft:snowy_plains" -> "Snowy Plains". */
    static String prettyBiome(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        StringBuilder out = new StringBuilder();
        for (String word : path.split("[_/]")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }
}
