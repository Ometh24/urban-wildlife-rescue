import concurrency.*;
import exception.*;
import model.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ConcurrencyTests {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }

    private static Map<String, String> report(int i, String location) {
        Map<String, String> d = new HashMap<>();
        d.put("animalType", "Mammal");
        d.put("species", "Fox");
        d.put("animalFlag", "false");
        d.put("condition", "Injured");
        d.put("location", location);
        d.put("count", "1");
        d.put("danger", "false");
        d.put("requirements", "None");
        d.put("contact", "077" + i);
        return d;
    }

    private static RescueTeam team(String id, int max) {
        RescueTeam t = new RescueTeam(id, "Team " + id, max);
        t.addMember("Nimal");
        t.addAnimalCategory("Mammal");
        return t;
    }

    // one attempt to assign a team to an incident, run on its own thread
    private static class AssignTask implements Callable<Boolean> {
        private IncidentManager manager;
        private String incidentID;
        AssignTask(IncidentManager manager, String incidentID) {
            this.manager = manager;
            this.incidentID = incidentID;
        }
        @Override
        public Boolean call() {
            try {
                manager.assignTeamToIncident(incidentID, "T01");
                return true;
            } catch (RescueSystemException e) {
                return false;
            }
        }
    }

    public static void main(String[] args) throws Exception {

        // ---- 1. many reports at once: every incident is kept, every ID is unique ----
        IncidentManager m1 = new IncidentManager();
        ConcurrentProcessor p1 = new ConcurrentProcessor(m1, 0, false);
        List<Map<String, String>> reports = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            reports.add(report(i, "Park Street"));
        }
        BatchResult r1 = p1.processReports(reports);
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < r1.getCreated().size(); i++) {
            ids.add(r1.getCreated().get(i).getIncidentID());
        }
        check("40 concurrent reports: 40 incidents created", r1.getCreated().size() == 40 && m1.getIncidents().size() == 40);
        check("40 concurrent reports: 40 unique IDs", ids.size() == 40);
        check("40 concurrent reports: IDs are INC-001 to INC-040", ids.contains("INC-001") && ids.contains("INC-040"));

        // ---- 2. an error inside one thread does not stop the others ----
        IncidentManager m2 = new IncidentManager();
        ConcurrentProcessor p2 = new ConcurrentProcessor(m2, 0, false);
        List<Map<String, String>> mixed = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            mixed.add(report(i, (i % 5 == 4) ? "" : "Park Street"));   // 2 reports have no location
        }
        BatchResult r2 = p2.processReports(mixed);
        check("Errors in threads: 8 created, 2 failed", r2.getCreated().size() == 8 && r2.getFailures().size() == 2);
        check("Errors in threads: failure message explains why", r2.getFailures().get(0).contains("location"));

        // ---- 3. threads really are faster ----
        int work = 100;
        IncidentManager seq = new IncidentManager();
        long start = System.currentTimeMillis();
        for (int i = 0; i < 20; i++) {
            Thread.sleep(work);
            seq.createIncident(report(i, "Park Street"));
        }
        long sequential = System.currentTimeMillis() - start;
        IncidentManager par = new IncidentManager();
        ConcurrentProcessor p3 = new ConcurrentProcessor(par, work, false);
        BatchResult r3 = p3.processReports(reports.subList(0, 20));
        long concurrent = r3.getElapsedMillis();
        System.out.println("      one at a time: " + sequential + " ms, on " + ConcurrentProcessor.THREADS
                + " threads: " + concurrent + " ms");
        check("20 reports: threads at least 30% faster", concurrent < sequential * 0.7);

        // ---- 4. no overbooking: 10 threads fight for a team that can take only 3 ----
        boolean neverOverbooked = true;
        for (int round = 0; round < 30; round++) {
            IncidentManager m4 = new IncidentManager();
            RescueTeam t = team("T01", 3);
            m4.registerTeam(t);
            List<String> incidentIDs = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                incidentIDs.add(m4.createIncident(report(i, "Park Street")).getIncidentID());
            }
            ExecutorService pool = Executors.newFixedThreadPool(10);
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int i = 0; i < incidentIDs.size(); i++) {
                futures.add(pool.submit(new AssignTask(m4, incidentIDs.get(i))));
            }
            int assigned = 0;
            for (int i = 0; i < futures.size(); i++) {
                if (futures.get(i).get()) {
                    assigned++;
                }
            }
            pool.shutdown();
            if (assigned != 3 || t.getCurrentWorkload() != 3) {
                neverOverbooked = false;
            }
        }
        check("30 rounds of 10 threads vs a team with room for 3: never overbooked", neverOverbooked);

        // ---- 5. concurrent priority calculation gives the same answers as one at a time ----
        IncidentManager m5 = new IncidentManager();
        for (int i = 0; i < 12; i++) {
            m5.createIncident(report(i, (i % 2 == 0) ? "Galle Road" : "Park Street"));
        }
        List<RescueIncident> list = m5.getIncidents();
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            expected.add(list.get(i).getPriorityScore());
            list.get(i).setPriorityScore(0);              // wipe the scores
        }
        ConcurrentProcessor p5 = new ConcurrentProcessor(m5, 0, false);
        int updated = p5.recalculatePriorities();
        boolean same = updated == 12;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getPriorityScore() != expected.get(i)) {
                same = false;
            }
        }
        check("Concurrent priorities match the one-at-a-time scores", same);

        // ---- 6. concurrent team search gives the same answers as one at a time ----
        IncidentManager m6 = new IncidentManager();
        m6.registerTeam(team("T01", 3));
        m6.registerTeam(team("T02", 2));
        for (int i = 0; i < 8; i++) {
            m6.createIncident(report(i, "Park Street"));
        }
        ConcurrentProcessor p6 = new ConcurrentProcessor(m6, 0, false);
        Map<String, List<RescueTeam>> found = p6.searchTeamsForPendingIncidents();
        boolean allMatch = found.size() == 8;
        List<RescueIncident> pending = m6.getIncidents();
        for (int i = 0; i < pending.size(); i++) {
            List<RescueTeam> alone = m6.findSuitableTeams(pending.get(i));
            List<RescueTeam> threaded = found.get(pending.get(i).getIncidentID());
            if (threaded == null || threaded.size() != alone.size()) {
                allMatch = false;
            }
        }
        check("Concurrent team search matches the one-at-a-time search (8 incidents)", allMatch);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
    }
}