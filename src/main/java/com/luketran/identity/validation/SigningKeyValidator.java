package com.luketran.identity.validation;

import com.luketran.identity.security.SigningKeyPolicy;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SigningKeyValidator implements ConstraintValidator<ValidSigningKey, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || SigningKeyPolicy.hasMinimumLength(value);
    }
}
