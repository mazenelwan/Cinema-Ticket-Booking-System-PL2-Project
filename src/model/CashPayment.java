package model;

public class CashPayment implements PaymentMethod {
    @Override
    public String describe() { return "Cash"; }

    @Override
    public void validate() { /* nothing to check for cash */ }
}
