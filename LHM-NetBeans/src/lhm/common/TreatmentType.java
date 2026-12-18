package lhm.common;

/** The four treatment types of the Bridge (what is paid for). */
public enum TreatmentType {
    OPERATION, VACCINATION, CONSULTATION, MEDICINE;

    /** Reads the type from text such as "MEDICINE" (used for the invoiceId). */
    public static TreatmentType parse(String text) {
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Unknown treatment type: " + text);
        }
    }
}
