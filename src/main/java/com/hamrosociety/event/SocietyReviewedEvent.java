package com.hamrosociety.event;

/** reason is null when the society was approved. */
public record SocietyReviewedEvent(
        String to,
        String applicantName,
        String societyName,
        boolean approved,
        String reason
) {
}
