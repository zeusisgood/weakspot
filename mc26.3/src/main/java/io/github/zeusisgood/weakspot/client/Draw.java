package io.github.zeusisgood.weakspot.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * 色だけの図形を描く部品（呼ぶ側の形は 1.20.1・1.21.1 の Draw と同じ: begin → vertex → end / endLoop）。
 * 26.3 はその場で描けない（状態を集めてから後で描く）ので、描き方はこのクラスの中だけで持つ。
 */
final class Draw {

    static final int QUADS = 0;
    static final int TRIANGLES = 1;
    static final int TRIANGLE_FAN = 2;
    static final int TRIANGLE_STRIP = 3;
    static final int LINE_LOOP = 4;

    private Draw() {
    }

    /** GUI に描く前に受け口の GuiGraphicsExtractor を渡し、描き終えたら null。 */
    static void setPose(GuiGraphicsExtractor graphics) {
    }

    /** 26.3 では BufferBuilder を作らない（頂点は Draw の中にためる）。戻り値は vertex / end に渡し返すだけ。 */
    static BufferBuilder begin(int mode) {
        return null;
    }

    static void vertex(BufferBuilder buffer, double x, double y, double z, float r, float g, float b, float a) {
    }

    static void end(BufferBuilder buffer) {
    }

    static void endLoop(BufferBuilder buffer) {
    }

    static void beginShapes(boolean depth) {
    }

    static void endShapes() {
    }

    static void beginWorldShapes() {
    }

    static void endWorldShapes() {
    }

    static void depthTest(boolean on) {
    }

    /** ワールドの図形を集め始める（SubmitCustomGeometryEvent の受け口の最初）。 */
    static void beginWorldFrame(SubmitCustomGeometryEvent event) {
    }

    static void endWorldFrame() {
    }

    static long nowMillis() {
        return Util.getMillis();
    }

    static Vec3 cameraPosition() {
        return Minecraft.getInstance().gameRenderer.mainCamera().position();
    }

    static Entity cameraEntity() {
        return Minecraft.getInstance().gameRenderer.mainCamera().entity();
    }

    /** 1.21.1 までと同じく、アルファが 0〜3 の色は不透明として扱う（26.3 はアルファ 0 の文字を描かない）。 */
    static int textColor(int argb) {
        return (argb & 0xFC000000) == 0 ? argb | 0xFF000000 : argb;
    }

    static void text(GuiGraphicsExtractor g, Font font, String text, int x, int y, int argb) {
        g.text(font, text, x, y, textColor(argb));
    }

    static void text(GuiGraphicsExtractor g, Font font, String text, int x, int y, int argb, boolean shadow) {
        g.text(font, text, x, y, textColor(argb), shadow);
    }

    /** 小数の位置（中央寄せ・拡大した文字のずれを防ぐ）。26.3 の text は整数だけなので、pose をずらして 0, 0 に描く。 */
    static void text(GuiGraphicsExtractor g, Font font, String text, float x, float y, int argb, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.text(font, text, 0, 0, textColor(argb), shadow);
        g.pose().popMatrix();
    }

    static void text(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int argb) {
        g.text(font, text, x, y, textColor(argb));
    }

    static void text(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int argb, boolean shadow) {
        g.text(font, text, x, y, textColor(argb), shadow);
    }

    static void text(GuiGraphicsExtractor g, Font font, FormattedCharSequence text, int x, int y, int argb) {
        g.text(font, text, x, y, textColor(argb));
    }

    static void text(GuiGraphicsExtractor g, Font font, FormattedCharSequence text, int x, int y, int argb, boolean shadow) {
        g.text(font, text, x, y, textColor(argb), shadow);
    }

    static void centeredText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int argb) {
        g.centeredText(font, text, x, y, textColor(argb));
    }

    static void centeredText(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int argb) {
        g.centeredText(font, text, x, y, textColor(argb));
    }
}
