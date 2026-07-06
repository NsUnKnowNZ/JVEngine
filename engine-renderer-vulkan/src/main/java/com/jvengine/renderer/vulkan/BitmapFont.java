package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import com.jvengine.core.Logger;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkQueue;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;

public final class BitmapFont implements Disposable {

    private static final Logger LOG = Logger.create(BitmapFont.class);
    private static final int ATLAS_SIZE = 512;
    private static final int FIRST_CHAR = 32;
    private static final int CHAR_COUNT = 95;

    private Texture atlasTexture;
    private final float[] glyphU = new float[CHAR_COUNT];
    private final float[] glyphV = new float[CHAR_COUNT];
    private final float[] glyphW = new float[CHAR_COUNT];
    private final float[] glyphH = new float[CHAR_COUNT];
    private final float[] glyphAdvance = new float[CHAR_COUNT];
    private float lineHeight;
    private float baseFontSize;

    public BitmapFont(VkDevice device, VkPhysicalDevice physical,
                      CommandBuffers cmdBuffers, VkQueue queue, int fontSize) {
        this.baseFontSize = fontSize;
        generateAtlas(device, physical, cmdBuffers, queue, fontSize);
    }

    private void generateAtlas(VkDevice device, VkPhysicalDevice physical,
                               CommandBuffers cmdBuffers, VkQueue queue, int fontSize) {
        BufferedImage img = new BufferedImage(ATLAS_SIZE, ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, fontSize));

        FontMetrics fm = g.getFontMetrics();
        lineHeight = fm.getHeight();
        int x = 1, y = fm.getAscent() + 1;
        int rowHeight = fm.getHeight() + 2;

        for (int i = 0; i < CHAR_COUNT; i++) {
            char c = (char) (FIRST_CHAR + i);
            int cw = fm.charWidth(c);
            if (cw <= 0) cw = fm.charWidth(' ');

            if (x + cw + 1 >= ATLAS_SIZE) {
                x = 1;
                y += rowHeight;
            }

            g.drawString(String.valueOf(c), x, y);

            glyphU[i] = (float) x / ATLAS_SIZE;
            glyphV[i] = (float) (y - fm.getAscent()) / ATLAS_SIZE;
            glyphW[i] = (float) cw / ATLAS_SIZE;
            glyphH[i] = (float) rowHeight / ATLAS_SIZE;
            glyphAdvance[i] = cw;

            x += cw + 2;
        }

        g.dispose();

        int[] pixels = img.getRGB(0, 0, ATLAS_SIZE, ATLAS_SIZE, null, 0, ATLAS_SIZE);
        ByteBuffer buffer = MemoryUtil.memAlloc(ATLAS_SIZE * ATLAS_SIZE * 4);
        for (int pixel : pixels) {
            buffer.put((byte) ((pixel >> 16) & 0xFF));
            buffer.put((byte) ((pixel >> 8) & 0xFF));
            buffer.put((byte) (pixel & 0xFF));
            buffer.put((byte) ((pixel >> 24) & 0xFF));
        }
        buffer.flip();

        atlasTexture = Texture.createFromPixels(device, physical, cmdBuffers, queue,
                buffer, ATLAS_SIZE, ATLAS_SIZE);
        MemoryUtil.memFree(buffer);

        LOG.info("Font atlas generated: {}px, {} glyphs", fontSize, CHAR_COUNT);
    }

    public Texture atlasTexture() { return atlasTexture; }
    public float lineHeight() { return lineHeight; }
    public float baseFontSize() { return baseFontSize; }

    public boolean hasGlyph(char c) {
        int idx = c - FIRST_CHAR;
        return idx >= 0 && idx < CHAR_COUNT;
    }

    public float glyphU(char c) { return glyphU[c - FIRST_CHAR]; }
    public float glyphV(char c) { return glyphV[c - FIRST_CHAR]; }
    public float glyphW(char c) { return glyphW[c - FIRST_CHAR]; }
    public float glyphH(char c) { return glyphH[c - FIRST_CHAR]; }
    public float glyphAdvance(char c) { return glyphAdvance[c - FIRST_CHAR]; }

    public float textWidth(String text, float fontSize) {
        float scale = fontSize / baseFontSize;
        float width = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (hasGlyph(c)) {
                width += glyphAdvance[c - FIRST_CHAR] * scale;
            }
        }
        return width;
    }

    @Override
    public void dispose() {
        if (atlasTexture != null) {
            atlasTexture.dispose();
            atlasTexture = null;
        }
    }
}
