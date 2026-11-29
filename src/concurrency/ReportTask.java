package concurrency;

import model.IncidentManager;
import model.RescueIncident;
import java.util.Map;
import java.util.concurrent.Callable;

// One incoming report. A Callable is a task that runs on a thread and gives back a result.
public class ReportTask implements Callable<RescueIncident> {
    private IncidentManager manager;
    private Map<String, String> details;
    private int number;
    private int workMillis;
    private boolean verbose;

    public ReportTask(IncidentManager manager, Map<String, String> details,
                      int number, int workMillis, boolean verbose) {
        this.manager = manager;
        this.details = details;
        this.number = number;
        this.workMillis = workMillis;
        this.verbose = verbose;
    }

    @Override
    public RescueIncident call() throws Exception {
        String thread = Thread.currentThread().getName();
        if (verbose) {
            System.out.println("  [" + thread + "] taking report " + number);
        }
        Thread.sleep(workMillis);                       // pretend the report takes time to process
        RescueIncident incident = manager.createIncident(details);   // may throw an exception
        if (verbose) {
            System.out.println("  [" + thread + "] report " + number + " -> "
                    + incident.getIncidentID() + " (" + incident.getPriorityCategory() + ")");
        }
        return incident;
    }
}