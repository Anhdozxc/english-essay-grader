package com.bandcraft.ai.user.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.math.BigDecimal;

public class TargetBandValidator implements ConstraintValidator<ValidTargetBand, BigDecimal> {

    private static final BigDecimal MIN_BAND = new BigDecimal("4.0");
    private static final BigDecimal MAX_BAND = new BigDecimal("9.0");
    private static final BigDecimal STEP = new BigDecimal("0.5");

    @Override
    public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
        if (value == null) {
            return true; // @NotNull handles nullability explicitly
        }
        if (value.compareTo(MIN_BAND) < 0 || value.compareTo(MAX_BAND) > 0) {
            return false;
        }
        return value.remainder(STEP).compareTo(BigDecimal.ZERO) == 0;
    }
}
