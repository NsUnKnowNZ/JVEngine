package com.jvengine.core.ecs;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpriteAnimationComponentTest {

    @Test
    void advance_cyclesFrames() {
        SpriteAnimationComponent anim = new SpriteAnimationComponent();
        anim.setFrameDuration(0.1f);
        anim.setLoop(true);
        anim.addFrame(0, 0, 0.25f, 1);
        anim.addFrame(0.25f, 0, 0.25f, 1);
        anim.addFrame(0.5f, 0, 0.25f, 1);

        assertNotNull(anim.currentFrame());
        assertEquals(0f, anim.currentFrame().uvX(), 0.001f);

        anim.advance(0.1f);
        assertEquals(0.25f, anim.currentFrame().uvX(), 0.001f);

        anim.advance(0.1f);
        assertEquals(0.5f, anim.currentFrame().uvX(), 0.001f);

        anim.advance(0.1f);
        assertEquals(0f, anim.currentFrame().uvX(), 0.001f);
    }

    @Test
    void advance_noLoop_stopsAtEnd() {
        SpriteAnimationComponent anim = new SpriteAnimationComponent();
        anim.setFrameDuration(0.1f);
        anim.setLoop(false);
        anim.addFrame(0, 0, 0.5f, 1);
        anim.addFrame(0.5f, 0, 0.5f, 1);

        anim.advance(0.1f);
        assertEquals(0.5f, anim.currentFrame().uvX(), 0.001f);

        anim.advance(0.1f);
        assertEquals(0.5f, anim.currentFrame().uvX(), 0.001f);
    }

    @Test
    void emptyFrames_currentFrameNull() {
        SpriteAnimationComponent anim = new SpriteAnimationComponent();
        assertNull(anim.currentFrame());
    }
}
