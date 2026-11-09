import model.*;

public class Main {
    public static void main(String[] args) {
        RescueTeam team = new RescueTeam("T01", "Wing Rescue", 2);
        team.addMember("Nimal");
        team.addAnimalCategory("Bird");
        team.addSkill("Climbing");
        team.addEquipment(new Equipment("E01", "Ladder", "Climbing"));

        System.out.println("Handles bird: " + team.handlesAnimalType("bird"));
        System.out.println("Has skill Climbing: " + team.hasSkill("Climbing"));
        System.out.println("Has Ladder: " + team.hasEquipment("Ladder"));
        System.out.println("Has Net: " + team.hasEquipment("Net"));
        System.out.println("Available: " + team.isAvailable());

        team.incrementWorkload();
        team.incrementWorkload();   // reaches the maximum of 2
        System.out.println("After 2 incidents, available: " + team.isAvailable());
        System.out.println("Status: " + team.getStatus());

        team.decrementWorkload();
        System.out.println("After finishing one, available: " + team.isAvailable());
    }
}