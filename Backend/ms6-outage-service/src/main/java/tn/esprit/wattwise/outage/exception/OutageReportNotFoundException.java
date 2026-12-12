package tn.esprit.wattwise.outage.exception;

/** Thrown when no report has the requested id. Becomes a 404 Not Found. */
public class OutageReportNotFoundException extends RuntimeException {

    public OutageReportNotFoundException(String id) {
        super("Outage report not found: " + id);
    }
}
