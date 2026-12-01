package org.cargo.service.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@AllArgsConstructor
public class PromoCode {
    private final String code;
    private final double discountPercent;
}