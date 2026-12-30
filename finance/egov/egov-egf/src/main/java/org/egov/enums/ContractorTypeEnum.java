package org.egov.enums;

/**
 * Supported entity types for {@code Contractor} master records.
 */
public enum ContractorTypeEnum {

    /** Partnership or proprietorship firm (registration number required). */
    FIRM("Firm"),
    /** Individual contractor (no registration number required). */
    INDIVIDUALS("Individuals"),
    /** Registered company (21-character CIN required). */
    COMPANY("Company"),
    /** Limited Liability Partnership (LLPIN required). */
    LLP("LLP");

    private String value;

    ContractorTypeEnum(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }

}
