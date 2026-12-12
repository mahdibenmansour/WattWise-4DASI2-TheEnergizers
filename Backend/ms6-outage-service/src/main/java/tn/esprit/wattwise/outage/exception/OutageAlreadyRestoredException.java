package tn.esprit.wattwise.outage.exception;

/** Thrown when restoring a report that is already RESTORED. Becomes a 409 Conflict. */
public class OutageAlreadyRestoredException extends RuntimeException {

    public OutageAlreadyRestoredException(String id) {
        super("Outage report " + id + " is already restored");
    }
}
