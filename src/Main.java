import model.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        IncidentManager manager = new IncidentManager();

        // ----- register three teams -----
        RescueTeam t1 = new RescueTeam("T01", "Wing Rescue", 2);
        t1.addAnimalCategory("Bird");
        t1.addSkill("Climbing");
        t1.addEquipment(new Equipment("E01", "Ladder", "Climbing"));

        RescueTeam t2 = new RescueTeam("T02", "Roof Rescue", 3);
        t2.addAnimalCategory("Bird");
        t2.addAnimalCategory("Reptile");
        t2.addEquipment(new Equipment("E02", "Ladder", "Climbing"));
        t2.addEquipment(new Equipment("E03", "Climbing gear", "Climbing"));

        RescueTeam t3 = new RescueTeam("T03", "Ground Rescue", 2);
        t3.addAnimalCategory("Mammal");
        t3.addEquipment(new Equipment("E04", "Carrier", "Transport"));

        manager.registerTeam(t1);
        manager.registerTeam(t2);
        manager.registerTeam(t3);

        // ----- four incident reports -----
        manager.createIncident(makeReport("Bird", "Owl", "true", "Injured",
                "Galle Road, Colombo 3", "1", "true", "Ladder", "0771234567"));
        manager.createIncident(makeReport("Reptile", "Cobra", "true", "Trapped",
                "Rooftop, Mount Lavinia", "1", "false", "Climbing gear", "0712345678"));
        manager.createIncident(makeReport("Mammal", "Fox", "false", "Displaced",
                "Park Street, Nugegoda", "1", "false", "Net", "0779876543"));
        manager.createIncident(makeReport("Mammal", "Dog", "false", "Abandoned",
                "Temple Lane, Kandy", "2", "false", "Carrier", "0701112233"));

        // ----- view incidents, highest priority first -----
        System.out.println("=== Incidents by priority ===");
        List<RescueIncident> sorted = manager.getIncidentsSortedByPriority();
        for (int i = 0; i < sorted.size(); i++) {
            System.out.println("  [" + sorted.get(i).getPriorityScore() + "] " + sorted.get(i));
        }

        // ----- find and assign teams -----
        System.out.println();
        System.out.println("=== Assigning teams ===");
        for (int i = 0; i < sorted.size(); i++) {
            RescueIncident inc = sorted.get(i);
            List<RescueTeam> suitable = manager.findSuitableTeams(inc);
            if (suitable.isEmpty()) {
                System.out.println(inc.getIncidentID() + ": no suitable team, stays Pending Assignment");
            } else {
                String names = "";
                for (int j = 0; j < suitable.size(); j++) {
                    names += suitable.get(j).getTeamName();
                    if (j < suitable.size() - 1) {
                        names += ", ";
                    }
                }
                System.out.println(inc.getIncidentID() + ": suitable -> " + names);
                RescueTeam best = suitable.get(0);
                boolean ok = manager.assignTeamToIncident(inc.getIncidentID(), best.getTeamID());
                System.out.println(inc.getIncidentID() + ": assigned to " + best.getTeamID() + " = " + ok);
            }
        }

        // ----- error checks -----
        System.out.println();
        System.out.println("=== Error checks ===");
        System.out.println("Assign T01 to INC-003 (wrong animal): "
                + manager.assignTeamToIncident("INC-003", "T01"));
        System.out.println("Assign T01 to INC-001 (already assigned): "
                + manager.assignTeamToIncident("INC-001", "T01"));
        System.out.println("Invalid status 'Finished': "
                + manager.updateIncidentStatus("INC-001", "Finished"));
        System.out.println("Complete INC-001: "
                + manager.updateIncidentStatus("INC-001", "Completed"));
        System.out.println("T01 workload now: " + t1.getCurrentWorkload());
        System.out.println("Complete INC-001 again: "
                + manager.updateIncidentStatus("INC-001", "Completed"));

        // ----- report -----
        System.out.println();
        System.out.println("=== Report ===");
        System.out.print(manager.generateRescueReport());
    }

    // builds the details for one report (this is what the console menu will do later)
    private static Map<String, String> makeReport(String animalType, String species,
                                                  String animalFlag, String condition, String location, String count,
                                                  String danger, String requirements, String contact) {
        Map<String, String> details = new HashMap<>();
        details.put("animalType", animalType);
        details.put("species", species);
        details.put("animalFlag", animalFlag);
        details.put("condition", condition);
        details.put("location", location);
        details.put("count", count);
        details.put("danger", danger);
        details.put("requirements", requirements);
        details.put("contact", contact);
        return details;
    }
}