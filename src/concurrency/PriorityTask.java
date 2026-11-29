package concurrency;

import model.PriorityCalculator;
import model.RescueIncident;
import java.util.concurrent.Callable;

// Calculates the priority score of ONE incident. It only reads the incident,
// so many of these can run at the same time without interfering.
public class PriorityTask implements Callable<Integer> {
    private PriorityCalculator calculator;
    private RescueIncident incident;
    private int workMillis;
    private boolean verbose;

    public PriorityTask(PriorityCalculator calculator, RescueIncident incident,
                        int workMillis, boolean verbose) {
        this.calculator = calculator;
        this.incident = incident;
        this.workMillis = workMillis;
        this.verbose = verbose;
    }

    @Override
    public Integer call() throws Exception {
        Thread.sleep(workMillis);
        int score = calculator.calculatePriority(incident);
        if (verbose) {
            System.out.println("  [" + Thread.currentThread().getName() + "] "
                    + incident.getIncidentID() + " score " + score);
        }
        return score;
    }
}