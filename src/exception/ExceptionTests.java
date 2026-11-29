package exception;

import exception.*;
import model.*;
import java.util.HashMap;
import java.util.Map;

public class ExceptionTests {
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

    // a valid report that each test then breaks in one place
    private static Map<String, String> validReport() {
        Map<String, String> d = new HashMap<>();
        d.put("animalType", "Bird");
        d.put("species", "Owl");
        d.put("animalFlag", "true");
        d.put("condition", "Injured");
        d.put("location", "Galle Road, Colombo 3");
        d.put("count", "1");
        d.put("danger", "true");
        d.put("requirements", "Ladder");
        d.put("contact", "0771234567");
        return d;
    }

    public static void main(String[] args) throws Exception {
        IncidentManager manager = new IncidentManager();

        RescueTeam full = new RescueTeam("T01", "Wing Rescue", 2);
        full.addMember("Nimal");
        full.addAnimalCategory("Bird");
        full.addEquipment(new Equipment("E1", "Ladder", "General"));
        manager.registerTeam(full);

        RescueTeam noLadder = new RescueTeam("T02", "Net Team", 2);
        noLadder.addMember("Kasun");
        noLadder.addAnimalCategory("Bird");
        noLadder.addEquipment(new Equipment("E2", "Net", "General"));
        manager.registerTeam(noLadder);

        RescueTeam away = new RescueTeam("T03", "Night Team", 2);
        away.addMember("Amal");
        away.addAnimalCategory("Bird");
        away.addEquipment(new Equipment("E3", "Ladder", "General"));
        away.setStatus("Unavailable");
        manager.registerTeam(away);

        // a) invalid animal type
        try {
            Map<String, String> d = validReport();
            d.put("animalType", "Fish");
            manager.createIncident(d);
            check("Invalid animal type", false);
        } catch (InvalidAnimalTypeException e) {
            check("Invalid animal type -> " + e.getMessage(), true);
        }

        // b) invalid priority information
        try {
            Map<String, String> d = validReport();
            d.put("condition", "Lost");
            manager.createIncident(d);
            check("Invalid priority (condition)", false);
        } catch (InvalidPriorityException e) {
            check("Invalid priority (condition) -> " + e.getMessage(), true);
        }
        try {
            Map<String, String> d = validReport();
            d.put("count", "abc");
            manager.createIncident(d);
            check("Invalid priority (count)", false);
        } catch (InvalidPriorityException e) {
            check("Invalid priority (count) -> " + e.getMessage(), true);
        }

        // c) missing location
        try {
            Map<String, String> d = validReport();
            d.put("location", "   ");
            manager.createIncident(d);
            check("Missing location", false);
        } catch (MissingLocationException e) {
            check("Missing location -> " + e.getMessage(), true);
        }

        // d) invalid team information
        try {
            RescueTeam bad = new RescueTeam("T09", "Empty Team", 2);   // no members, no categories
            manager.registerTeam(bad);
            check("Invalid team", false);
        } catch (InvalidTeamException e) {
            check("Invalid team -> " + e.getMessage(), true);
        }

        // e) duplicate incident ID
        RescueIncident first = manager.createIncident(validReport());
        try {
            manager.addIncident(first);   // same ID again
            check("Duplicate incident ID", false);
        } catch (DuplicateIncidentException e) {
            check("Duplicate incident ID -> " + e.getMessage(), true);
        }

        // h) assigning an unavailable team
        try {
            manager.assignTeamToIncident(first.getIncidentID(), "T03");
            check("Unavailable team", false);
        } catch (TeamUnavailableException e) {
            check("Unavailable team -> " + e.getMessage(), true);
        }

        // i) assigning a team without the required equipment
        try {
            manager.assignTeamToIncident(first.getIncidentID(), "T02");
            check("Missing equipment", false);
        } catch (MissingEquipmentException e) {
            check("Missing equipment -> " + e.getMessage(), true);
        }

        // a correct assignment must still work
        manager.assignTeamToIncident(first.getIncidentID(), "T01");
        check("Valid assignment works", first.getStatus().equals("Assigned")
                && full.getCurrentWorkload() == 1);

        // f) invalid CSV data and g) file read/write failures: tested after FileManager is built

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
    }
}