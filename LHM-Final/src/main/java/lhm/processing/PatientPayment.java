package lhm.processing;

import lhm.ocl.Ocl;

/**
 * Concrete implementor: the client pays by themselves, for example by card.
 * The card payment is simulated: a card is accepted when it has 16 digits
 * and is not the test card that is always declined.
 * The card number is checked when the object is created and is not kept: only
 * the last four digits remain (note 10 and risk R5 of Assignment 1).
 */
public class PatientPayment implements PaymentProcessor {

    /** Test card number that the simulated bank always declines. */
    public static final String DECLINED_CARD = "4000000000000002";

    private final boolean cardAccepted;
    private final String lastFour;

    public PatientPayment(String rawCardNumber) {
        // a number typed in groups ("4111 1111 1111 1111" or with dashes) is the same card
        String cardNumber = rawCardNumber == null ? null : rawCardNumber.replaceAll("[ -]", "");
        this.cardAccepted = cardNumber != null && cardNumber.matches("\\d{16}") && !DECLINED_CARD.equals(cardNumber);
        this.lastFour = cardNumber != null && cardNumber.length() >= 4
                ? cardNumber.substring(cardNumber.length() - 4) : null;
    }

    /** The only part of the card number that is kept (null when no usable number was given). */
    public String getCardLastFour() {
        return lastFour;
    }

    @Override
    public boolean processPayment(double amount, String category) {
        Ocl.pre("PRE-15", () -> amount > 0);
        return chargeCard(amount);
    }

    /** Takes the card payment (messages 27 and 28 of Figure 3). */
    private boolean chargeCard(double amount) {
        return cardAccepted;
    }
}
