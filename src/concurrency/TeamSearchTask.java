package concurrency;

import model.IncidentManager;
import model.RescueIncident;
import model.RescueTeam;
import java.util.List;
import java.util.concurrent.Callable;

// Searches for the suitable teams of ONE pending incident.
public class TeamSearchTask implements Callable<List<RescueTeam>> {
    private IncidentManager manager;
    private RescueIncident incident;
    private int workMillis;
    private boolean verbose;

    public TeamSearchTask(IncidentManager manager, RescueIncident incident,
                          int workMillis, boolean verbose) {
        this.manager = manager;
        this.incident = incident;
        this.workMillis = workMillis;
        this.verbose = verbose;
    }

    @Override
    public List<RescueTeam> call() throws Exception {
        Thread.sleep(workMillis);
        List<RescueTeam> suitable = manager.findSuitableTeams(incident);
        if (verbose) {
            System.out.println("  [" + Thread.currentThread().getName() + "] "
                    + incident.getIncidentID() + " has " + suitable.size() + " suitable team(s)");
        }
        return suitable;
    }
}