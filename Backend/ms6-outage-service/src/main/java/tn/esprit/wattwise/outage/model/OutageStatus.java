package tn.esprit.wattwise.outage.model;

/**
 * Life cycle of a power cut report:
 * ACTIVE while the power is off, RESTORED once the household says it is back.
 */
public enum OutageStatus {
    ACTIVE,
    RESTORED
}
