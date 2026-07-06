package com.jvengine.core.ecs;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SceneMetadataTest {

    @Test
    void defaultConstructor_generatesUniqueId() {
        SceneMetadata m1 = new SceneMetadata();
        SceneMetadata m2 = new SceneMetadata();
        assertNotNull(m1.id());
        assertNotNull(m2.id());
        assertNotEquals(m1.id(), m2.id());
        assertEquals("Untitled Scene", m1.displayName());
    }

    @Test
    void withName_setsDisplayName() {
        SceneMetadata meta = SceneMetadata.withName("Level 1");
        assertEquals("Level 1", meta.displayName());
        assertNotNull(meta.id());
        assertFalse(meta.id().isEmpty());
    }

    @Test
    void constructor_setsIdAndName() {
        SceneMetadata meta = new SceneMetadata("test-id-123", "My Scene");
        assertEquals("test-id-123", meta.id());
        assertEquals("My Scene", meta.displayName());
    }

    @Test
    void setters_updateValues() {
        SceneMetadata meta = new SceneMetadata();
        meta.setId("new-id");
        meta.setDisplayName("New Name");
        assertEquals("new-id", meta.id());
        assertEquals("New Name", meta.displayName());
    }
}
