package io.github.zeusisgood.weakspot.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.zeusisgood.weakspot.WeakSpotMod;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.PrepareRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector2f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 色だけの図形を描く部品（呼ぶ側の形は 1.20.1・1.21.1 の Draw と同じ: begin → vertex → end / endLoop）。
 * 26.3 はその場で描けない（状態を集めてから後で描く）ので、頂点をためて四角に組み直し（ShapeQuads）、後で出す。
 * ワールド: 深度テストありは SubmitCustomGeometryEvent の debugQuads（経路 B）、depthTest(false) の間の分は
 * 深度テストなしの pipeline で、渡された RenderPass に描く（経路 A）。GUI: beginShapes〜endShapes の分を
 * endShapes で 1 つの GUI の要素として出す。
 */
@EventBusSubscriber(modid = WeakSpotMod.MODID, value = Dist.CLIENT)
final class Draw {

    static final int QUADS = 0;
    static final int TRIANGLES = 1;
    static final int TRIANGLE_FAN = 2;
    static final int TRIANGLE_STRIP = 3;
    static final int LINE_LOOP = 4;

    private static final RenderPipeline NO_DEPTH = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(WeakSpotMod.MODID, "pipeline/debug_quads_no_depth"))
            .withDepthStencilState(Optional.empty())
            .build();
    private static final OitPipelineSet OIT_NO_DEPTH = OitPipelineSet.builder(
                    Identifier.fromNamespaceAndPath(WeakSpotMod.MODID, "debug_quads_no_depth"),
                    RenderPipeline.builder(RenderPipelines.OIT_DEBUG_FILLED_SNIPPET))
            .withoutDepthTest()
            .build();

    /** 出す先。setPose(null) では消さない（endShapes がそのあとに出すため）。 */
    private static GuiGraphicsExtractor gui;
    private static boolean poseActive;
    private static boolean inGui;
    private static boolean noDepth;
    private static int mode;
    private static final FloatArrayList SHAPE = new FloatArrayList();
    private static final FloatArrayList GUI_QUADS = new FloatArrayList();
    private static final FloatArrayList WORLD_QUADS = new FloatArrayList();
    private static final FloatArrayList NO_DEPTH_QUADS = new FloatArrayList();
    /** 線の幅の半分（1 ピクセル）の、カメラからの距離 1 あたりの長さ。 */
    private static float worldHalfWidth;
    private static SubmitNodeCollector collector;
    private static PoseStack poseStack;

    private static GpuBuffer noDepthBuffer;
    private static GpuBufferSlice noDepthTransforms;
    private static int noDepthQuads;

    private Draw() {
    }

    // shortcut: 実機確認（§4.4）で 1 フレーム 1 回かを見るためだけのログ。確認が済んだら消す
    private static final Logger LOG = LoggerFactory.getLogger("weakspot/frames");
    private static final int FRAME_REPORTS = 6;
    private static int extracts;
    private static int submits;
    private static int prepares;
    private static int reports;
    private static long windowStart;

    static void countExtract() {
        extracts++;
        long now = Util.getMillis();
        if (windowStart == 0) {
            windowStart = now;
        } else if (now - windowStart >= 5000 && reports < FRAME_REPORTS) {
            reports++;
            LOG.info("5 s: extract {} / submit {} / prepare {} (improved transparency {})", extracts, submits, prepares,
                    Minecraft.getInstance().gameRenderer.useImprovedTransparency());
            extracts = 0;
            submits = 0;
            prepares = 0;
            windowStart = now;
        }
    }

    static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(NO_DEPTH);
        event.registerOitPipelineSet(OIT_NO_DEPTH);
    }

    /** GUI に描く前に受け口の GuiGraphicsExtractor を渡し、描き終えたら null（頂点に pose を掛けるのをやめる）。 */
    static void setPose(GuiGraphicsExtractor graphics) {
        if (graphics != null) {
            gui = graphics;
        }
        poseActive = graphics != null;
    }

    /** 26.3 では BufferBuilder を作らない（頂点は Draw の中にためる）。戻り値は vertex / end に渡し返すだけ。 */
    static BufferBuilder begin(int shape) {
        mode = shape;
        SHAPE.clear();
        return null;
    }

    static void vertex(BufferBuilder buffer, double x, double y, double z, float r, float g, float b, float a) {
        if (poseActive) {
            Vector2f p = gui.pose().transformPosition((float) x, (float) y, new Vector2f());
            x = p.x;
            y = p.y;
            z = 0;
        }
        SHAPE.add((float) x);
        SHAPE.add((float) y);
        SHAPE.add((float) z);
        SHAPE.add(r);
        SHAPE.add(g);
        SHAPE.add(b);
        SHAPE.add(a);
    }

    static void end(BufferBuilder buffer) {
        if (inGui) {
            ShapeQuads.build(mode, SHAPE, true, 1.0F / (float) Minecraft.getInstance().getWindow().getGuiScale(),
                    GUI_QUADS);
        } else {
            ShapeQuads.build(mode, SHAPE, false, worldHalfWidth, noDepth ? NO_DEPTH_QUADS : WORLD_QUADS);
        }
        SHAPE.clear();
    }

    /** LINE_LOOP で始めたとき。最初の点に戻してから描く（pose は掛けてあるので、そのまま足す）。 */
    static void endLoop(BufferBuilder buffer) {
        if (!SHAPE.isEmpty()) {
            for (int k = 0; k < ShapeQuads.STRIDE; k++) {
                SHAPE.add(SHAPE.getFloat(k));
            }
        }
        end(buffer);
    }

    /** HUD・GUI の図形を集め始める。GUI に深度はないので depth は見ない。 */
    static void beginShapes(boolean depth) {
        inGui = true;
        GUI_QUADS.clear();
    }

    static void endShapes() {
        inGui = false;
        if (gui != null && !GUI_QUADS.isEmpty()) {
            gui.submitGuiElementRenderState(new Quads(GUI_QUADS.toFloatArray(), gui.peekScissorStack()));
        }
        GUI_QUADS.clear();
    }

    static void beginWorldShapes() {
    }

    static void endWorldShapes() {
    }

    static void depthTest(boolean on) {
        noDepth = !on;
    }

    /** ワールドの図形を集め始める（SubmitCustomGeometryEvent の受け口の最初）。 */
    static void beginWorldFrame(SubmitCustomGeometryEvent event) {
        submits++;
        collector = event.getSubmitNodeCollector();
        poseStack = event.getPoseStack();
        WORLD_QUADS.clear();
        NO_DEPTH_QUADS.clear();
        noDepth = false;
        // 投影行列の m11 = 1 / tan(視野の縦の半分)。画面の縦の 2 / 高さ が 1 ピクセル
        float m11 = event.getLevelRenderState().cameraRenderState.projectionMatrix.m11();
        worldHalfWidth = 2.0F / (m11 * Math.max(1, Minecraft.getInstance().getWindow().getHeight()));
    }

    static void endWorldFrame() {
        noDepth = false;
        if (WORLD_QUADS.isEmpty()) {
            return;
        }
        float[] data = WORLD_QUADS.toFloatArray();
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            for (int i = 0; i < data.length; i += ShapeQuads.STRIDE) {
                buffer.addVertex(pose, data[i], data[i + 1], data[i + 2])
                        .setColor(data[i + 3], data[i + 4], data[i + 5], data[i + 6]);
            }
        });
    }

    /** 深度テストなしの分を GPU に送る（RenderPass の中では送れない）。同じフレームの SubmitCustomGeometryEvent より後に出る。 */
    @SubscribeEvent
    public static void onPrepareBuffers(PrepareRenderBuffersEvent event) {
        prepares++;
        noDepthQuads = 0;
        int vertices = NO_DEPTH_QUADS.size() / ShapeQuads.STRIDE;
        if (vertices < 4) {
            return;
        }
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(vertices * DefaultVertexFormat.POSITION_COLOR.getVertexSize())) {
            BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i + ShapeQuads.STRIDE <= NO_DEPTH_QUADS.size(); i += ShapeQuads.STRIDE) {
                builder.addVertex(NO_DEPTH_QUADS.getFloat(i), NO_DEPTH_QUADS.getFloat(i + 1), NO_DEPTH_QUADS.getFloat(i + 2))
                        .setColor(NO_DEPTH_QUADS.getFloat(i + 3), NO_DEPTH_QUADS.getFloat(i + 4),
                                NO_DEPTH_QUADS.getFloat(i + 5), NO_DEPTH_QUADS.getFloat(i + 6));
            }
            try (MeshData mesh = builder.buildOrThrow()) {
                ByteBuffer data = mesh.vertexBuffer();
                int size = data.remaining();
                if (noDepthBuffer == null || noDepthBuffer.size() < size) {
                    if (noDepthBuffer != null) {
                        noDepthBuffer.close();
                    }
                    noDepthBuffer = RenderSystem.getDevice().createBuffer(() -> "Weak Spot no-depth shapes",
                            GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, Math.max(size, 2L * (noDepthBuffer == null ? 0 : noDepthBuffer.size())));
                }
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(noDepthBuffer.slice(0, size), data);
            }
        }
        noDepthQuads = vertices / 4;
        RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(noDepthQuads * 6);
        noDepthTransforms = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy());
        NO_DEPTH_QUADS.clear();
    }

    /** 改良された透明度がオフのとき。 */
    @SubscribeEvent
    public static void onAfterWeather(RenderLevelStageEvent.AfterWeather event) {
        drawNoDepth(event.getRenderPass(), NO_DEPTH);
    }

    /** 改良された透明度がオンのとき（OIT の段ごとに 1 回ずつ出る）。 */
    @SubscribeEvent
    public static void onOitTranslucent(RenderLevelStageEvent.OitTranslucent event) {
        drawNoDepth(event.getRenderPass(), OIT_NO_DEPTH.getPipeline(event.getOitStage()));
    }

    private static void drawNoDepth(RenderPass pass, RenderPipeline pipeline) {
        if (noDepthQuads == 0) {
            return;
        }
        pass.pushDebugGroup(() -> "Weak Spot no-depth shapes");
        pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", noDepthTransforms);
        pass.setVertexBuffer(0, noDepthBuffer.slice());
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setIndexBuffer(indices.getBuffer(), indices.type());
        pass.drawIndexed(noDepthQuads * 6, 1, 0, 0, 0);
        pass.popDebugGroup();
    }

    /** GUI の座標の四角（pose は掛けてある）。 */
    private record Quads(float[] data, ScreenRectangle scissorArea) implements GuiElementRenderState {

        @Override
        public void buildVertices(VertexConsumer consumer) {
            for (int i = 0; i < data.length; i += ShapeQuads.STRIDE) {
                consumer.addVertex(data[i], data[i + 1], 0).setColor(data[i + 3], data[i + 4], data[i + 5], data[i + 6]);
            }
        }

        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public ScreenRectangle bounds() {
            float x0 = Float.MAX_VALUE;
            float y0 = Float.MAX_VALUE;
            float x1 = -Float.MAX_VALUE;
            float y1 = -Float.MAX_VALUE;
            for (int i = 0; i < data.length; i += ShapeQuads.STRIDE) {
                x0 = Math.min(x0, data[i]);
                y0 = Math.min(y0, data[i + 1]);
                x1 = Math.max(x1, data[i]);
                y1 = Math.max(y1, data[i + 1]);
            }
            int left = (int) Math.floor(x0);
            int top = (int) Math.floor(y0);
            ScreenRectangle area = new ScreenRectangle(left, top, (int) Math.ceil(x1) - left, (int) Math.ceil(y1) - top);
            return scissorArea != null ? scissorArea.intersection(area) : area;
        }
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
