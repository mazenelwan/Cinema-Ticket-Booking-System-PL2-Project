package model;

import util.Check;

/** Simulated card payment: no gateway is contacted and only the last 4 digits are kept. */
public class CardPayment implements PaymentMethod {
    private final String number;

    public CardPayment(String number) {
        this.number = number == null ? "" : number.replaceAll("[\\s-]", "");
    }

    @Override
    public String describe() {
        return "Card ****" + number.substring(Math.max(0, number.length() - 4));
    }

    @Override
    public void validate() {
        Check.that(number.matches("\\d{16}"), "Card number must contain 16 digits.");
    }
}
