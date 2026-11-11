import model.*;

public class Main {
    public static void main(String[] args) {
        PriorityCalculator calc = new PriorityCalculator();

        RescueIncident[] incidents = {
                new RescueIncident("INC-001", new Bird("Owl", true), "Injured",
                        "Galle Road, Colombo 3", 1, true, "Ladder", "0771234567"),
                new RescueIncident("INC-002", new Mammal("Fox", false), "Displaced",
                        "Park Street, Nugegoda", 1, false, "None", "0779876543"),
                new RescueIncident("INC-003", new Reptile("Monitor lizard", false), "Trapped",
                        "Rooftop, Mount Lavinia", 3, false, "Climbing gear", "0712345678"),
                new RescueIncident("INC-004", new Mammal("Dog", false), "Abandoned",
                        "Temple Lane, Kandy", 2, false, "Carrier", "0701112233")
        };

        for (int i = 0; i < incidents.length; i++) {
            int score = calc.calculatePriority(incidents[i]);
            String category = calc.determineCategory(score);
            incidents[i].setPriorityScore(score);
            incidents[i].setPriorityCategory(category);
            System.out.println(incidents[i].getIncidentID() + ": score " + score + " -> " + category);
        }
    }
}