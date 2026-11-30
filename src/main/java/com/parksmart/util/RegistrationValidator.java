package com.parksmart.util;

import com.parksmart.exception.InvalidVehicleException;

import java.util.regex.Pattern;

/**
 * Normalises and validates Indian vehicle registration numbers.
 * <ul>
 *   <li>Standard format: state code, district number, 0-3 series letters, 4 digits,
 *       e.g. {@code PB10AB1234}, {@code DL3C1234}.</li>
 *   <li>Bharat (BH) series: year, "BH", 4 digits, 1-2 letters, e.g. {@code 22BH1234AA}.</li>
 * </ul>
 * Users may type spaces or hyphens ({@code "pb 10-ab 1234"}); they are removed first.
 */
public final class RegistrationValidator {

    private static final Pattern STANDARD = Pattern.compile("^[A-Z]{2}[0-9]{1,2}[A-Z]{0,3}[0-9]{4}$");
    private static final Pattern BHARAT = Pattern.compile("^[0-9]{2}BH[0-9]{4}[A-Z]{1,2}$");

    private RegistrationValidator() {
    }

    /** Trim, uppercase and strip spaces/hyphens. Returns "" for null. */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toUpperCase().replaceAll("[\\s-]", "");
    }

    public static boolean isValid(String normalized) {
        return normalized != null
                && (STANDARD.matcher(normalized).matches() || BHARAT.matcher(normalized).matches());
    }

    /**
     * Normalises and validates in one step.
     *
     * @return the normalised registration number
     * @throws InvalidVehicleException if empty or not a valid format
     */
    public static String validate(String raw) throws InvalidVehicleException {
        String reg = normalize(raw);
        if (reg.isEmpty()) {
            throw new InvalidVehicleException("Registration number is required.");
        }
        if (!isValid(reg)) {
            throw new InvalidVehicleException("'" + raw.trim() + "' is not a valid Indian registration number "
                    + "(e.g. PB10AB1234 or 22BH1234AA).");
        }
        return reg;
    }
}
