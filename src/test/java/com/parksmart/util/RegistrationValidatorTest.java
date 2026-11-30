package com.parksmart.util;

import com.parksmart.exception.InvalidVehicleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationValidatorTest {

    @Test
    void normalizeRemovesSpacesAndHyphensAndUppercases() {
        assertEquals("PB10AB1234", RegistrationValidator.normalize("  pb 10-ab 1234 "));
        assertEquals("", RegistrationValidator.normalize(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PB10AB1234", "DL3C1234", "CH01A0001", "HR26DK8337", "MH12ABC1234", "KA011234", "22BH1234AA", "21BH0001A"})
    void validFormatsAreAccepted(String reg) {
        assertTrue(RegistrationValidator.isValid(reg), reg);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "PB", "1234", "PB10AB123", "PB10ABCD1234", "P10AB1234", "PB10AB12345", "22BH1234", "22BH1234ABC", "PB-10-AB-12#4"})
    void invalidFormatsAreRejected(String reg) {
        assertFalse(RegistrationValidator.isValid(RegistrationValidator.normalize(reg)), reg);
    }

    @Test
    void validateReturnsNormalizedValue() throws Exception {
        assertEquals("PB10AB1234", RegistrationValidator.validate("pb-10-ab-1234"));
    }

    @Test
    void validateRejectsEmptyAndBadInput() {
        InvalidVehicleException e = assertThrows(InvalidVehicleException.class, () -> RegistrationValidator.validate("  "));
        assertTrue(e.getMessage().contains("required"));
        assertThrows(InvalidVehicleException.class, () -> RegistrationValidator.validate(null));
        assertThrows(InvalidVehicleException.class, () -> RegistrationValidator.validate("ABC"));
    }
}
