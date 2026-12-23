package com.hamrosociety.common.entity;

import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.id.uuid.UuidValueGenerator;

import java.security.SecureRandom;
import java.util.UUID;

/**
 * UUIDv7: the first 48 bits are the current time in milliseconds, the rest is random.
 * New ids are therefore roughly in time order, which keeps MySQL primary key inserts fast.
 * Hibernate 6 has no built-in version 7 (it arrives in Hibernate 7), so we make our own.
 */
public class UuidV7Generator implements UuidValueGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public UUID generateUuid(SharedSessionContractImplementor session) {
        return next();
    }

    public static UUID next() {
        long high = (System.currentTimeMillis() << 16) | 0x7000L | RANDOM.nextInt(1 << 12);   // time + version 7
        long low = (RANDOM.nextLong() & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;           // standard variant bits
        return new UUID(high, low);
    }
}
