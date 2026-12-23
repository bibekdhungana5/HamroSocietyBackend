package com.hamrosociety.common.entity;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UuidV7GeneratorTest {

    @Test
    void makesVersion7IdsThatCarryTheCurrentTime() {
        long before = System.currentTimeMillis();
        UUID id = UuidV7Generator.next();
        long after = System.currentTimeMillis();

        assertEquals(7, id.version());
        assertEquals(2, id.variant());
        long time = id.getMostSignificantBits() >>> 16;
        assertTrue(time >= before && time <= after);
    }
}
