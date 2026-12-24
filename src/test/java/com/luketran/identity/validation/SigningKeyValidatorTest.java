package com.luketran.identity.validation;

import com.luketran.identity.dto.request.AppCreateRequest;
import jakarta.validation.Validation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class SigningKeyValidatorTest {

    static Stream<Arguments> keys() {
        return Stream.of(
                arguments(null, true),
                arguments("", false),
                arguments("a".repeat(63), false),
                arguments("a".repeat(64), true),
                arguments("é".repeat(31) + "a", false),
                arguments("é".repeat(32), true),
                arguments("a".repeat(128), true)
        );
    }

    @ParameterizedTest
    @MethodSource("keys")
    void checksUtf8ByteLength(String key, boolean expected) {
        assertThat(new SigningKeyValidator().isValid(key, null)).isEqualTo(expected);
    }

    @Test
    void requestCombinesRequiredValueByteMinimumAndStringMaximum() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertThat(validator.validateValue(AppCreateRequest.class, "signingKey", null))
                    .singleElement().satisfies(v ->
                            assertThat(v.getConstraintDescriptor().getAnnotation()).isInstanceOf(NotBlank.class));
            assertThat(validator.validateValue(AppCreateRequest.class, "signingKey", "a".repeat(129)))
                    .singleElement().satisfies(v ->
                            assertThat(v.getConstraintDescriptor().getAnnotation()).isInstanceOf(Size.class));
            assertThat(validator.validateValue(AppCreateRequest.class, "signingKey", "é".repeat(32))).isEmpty();
        }
    }
}
