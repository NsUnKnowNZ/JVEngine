package com.jvengine.core.animation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class AnimationClip {

    private final String name;
    private final List<Track> tracks = new ArrayList<>();
    private float duration;

    public AnimationClip(String name) {
        this.name = name;
    }

    public Track addTrack(Property property) {
        Track track = new Track(property);
        tracks.add(track);
        return track;
    }

    public void computeDuration() {
        float max = 0;
        for (Track t : tracks) {
            if (!t.keyframes.isEmpty()) {
                max = Math.max(max, t.keyframes.getLast().time());
            }
        }
        this.duration = max;
    }

    public void setDuration(float duration) {
        this.duration = duration;
    }

    public float duration() { return duration; }
    public String name() { return name; }
    public List<Track> tracks() { return Collections.unmodifiableList(tracks); }

    public float evaluate(Track track, float time) {
        List<Keyframe> kfs = track.keyframes;
        if (kfs.isEmpty()) return 0;
        if (kfs.size() == 1 || time <= kfs.getFirst().time()) return kfs.getFirst().value();
        if (time >= kfs.getLast().time()) return kfs.getLast().value();

        int i = 0;
        while (i < kfs.size() - 1 && kfs.get(i + 1).time() <= time) i++;

        Keyframe a = kfs.get(i);
        Keyframe b = kfs.get(i + 1);
        float t = (time - a.time()) / (b.time() - a.time());

        return switch (track.interpolation) {
            case STEP -> a.value();
            case LINEAR -> a.value() + (b.value() - a.value()) * t;
            case SMOOTH -> {
                float s = t * t * (3f - 2f * t);
                yield a.value() + (b.value() - a.value()) * s;
            }
        };
    }

    public record Keyframe(float time, float value) {}

    public enum Interpolation { LINEAR, STEP, SMOOTH }

    public enum Property {
        POSITION_X, POSITION_Y, POSITION_Z,
        SCALE_X, SCALE_Y, SCALE_Z,
        ROTATION_X, ROTATION_Y, ROTATION_Z, ROTATION_W
    }

    public static final class Track {
        private final Property property;
        private final List<Keyframe> keyframes = new ArrayList<>();
        private Interpolation interpolation = Interpolation.LINEAR;

        Track(Property property) {
            this.property = property;
        }

        public Track key(float time, float value) {
            keyframes.add(new Keyframe(time, value));
            keyframes.sort((a, b) -> Float.compare(a.time(), b.time()));
            return this;
        }

        public Track setInterpolation(Interpolation interp) {
            this.interpolation = interp;
            return this;
        }

        public Property property() { return property; }
        public List<Keyframe> keyframes() { return Collections.unmodifiableList(keyframes); }
        public Interpolation interpolation() { return interpolation; }
    }
}
