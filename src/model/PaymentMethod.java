package model;

/** Abstraction for the ways a customer can pay (interface + polymorphism). */
public interface PaymentMethod {
    /** Short description stored with the payment record. */
    String describe();

    /** Throws util.ValidationException when the details are unusable. */
    void validate();
}
