package io.github.zeusisgood.weakspot.client;

import io.github.zeusisgood.weakspot.WeakSpotMod;
import io.github.zeusisgood.weakspot.config.WeakSpotConfig;
import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** 機械はしゃがんで叩くので、名前と違って、しゃがんでいる人の分も出す。壁の向こうは見えない（深度テストあり）。 */
@EventBusSubscriber(modid = WeakSpotMod.MODID, value = Dist.CLIENT)
final class OtherCombos {

    static final int MIN_SHOWN = 10;
    private static final int STALE_TICKS = 60;
    /** 名前の表示（体の高さ + 0.5）より、さらに上に出す高さ。 */
    private static final double ABOVE_NAME = 0.3;
    private static final float TEXT_SCALE = 0.025F;

    private static final Map<Integer, int[]> COMBOS = new HashMap<>();
    /** {ヒット数, 届いた tick}。ラウンドは 33 秒なので、それより長く届かなければ消す。 */
    private static final Map<Integer, int[]> TARGETS = new HashMap<>();
    private static final int TARGET_STALE_TICKS = 700;
    private static final double TARGET_ABOVE = 0.28;

    private OtherCombos() {
    }

    /** クライアントのスレッドで呼ぶ。 */
    static void receive(int entityId, int count) {
        if (count <= 0) {
            COMBOS.remove(entityId);
        } else {
            COMBOS.put(entityId, new int[] {count, (int) ClientWeakSpotHandler.clientTick});
        }
    }

    /** 負なら終わった。 */
    static void receiveTarget(int entityId, int hits) {
        if (hits < 0) {
            TARGETS.remove(entityId);
        } else {
            TARGETS.put(entityId, new int[] {hits, (int) ClientWeakSpotHandler.clientTick});
        }
    }

    static void clear() {
        COMBOS.clear();
        TARGETS.clear();
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post<?> event) {
        Minecraft mc = Minecraft.getInstance();
        AvatarRenderState player = event.getRenderState();
        if (!WeakSpotConfig.client.combo.othersComboDisplay || mc.gui.hud.isHidden() || mc.player == null
                || player.id == mc.player.getId() || player.isInvisible) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector buffers = event.getSubmitNodeCollector();
        double y = player.boundingBoxHeight + 0.5 + ABOVE_NAME;
        int[] entry = COMBOS.get(player.id);
        if (entry != null && ClientWeakSpotHandler.clientTick - entry[1] > STALE_TICKS) {
            COMBOS.remove(player.id);
            entry = null;
        }
        if (entry != null && entry[0] >= MIN_SHOWN) {
            draw(mc, pose, buffers, I18n.get("weakspot.combo.hit", entry[0]), ComboHud.colorOf(entry[0]), y);
            y += TARGET_ABOVE;
        }
        int[] target = TARGETS.get(player.id);
        if (target != null && ClientWeakSpotHandler.clientTick - target[1] > TARGET_STALE_TICKS) {
            TARGETS.remove(player.id);
            target = null;
        }
        if (target != null) {
            draw(mc, pose, buffers, I18n.get("weakspot.target.others", target[0]), TargetPlay.OTHERS_RGB, y);
        }
    }

    /** pose はそのプレイヤーの足元が原点。y はそこからの高さ（ブロック）。明るさは周りによらず一定。 */
    private static void draw(Minecraft mc, PoseStack pose, SubmitNodeCollector buffers, String text, int rgb, double y) {
        Font font = mc.font;
        Component shown = Component.literal(text).withStyle(ChatFormatting.BOLD);
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.rotate(mc.gameRenderer.mainCamera().rotation());
        pose.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
        buffers.submitText(pose, -font.width(shown) / 2F, 0, shown.getVisualOrderText(), true,
                Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, 0xFF000000 | rgb, 0, 0);
        pose.popPose();
    }
}
