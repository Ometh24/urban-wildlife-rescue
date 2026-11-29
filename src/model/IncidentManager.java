package model;

import exception.DuplicateIncidentException;
import exception.InvalidAnimalTypeException;
import exception.InvalidPriorityException;
import exception.InvalidTeamException;
import exception.MissingLocationException;
import exception.RescueSystemException;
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

    // Report Incident

    public synchronized RescueIncident createIncident(Map<String, String> details)
            throws RescueSystemException {
        String location = details.get("location");
        if (location == null || location.trim().isEmpty()) {
            throw new MissingLocationException("The incident location is missing");
        }
        Animal animal = createAnimal(details.get("animalType"),
                details.get("species"), details.get("animalFlag"));

        int count;
        try {
            count = Integer.parseInt(details.get("count"));
        } catch (NumberFormatException e) {
            throw new InvalidPriorityException("The number of animals must be a whole number");
        }
        boolean danger = Boolean.parseBoolean(details.get("danger"));

        String id = generateIncidentID();
        RescueIncident incident = new RescueIncident(id, animal, details.get("condition"),
                location, count, danger, details.get("requirements"), details.get("contact"));

        int score = priorityCalculator.calculatePriority(incident);   // may throw
        incident.setPriorityScore(score);
        incident.setPriorityCategory(priorityCalculator.determineCategory(score));

        incidents.add(incident);
        nextIncidentNumber++;       // only now is the ID used up
        return incident;
    }

    //loaded from a CSV file

    public synchronized void addIncident(RescueIncident incident) throws DuplicateIncidentException {
        if (findIncident(incident.getIncidentID()) != null) {
            throw new DuplicateIncidentException("Duplicate incident ID: " + incident.getIncidentID());
        }
        incidents.add(incident);
    }

    private Animal createAnimal(String type, String species, String flag)
            throws InvalidAnimalTypeException {
        return AnimalFactory.create(type, species, Boolean.parseBoolean(flag));
    }

    // the next free ID; the counter only moves on once an incident is really recorded

    private String generateIncidentID() {
        while (findIncident(String.format("INC-%03d", nextIncidentNumber)) != null) {
            nextIncidentNumber++;      // skip IDs that already exist (e.g. loaded from CSV)
        }
        return String.format("INC-%03d", nextIncidentNumber);
    }

    //Register Rescue Team
    public synchronized void registerTeam(RescueTeam team) throws InvalidTeamException {
        if (team.getTeamID() == null || team.getTeamID().trim().isEmpty()) {
            throw new InvalidTeamException("The team ID is missing");
        }
        if (team.getTeamName() == null || team.getTeamName().trim().isEmpty()) {
            throw new InvalidTeamException("The team name is missing");
        }
        if (team.getMaxSimultaneousIncidents() < 1) {
            throw new InvalidTeamException("The maximum number of incidents must be at least 1");
        }
        if (team.getMembers().isEmpty()) {
            throw new InvalidTeamException("A team needs at least one member");
        }
        if (team.getAnimalCategories().isEmpty()) {
            throw new InvalidTeamException("A team needs at least one animal category");
        }
        if (findTeam(team.getTeamID()) != null) {
            throw new InvalidTeamException("Duplicate team ID: " + team.getTeamID());
        }
        teams.add(team);
    }

    // View Incident

    public synchronized List<RescueIncident> getIncidentsSortedByPriority() {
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

    // Search Available Teams

    // Read-only search: take a snapshot of the teams while holding the lock, then do the
    // matching OUTSIDE the lock so several searches can run at the same time.

    public List<RescueTeam> findSuitableTeams(RescueIncident incident) {
        List<RescueTeam> snapshot;
        synchronized (this) {
            snapshot = new ArrayList<>(teams);
        }
        return teamMatcher.findSuitableTeams(incident, snapshot);
    }

    // Assign Rescue Team

    public synchronized void assignTeamToIncident(String incidentID, String teamID)
            throws RescueSystemException {
        RescueIncident incident = findIncident(incidentID);
        if (incident == null) {
            throw new RescueSystemException("No incident with ID " + incidentID);
        }
        RescueTeam team = findTeam(teamID);
        if (team == null) {
            throw new RescueSystemException("No team with ID " + teamID);
        }
        if (!incident.getStatus().equals("Pending Assignment")) {
            throw new RescueSystemException("Incident " + incidentID
                    + " is not waiting for assignment (status: " + incident.getStatus() + ")");
        }
        teamMatcher.checkTeamForIncident(incident, team);   // may throw

        incident.setAssignedTeam(team);
        incident.setStatus("Assigned");
        team.incrementWorkload();
    }

    //Update Incident Status

    public synchronized void updateIncidentStatus(String incidentID, String newStatus)
            throws RescueSystemException {
        RescueIncident incident = findIncident(incidentID);
        if (incident == null) {
            throw new RescueSystemException("No incident with ID " + incidentID);
        }
        if (!isValidStatus(newStatus)) {
            throw new RescueSystemException("Invalid status: " + newStatus);
        }
        if (incident.getStatus().equals("Completed")) {
            throw new RescueSystemException("Incident " + incidentID
                    + " is already completed and cannot change");
        }
        incident.setStatus(newStatus);
        if (newStatus.equals("Completed") && incident.getAssignedTeam() != null) {
            incident.getAssignedTeam().decrementWorkload();
        }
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

    public synchronized String generateRescueReport() {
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


    // after loading from files: count the active incidents of each team again

    public synchronized void rebuildTeamWorkloads() {
        for (int i = 0; i < incidents.size(); i++) {
            RescueIncident inc = incidents.get(i);
            RescueTeam team = inc.getAssignedTeam();
            if (team != null && (inc.getStatus().equals("Assigned")
                    || inc.getStatus().equals("In Progress"))) {
                String before = team.getStatus();
                team.incrementWorkload();
                if (before.equals("Unavailable")) {
                    team.setStatus("Unavailable");
                }
            }
        }
    }

    public synchronized RescueIncident findIncident(String incidentID) {
        for (int i = 0; i < incidents.size(); i++) {
            if (incidents.get(i).getIncidentID().equalsIgnoreCase(incidentID)) {
                return incidents.get(i);
            }
        }
        return null;
    }

    public synchronized RescueTeam findTeam(String teamID) {
        for (int i = 0; i < teams.size(); i++) {
            if (teams.get(i).getTeamID().equalsIgnoreCase(teamID)) {
                return teams.get(i);
            }
        }
        return null;
    }

    public synchronized List<RescueIncident> getIncidents() { return new ArrayList<>(incidents); }
    public synchronized List<RescueTeam> getTeams() { return new ArrayList<>(teams); }
}