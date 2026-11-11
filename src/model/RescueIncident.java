package model;

public class RescueIncident {

    private String incidentID;
    private Animal animal;
    private String condition;
    private String location;
    private int numberCount;
    private boolean immediateDanger;
    private String specialRequirements;
    private String reporterContact;
    private int priorityScore;
    private String priorityCategory;
    private String status;
    private RescueTeam assignedTeam;


    public RescueIncident(String incidentID, Animal animal, String condition,
                          String location, int numberCount, boolean immediateDanger,
                          String specialRequirements, String reporterContact) {
        this.incidentID = incidentID;
        this.animal = animal;
        this.condition = condition;
        this.location = location;
        this.numberCount = numberCount;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = specialRequirements;
        this.reporterContact = reporterContact;
        this.priorityScore = 0;
        this.priorityCategory = "Not assessed";
        this.status = "Pending Assignment";
        this.assignedTeam = null;
    }

    public String getIncidentID() { return incidentID; }
    public Animal getAnimal() { return animal; }
    public String getCondition() { return condition; }
    public String getLocation() { return location; }
    public int getNumberCount() { return numberCount; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public String getSpecialRequirements() { return specialRequirements; }
    public String getReporterContact() { return reporterContact; }
    public int getPriorityScore() { return priorityScore; }
    public String getPriorityCategory() { return priorityCategory; }
    public String getStatus() { return status; }
    public RescueTeam getAssignedTeam() { return assignedTeam; }

    public void setPriorityScore(int priorityScore) { this.priorityScore = priorityScore; }
    public void setPriorityCategory(String priorityCategory) { this.priorityCategory = priorityCategory; }
    public void setStatus(String status) { this.status = status; }
    public void setAssignedTeam(RescueTeam assignedTeam) { this.assignedTeam = assignedTeam; }

    @Override
    public String toString() {
        String team = (assignedTeam == null) ? "none" : assignedTeam.getTeamID();
        return incidentID + " | " + animal.getAnimalType() + " (" + animal.getSpeciesCategory()
                + ") | " + condition + " | " + location + " | priority: " + priorityCategory
                + " | status: " + status + " | team: " + team;
    }

}
