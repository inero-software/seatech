package pl.inero.seatech.noa.entity;

public enum NoaState {
    /**
     * Not yet submitted by the shipping agent/ship admin.
     */
    PRIVATE,

    /**
     * Created automatically on arrival of a vessel without a NoA.
     */
    AUTO_DRAFT,

    /**
     * Submitted and visible to the port staff.
     */
    SUBMITTED,

    /**
     * Arrival cancelled by the shipping agent/ship admin.
     */
    CANCELLED,

    /**
     * Arrival confirmed by the port staff.
     */
    CONFIRMED,

    /**
     * Arrival rejected by the port staff.
     */
    REJECTED,

    /**
     * Shipping agent/ship admin noticed about departure.
     */
    NOTICED_ABT_DEPARTURE,

    /**
     * Port coordinator verified the data in the NoA.
     */
    VERIFIED,

    /**
     * Port controller exported the invoice data.
     */
    COMPLETED,
}
