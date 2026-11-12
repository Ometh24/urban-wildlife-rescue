package model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class IncidentManager {
    private static final String[] VALID_STATUSES =
            {"Pending Assignment", "Assigned", "In Progress", "Completed"};

    private List<RescueIncident> incidents;
    private List<RescueTeam> teams;
    private PriorityCalculator priorityCalculator;
    private TeamMatcher teamMatcher;
    private int nextIncidentNumber;

    public IncidentManager() {
        incidents = new ArrayList<>();
        teams = new ArrayList<>();
        priorityCalculator = new PriorityCalculator();   // created here: composition
        teamMatcher = new TeamMatcher();
        nextIncidentNumber = 1;
    }

    //Report Incident

    public RescueIncident createIncident(Map<String, String> details) {
        String location = details.get("location");
        if (location == null || location.trim().isEmpty()) {
            throw new IllegalArgumentException("Location is missing");
        }
        Animal animal = createAnimal(details.get("animalType"),
                details.get("species"), details.get("animalFlag"));
        String id = generateIncidentID();
        int count = Integer.parseInt(details.get("count"));
        boolean danger = Boolean.parseBoolean(details.get("danger"));

        RescueIncident incident = new RescueIncident(id, animal, details.get("condition"),
                location, count, danger, details.get("requirements"), details.get("contact"));

        int score = priorityCalculator.calculatePriority(incident);
        incident.setPriorityScore(score);
        incident.setPriorityCategory(priorityCalculator.determineCategory(score));

        incidents.add(incident);
        return incident;
    }

    // used later when incidents are loaded from a CSV file

    public void addIncident(RescueIncident incident) {
        if (findIncident(incident.getIncidentID()) != null) {
            throw new IllegalArgumentException("Duplicate incident ID: " + incident.getIncidentID());
        }
        incidents.add(incident);
    }

    private Animal createAnimal(String type, String species, String flag) {
        if (type == null) {
            throw new IllegalArgumentException("Animal type is missing");
        }
        boolean extra = Boolean.parseBoolean(flag);   // canFly / venomous / needsSedation
        if (type.equalsIgnoreCase("bird")) {
            return new Bird(species, extra);
        } else if (type.equalsIgnoreCase("reptile")) {
            return new Reptile(species, extra);
        } else if (type.equalsIgnoreCase("mammal")) {
            return new Mammal(species, extra);
        }
        throw new IllegalArgumentException("Invalid animal type: " + type);
    }

    private String generateIncidentID() {
        String id = String.format("INC-%03d", nextIncidentNumber);
        nextIncidentNumber++;
        while (findIncident(id) != null) {      // skip IDs that already exist
            id = String.format("INC-%03d", nextIncidentNumber);
            nextIncidentNumber++;
        }
        return id;
    }

    // Register Rescue Team

    public void registerTeam(RescueTeam team) {
        if (findTeam(team.getTeamID()) != null) {
            throw new IllegalArgumentException("Duplicate team ID: " + team.getTeamID());
        }
        teams.add(team);
    }

    // View Incident

    public List<RescueIncident> getIncidentsSortedByPriority() {
        List<RescueIncident> sorted = new ArrayList<>(incidents);   // a copy
        for (int i = 0; i < sorted.size() - 1; i++) {
            for (int j = 0; j < sorted.size() - 1 - i; j++) {
                if (sorted.get(j).getPriorityScore() < sorted.get(j + 1).getPriorityScore()) {
                    RescueIncident temp = sorted.get(j);
                    sorted.set(j, sorted.get(j + 1));
                    sorted.set(j + 1, temp);
                }
            }
        }
        return sorted;
    }

    //Search Available Teams

    public List<RescueTeam> findSuitableTeams(RescueIncident incident) {
        return teamMatcher.findSuitableTeams(incident, teams);
    }

    // Assign Rescue Team

    public boolean assignTeamToIncident(String incidentID, String teamID) {
        RescueIncident incident = findIncident(incidentID);
        RescueTeam team = findTeam(teamID);
        if (incident == null || team == null) {
            return false;
        }
        if (!incident.getStatus().equals("Pending Assignment")) {
            return false;                       // already assigned or finished
        }
        if (!teamMatcher.validateMatching(incident, team)) {
            return false;                       // unavailable, wrong animal or missing equipment
        }
        incident.setAssignedTeam(team);
        incident.setStatus("Assigned");
        team.incrementWorkload();
        return true;
    }

    // Update Incident Status

    public boolean updateIncidentStatus(String incidentID, String newStatus) {
        RescueIncident incident = findIncident(incidentID);
        if (incident == null || !isValidStatus(newStatus)) {
            return false;
        }
        if (incident.getStatus().equals("Completed")) {
            return false;                       // a completed incident can't change again
        }
        incident.setStatus(newStatus);
        if (newStatus.equals("Completed") && incident.getAssignedTeam() != null) {
            incident.getAssignedTeam().decrementWorkload();
        }
        return true;
    }

    private boolean isValidStatus(String status) {
        for (int i = 0; i < VALID_STATUSES.length; i++) {
            if (VALID_STATUSES[i].equals(status)) {
                return true;
            }
        }
        return false;
    }

    //Generate Rescue Report

    public String generateRescueReport() {
        String completed = "";
        String pending = "";
        int completedCount = 0;
        int pendingCount = 0;
        for (int i = 0; i < incidents.size(); i++) {
            RescueIncident inc = incidents.get(i);
            if (inc.getStatus().equals("Completed")) {
                completed += "  " + inc + "\n";
                completedCount++;
            } else {
                pending += "  " + inc + "\n";
                pendingCount++;
            }
        }
        return "RESCUE REPORT\n"
                + "Completed incidents: " + completedCount + "\n" + completed
                + "Pending incidents: " + pendingCount + "\n" + pending;
    }

    //helpers

    public RescueIncident findIncident(String incidentID) {
        for (int i = 0; i < incidents.size(); i++) {
            if (incidents.get(i).getIncidentID().equalsIgnoreCase(incidentID)) {
                return incidents.get(i);
            }
        }
        return null;
    }

    public RescueTeam findTeam(String teamID) {
        for (int i = 0; i < teams.size(); i++) {
            if (teams.get(i).getTeamID().equalsIgnoreCase(teamID)) {
                return teams.get(i);
            }
        }
        return null;
    }

    public List<RescueIncident> getIncidents() { return incidents; }
    public List<RescueTeam> getTeams() { return teams; }
}