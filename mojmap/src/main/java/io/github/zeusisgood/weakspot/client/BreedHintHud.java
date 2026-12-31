package io.github.zeusisgood.weakspot.client;

import io.github.zeusisgood.weakspot.PlayerRules;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.EntityHitResult;

/** 村人の繁殖ヒント。サーバーはアクションバーに 1 行で送るが、アクションバーは折り返さずはみ出すので、体力バーの上に 1 理由 1 行で描く。 */
public final class BreedHintHud {

    /** バニラのアクションバーと同じ。サーバーが重くて再送が遅れても点滅しないように。 */
    private static final int KEEP_TICKS = 60;
    private static final int MAX_WIDTH = 300;

    private static List<Component> lines = List.of();
    private static long receivedTick;
    /** 受け取ったときに見ていた村人。別の村人に目を移したら、その村人の返事が来るまで古い理由を出さない。 */
    private static int targetId = -1;

    private BreedHintHud() {
    }

    /** アクションバー向けの文。取り消すなら true（形が読めなければ false で、アクションバーにそのまま出る）。 */
    public static boolean onOverlayMessage(Component message) {
        List<Component> parsed = parse(message);
        if (parsed == null) {
            return false;
        }
        lines = parsed;
        receivedTick = ClientWeakSpotHandler.clientTick;
        targetId = villagerId(Minecraft.getInstance());
        return true;
    }

    private static List<Component> parse(Component message) {
        if (!(message.getContents() instanceof TranslatableContents tc)) {
            return null;
        }
        if (tc.getKey().equals("weakspot.breed.ready")) {
            return List.of(message);
        }
        if (!tc.getKey().equals("weakspot.breed.line") || tc.getArgs().length != 1
                || !(tc.getArgs()[0] instanceof Component joined)) {
            return null;
        }
        List<Component> parsed = new ArrayList<>();
        for (Component reason : joined.getSiblings()) {
            if (reason.getContents() instanceof TranslatableContents r && r.getKey().equals("weakspot.breed.separator")) {
                continue;
            }
            // 外側の色（橙・緑）は分けると失われるので付け直す
            parsed.add(Component.translatable(parsed.isEmpty() ? "weakspot.breed.line" : "weakspot.breed.item", reason)
                    .setStyle(message.getStyle()));
        }
        return parsed.isEmpty() ? null : parsed;
    }

    /** 照準の先が村人でなければ -1。 */
    private static int villagerId(Minecraft mc) {
        return mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Villager villager
                ? villager.getId() : -1;
    }

    /** leftHeight / rightHeight はローダーの HUD の積み上がり（体力・防具・空腹などの段）。 */
    public static void render(GuiGraphics g, Minecraft mc, int leftHeight, int rightHeight) {
        if (lines.isEmpty()) {
            return;
        }
        if (ClientWeakSpotHandler.clientTick - receivedTick > KEEP_TICKS || !mc.options.keyUse.isDown()
                || villagerId(mc) != targetId || targetId == -1 || !PlayerRules.canUse(mc.player)) {
            lines = List.of();
            return;
        }
        Font font = mc.font;
        int width = Math.min(g.guiWidth() - 20, MAX_WIDTH);
        List<FormattedCharSequence> rows = new ArrayList<>();
        for (Component line : lines) {
            rows.addAll(font.split(line, width));
        }
        // アクションバーの文の上端（バニラは基準の 4 上に描く）の 1 行上から上へ積む
        int actionBarTop = g.guiHeight() - Math.max(Math.max(leftHeight, rightHeight) + 9, 68) - 4;
        int y = actionBarTop - font.lineHeight * rows.size();
        for (FormattedCharSequence row : rows) {
            g.drawString(font, row, (g.guiWidth() - font.width(row)) / 2, y, 0xFFFFFF, true);
            y += font.lineHeight;
        }
    }
}
