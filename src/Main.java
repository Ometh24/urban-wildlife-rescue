import model.*;

import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        RescueTeam t1 = new RescueTeam("T01", "Wing Rescue", 2);
        t1.addAnimalCategory("Bird");
        t1.addSkill("Climbing");
        t1.addEquipment(new Equipment("E01", "Ladder", "Climbing"));

        RescueTeam t2 = new RescueTeam("T02", "Roof Rescue", 3);
        t2.addAnimalCategory("Bird");
        t2.addAnimalCategory("Reptile");
        t2.addEquipment(new Equipment("E02", "Ladder", "Climbing"));
        t2.addEquipment(new Equipment("E03", "Climbing gear", "Climbing"));
        t2.incrementWorkload();   // Roof Rescue is already handling 1 incident

        List<RescueTeam> teams = new ArrayList<>();
        teams.add(t1);
        teams.add(t2);

        TeamMatcher matcher = new TeamMatcher();

        RescueIncident[] incidents = {
                new RescueIncident("INC-001", new Bird("Owl", true), "Injured",
                        "Galle Road, Colombo 3", 1, true, "Ladder", "0771234567"),
                new RescueIncident("INC-002", new Reptile("Cobra", true), "Trapped",
                        "Rooftop, Mount Lavinia", 1, false, "Climbing gear", "0712345678"),
                new RescueIncident("INC-003", new Mammal("Fox", false), "Displaced",
                        "Park Street, Nugegoda", 1, false, "None", "0779876543")
        };

        for (int i = 0; i < incidents.length; i++) {
            List<RescueTeam> found = matcher.findSuitableTeams(incidents[i], teams);
            System.out.print(incidents[i].getIncidentID() + ": ");
            if (found.isEmpty()) {
                System.out.println("no suitable team -> Pending Assignment");
            } else {
                for (int j = 0; j < found.size(); j++) {
                    System.out.print(found.get(j).getTeamName() + " (workload "
                            + found.get(j).getCurrentWorkload() + ")");
                    if (j < found.size() - 1) {
                        System.out.print(", ");
                    }
                }
                System.out.println();
            }
        }
    }
}