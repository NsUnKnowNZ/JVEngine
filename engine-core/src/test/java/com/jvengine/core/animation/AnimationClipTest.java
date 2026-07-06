package com.jvengine.core.animation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnimationClipTest {

    @Test
    void evaluate_linear_interpolation() {
        AnimationClip clip = new AnimationClip("test");
        AnimationClip.Track track = clip.addTrack(AnimationClip.Property.POSITION_X);
        track.key(0f, 0f);
        track.key(1f, 10f);
        track.setInterpolation(AnimationClip.Interpolation.LINEAR);
        clip.setDuration(1f);

        assertEquals(0f, clip.evaluate(track, 0f), 0.001f);
        assertEquals(5f, clip.evaluate(track, 0.5f), 0.001f);
        assertEquals(10f, clip.evaluate(track, 1f), 0.001f);
    }

    @Test
    void evaluate_step_interpolation() {
        AnimationClip clip = new AnimationClip("test");
        AnimationClip.Track track = clip.addTrack(AnimationClip.Property.POSITION_X);
        track.key(0f, 0f);
        track.key(1f, 10f);
        track.setInterpolation(AnimationClip.Interpolation.STEP);
        clip.setDuration(1f);

        assertEquals(0f, clip.evaluate(track, 0f), 0.001f);
        assertEquals(0f, clip.evaluate(track, 0.5f), 0.001f);
        assertEquals(10f, clip.evaluate(track, 1f), 0.001f);
    }

    @Test
    void evaluate_beforeFirstKeyframe_returnsFirstValue() {
        AnimationClip clip = new AnimationClip("test");
        AnimationClip.Track track = clip.addTrack(AnimationClip.Property.POSITION_Y);
        track.key(0.5f, 5f);
        clip.setDuration(1f);

        assertEquals(5f, clip.evaluate(track, 0f), 0.001f);
    }

    @Test
    void evaluate_afterLastKeyframe_returnsLastValue() {
        AnimationClip clip = new AnimationClip("test");
        AnimationClip.Track track = clip.addTrack(AnimationClip.Property.POSITION_Y);
        track.key(0f, 0f);
        track.key(0.5f, 5f);
        clip.setDuration(1f);

        assertEquals(5f, clip.evaluate(track, 1f), 0.001f);
    }

    @Test
    void evaluate_threeKeyframes() {
        AnimationClip clip = new AnimationClip("test");
        AnimationClip.Track track = clip.addTrack(AnimationClip.Property.POSITION_Y);
        track.key(0f, 0f);
        track.key(1f, 10f);
        track.key(2f, 0f);
        clip.setDuration(2f);

        assertEquals(10f, clip.evaluate(track, 1f), 0.001f);
        assertEquals(5f, clip.evaluate(track, 1.5f), 0.001f);
        assertEquals(0f, clip.evaluate(track, 2f), 0.001f);
    }
}
