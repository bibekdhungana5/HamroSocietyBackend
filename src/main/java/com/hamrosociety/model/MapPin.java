package com.hamrosociety.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** An optional point on the map, stored in the row of a complaint or an alert. */
@Getter @NoArgsConstructor @AllArgsConstructor
@Embeddable
public class MapPin {

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(length = 150)
    private String locationName;
}
