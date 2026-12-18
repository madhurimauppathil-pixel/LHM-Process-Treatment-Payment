package lhm.payment;

import java.util.ArrayList;
import java.util.List;

import lhm.ocl.Constrained;
import lhm.ocl.Ocl;

/** Data type: what the client gives when paying (payer type, policy number, card number). */
public class PaymentDetails implements Constrained {

    private final PayerType payerType;
    private final String policyNo;
    private final String cardNumber;

    public PaymentDetails(PayerType payerType, String policyNo, String cardNumber) {
        this.payerType = payerType;
        this.policyNo = policyNo;
        this.cardNumber = cardNumber;
        Ocl.assertInvariants(this);
    }

    /** The client pays by themselves with a card. */
    public static PaymentDetails client(String cardNumber) {
        return new PaymentDetails(PayerType.CLIENT, null, cardNumber);
    }

    /** The policy pays its share; the card is used for any balance (it may be null when full cover is expected). */
    public static PaymentDetails insurer(String policyNo, String cardNumber) {
        return new PaymentDetails(PayerType.INSURER, policyNo, cardNumber);
    }

    public PayerType getPayerType() {
        return payerType;
    }

    public String getPolicyNo() {
        return policyNo;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = new ArrayList<String>();
        // context PaymentDetails inv INV-15:
        //   (self.payerType = INSURER implies self.policyNo->notEmpty()) and
        //   (self.payerType = CLIENT implies self.cardNumber->notEmpty())
        Ocl.check(violated, "INV-15",
                Ocl.implies(payerType == PayerType.INSURER, Ocl.notEmpty(policyNo))
                        && Ocl.implies(payerType == PayerType.CLIENT, Ocl.notEmpty(cardNumber)));
        return violated;
    }
}
