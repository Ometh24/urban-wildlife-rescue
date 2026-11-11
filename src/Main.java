import model.*;

public class Main {
    public static void main(String[] args) {
        Animal owl = new Bird("Owl", true);
        RescueIncident inc = new RescueIncident("INC-001", owl, "Injured",
                "Galle Road, Colombo 3", 1, true, "Ladder", "0771234567");
        System.out.println(inc);

        RescueTeam team = new RescueTeam("T01", "Wing Rescue", 2);
        inc.setAssignedTeam(team);
        inc.setStatus("Assigned");
        System.out.println(inc);
    }
}