package tn.wattwise.ms2.model;

/** How the tier prices apply to a monthly consumption. */
public enum PricingMode {
    /** Each tier prices only the kWh that fall inside it. */
    PROGRESSIVE,
    /** STEG rule: the price of the tier reached applies to every kWh of the month. */
    WHOLE_CONSUMPTION
}
