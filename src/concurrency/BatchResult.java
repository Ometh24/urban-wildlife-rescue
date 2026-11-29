package concurrency;

import model.RescueIncident;
import java.util.List;

// the outcome of processing a batch of reports
public class BatchResult {
    private List<RescueIncident> created;
    private List<String> failures;
    private long elapsedMillis;

    public BatchResult(List<RescueIncident> created, List<String> failures, long elapsedMillis) {
        this.created = created;
        this.failures = failures;
        this.elapsedMillis = elapsedMillis;
    }

    public List<RescueIncident> getCreated() { return created; }
    public List<String> getFailures() { return failures; }
    public long getElapsedMillis() { return elapsedMillis; }
}