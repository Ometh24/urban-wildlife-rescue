package concurrency;

import model.IncidentManager;
import model.PriorityCalculator;
import model.RescueIncident;
import model.RescueTeam;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

// Runs the three kinds of work from the brief on a pool of threads:
//   a) processing several incoming reports
//   b) calculating incident priorities
//   c) searching teams for several pending incidents
public class ConcurrentProcessor {
    public static final int THREADS = 4;

    private IncidentManager manager;
    private PriorityCalculator calculator;
    private int workMillis;       // pretend processing time per task
    private boolean verbose;

    public ConcurrentProcessor(IncidentManager manager, int workMillis, boolean verbose) {
        this.manager = manager;
        this.calculator = new PriorityCalculator();
        this.workMillis = workMillis;
        this.verbose = verbose;
    }

    // ---------- a) process incoming reports ----------
    public BatchResult processReports(List<Map<String, String>> reports) {
        long start = System.currentTimeMillis();
        List<RescueIncident> created = new ArrayList<>();
        List<String> failures = new ArrayList<>();

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<RescueIncident>> futures = new ArrayList<>();
            for (int i = 0; i < reports.size(); i++) {
                futures.add(pool.submit(new ReportTask(manager, reports.get(i), i + 1, workMillis, verbose)));
            }
            for (int i = 0; i < futures.size(); i++) {
                try {
                    created.add(futures.get(i).get());          // waits for that task to finish
                } catch (ExecutionException e) {
                    // the exception thrown inside the task arrives here, wrapped
                    failures.add("Report " + (i + 1) + ": " + e.getCause().getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    failures.add("Report " + (i + 1) + ": interrupted");
                }
            }
        } finally {
            pool.shutdown();                                     // always release the threads
        }
        return new BatchResult(created, failures, System.currentTimeMillis() - start);
    }

    // ---------- b) calculate priorities ----------
    // the threads only calculate; this method applies the results afterwards,
    // so no two threads ever write to the same incident
    public int recalculatePriorities() {
        List<RescueIncident> incidents = manager.getIncidents();
        int updated = 0;
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < incidents.size(); i++) {
                futures.add(pool.submit(new PriorityTask(calculator, incidents.get(i), workMillis, verbose)));
            }
            for (int i = 0; i < futures.size(); i++) {
                try {
                    int score = futures.get(i).get();
                    incidents.get(i).setPriorityScore(score);
                    incidents.get(i).setPriorityCategory(calculator.determineCategory(score));
                    updated++;
                } catch (ExecutionException e) {
                    System.out.println("Priority not updated for " + incidents.get(i).getIncidentID()
                            + ": " + e.getCause().getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        } finally {
            pool.shutdown();
        }
        return updated;
    }

    // ---------- c) search teams for pending incidents ----------
    // returns: incident ID -> suitable teams (an empty list means it stays Pending Assignment)
    public Map<String, List<RescueTeam>> searchTeamsForPendingIncidents() {
        List<RescueIncident> all = manager.getIncidentsSortedByPriority();
        List<RescueIncident> pending = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getStatus().equals("Pending Assignment")) {
                pending.add(all.get(i));
            }
        }
        Map<String, List<RescueTeam>> results = new LinkedHashMap<>();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<List<RescueTeam>>> futures = new ArrayList<>();
            for (int i = 0; i < pending.size(); i++) {
                futures.add(pool.submit(new TeamSearchTask(manager, pending.get(i), workMillis, verbose)));
            }
            for (int i = 0; i < futures.size(); i++) {
                try {
                    results.put(pending.get(i).getIncidentID(), futures.get(i).get());
                } catch (ExecutionException e) {
                    results.put(pending.get(i).getIncidentID(), new ArrayList<RescueTeam>());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        } finally {
            pool.shutdown();
        }
        return results;
    }
}