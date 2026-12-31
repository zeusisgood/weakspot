package io.github.zeusisgood.weakspot.client;

import io.github.zeusisgood.weakspot.PlayerRules;
import io.github.zeusisgood.weakspot.WeakSpotMod;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.ChatType;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** 村人の繁殖ヒント。サーバーはアクションバーに 1 行で送るが、アクションバーは折り返さずはみ出すので、体力バーの上に 1 理由 1 行で描く。 */
@Mod.EventBusSubscriber(modid = WeakSpotMod.MODID, value = Side.CLIENT)
public final class BreedHintHud {

    /** バニラのアクションバーと同じ。サーバーが重くて再送が遅れても点滅しないように。 */
    private static final int KEEP_TICKS = 60;
    private static final int MAX_WIDTH = 300;

    private static List<ITextComponent> lines = Collections.emptyList();
    private static long receivedTick;
    /** 受け取ったときに見ていた村人。別の村人に目を移したら、その村人の返事が来るまで古い理由を出さない。 */
    private static int targetId = -1;

    private BreedHintHud() {
    }

    /** 形が読めなければ取り消さず、アクションバーにそのまま出る。 */
    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent event) {
        if (event.getType() != ChatType.GAME_INFO) {
            return;
        }
        List<ITextComponent> parsed = parse(event.getMessage());
        if (parsed != null) {
            lines = parsed;
            receivedTick = ClientWeakSpotHandler.clientTick;
            targetId = villagerId(Minecraft.getMinecraft());
            event.setCanceled(true);
        }
    }

    private static List<ITextComponent> parse(ITextComponent message) {
        if (!(message instanceof TextComponentTranslation)) {
            return null;
        }
        TextComponentTranslation translation = (TextComponentTranslation) message;
        if (translation.getKey().equals("weakspot.breed.ready")) {
            return Collections.singletonList(message);
        }
        Object[] args = translation.getFormatArgs();
        if (!translation.getKey().equals("weakspot.breed.line") || args.length != 1
                || !(args[0] instanceof ITextComponent)) {
            return null;
        }
        List<ITextComponent> parsed = new ArrayList<>();
        for (ITextComponent reason : ((ITextComponent) args[0]).getSiblings()) {
            if (reason instanceof TextComponentTranslation
                    && ((TextComponentTranslation) reason).getKey().equals("weakspot.breed.separator")) {
                continue;
            }
            ITextComponent line = new TextComponentTranslation(
                    parsed.isEmpty() ? "weakspot.breed.line" : "weakspot.breed.item", reason);
            // 外側の色（橙・緑）は分けると失われるので付け直す
            line.setStyle(message.getStyle().createShallowCopy());
            parsed.add(line);
        }
        return parsed.isEmpty() ? null : parsed;
    }

    /** 照準の先が村人でなければ -1。 */
    private static int villagerId(Minecraft mc) {
        RayTraceResult hit = mc.objectMouseOver;
        return hit != null && hit.entityHit instanceof EntityVillager ? hit.entityHit.getEntityId() : -1;
    }

    @SubscribeEvent
    public static void onOverlayPost(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || lines.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (ClientWeakSpotHandler.clientTick - receivedTick > KEEP_TICKS || mc.player == null
                || !mc.gameSettings.keyBindUseItem.isKeyDown() || villagerId(mc) != targetId || targetId == -1
                || !PlayerRules.canUse(mc.player)) {
            lines = Collections.emptyList();
            return;
        }
        if (mc.gameSettings.hideGUI) {
            return;
        }
        ScaledResolution res = event.getResolution();
        FontRenderer font = mc.fontRenderer;
        int width = Math.min(res.getScaledWidth() - 20, MAX_WIDTH);
        List<String> rows = new ArrayList<>();
        for (ITextComponent line : lines) {
            rows.addAll(font.listFormattedStringToWidth(line.getFormattedText(), width));
        }
        // GuiIngameForge が描いた体力・防具などの段の高さ。アクションバーの文の上端（基準の 4 上）の 1 行上から上へ積む
        int actionBarTop = res.getScaledHeight()
                - Math.max(Math.max(GuiIngameForge.left_height, GuiIngameForge.right_height) + 9, 68) - 4;
        int y = actionBarTop - font.FONT_HEIGHT * rows.size();
        for (String row : rows) {
            font.drawStringWithShadow(row, (res.getScaledWidth() - font.getStringWidth(row)) / 2f, y, 0xFFFFFF);
            y += font.FONT_HEIGHT;
        }
    }
}
