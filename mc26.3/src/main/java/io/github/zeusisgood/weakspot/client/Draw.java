package io.github.zeusisgood.weakspot.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 色だけの図形を描く（1.12.2 の Tessellator と GL11 の形に近づけた、1.20.1・1.21.1 版の部品）。
 * 1.21 には GL_LINE_LOOP がないので、線の輪は LINE_LOOP で始めて endLoop で最初の点に戻す。
 * 頂点は pose（GUI なら GuiGraphicsExtractor#pose）を掛けてから渡す。ワールドでは null（カメラからの相対座標をそのまま）。
 */
final class Draw {

    static final VertexFormat.Mode TRIANGLE_FAN = VertexFormat.Mode.TRIANGLE_FAN;
    static final VertexFormat.Mode TRIANGLE_STRIP = VertexFormat.Mode.TRIANGLE_STRIP;
    static final VertexFormat.Mode TRIANGLES = VertexFormat.Mode.TRIANGLES;
    static final VertexFormat.Mode QUADS = VertexFormat.Mode.QUADS;
    static final VertexFormat.Mode LINE_LOOP = VertexFormat.Mode.DEBUG_LINE_STRIP;

    private static Matrix4f pose;
    private static double firstX;
    private static double firstY;
    private static double firstZ;
    private static float[] firstColor;

    private Draw() {
    }

    /** GUI に描く前に GuiGraphicsExtractor#pose().last().pose() を渡し、描き終えたら null に戻す。 */
    static void setPose(Matrix4f matrix) {
        pose = matrix;
    }

    static BufferBuilder begin(VertexFormat.Mode mode) {
        firstColor = null;
        return Tesselator.getInstance().begin(mode, DefaultVertexFormat.POSITION_COLOR);
    }

    static void vertex(BufferBuilder buffer, double x, double y, double z, float r, float g, float b, float a) {
        if (firstColor == null) {
            firstX = x;
            firstY = y;
            firstZ = z;
            firstColor = new float[] {r, g, b, a};
        }
        if (pose != null) {
            buffer.addVertex(pose, (float) x, (float) y, (float) z).setColor(r, g, b, a);
        } else {
            buffer.addVertex((float) x, (float) y, (float) z).setColor(r, g, b, a);
        }
    }

    static void end(BufferBuilder buffer) {
        MeshData mesh = buffer.build();
        if (mesh != null) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(mesh);
        }
    }

    /** LINE_LOOP で始めたとき。最初の点に戻してから描く。 */
    static void endLoop(BufferBuilder buffer) {
        if (firstColor != null) {
            float[] c = firstColor;
            vertex(buffer, firstX, firstY, firstZ, c[0], c[1], c[2], c[3]);
        }
        end(buffer);
    }

    /** 半透明の図形。depth は深度テスト（ワールドで使う）。 */
    static void beginShapes(boolean depth) {
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        if (depth) {
            RenderSystem.enableDepthTest();
        } else {
            RenderSystem.disableDepthTest();
        }
        // HUD の図形は時計回りに頂点を並べるので、カリングを切らないと塗りが消える
        RenderSystem.disableCull();
        RenderSystem.lineWidth(2.0F);
    }

    static void endShapes() {
        RenderSystem.lineWidth(1.0F);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** ワールドの半透明の図形（深度は書かない）。HUD の beginShapes とは合成の式と深度の書き込みが違う。 */
    static void beginWorldShapes() {
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.lineWidth(2.0F);
    }

    static void endWorldShapes() {
        RenderSystem.lineWidth(1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    static void depthTest(boolean on) {
        if (on) {
            RenderSystem.enableDepthTest();
        } else {
            RenderSystem.disableDepthTest();
        }
    }

    static long nowMillis() {
        return Util.getMillis();
    }

    static Vec3 cameraPosition() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }

    static Entity cameraEntity() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getEntity();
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
