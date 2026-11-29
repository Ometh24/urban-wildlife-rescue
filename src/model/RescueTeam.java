package model;

import java.util.ArrayList;
import java.util.List;

public class RescueTeam {

    private String teamID;
    private String teamName;
    private List<String> members;
    private List<String> animalCategories ;
    private List<String> rescueSkills;
    private List<Equipment> equipmentList;
    private int maxSimultaneousIncidents;
    private int currentWorkload;
    private String status;   // "Available", "Assigned" or "Unavailable"

    public RescueTeam(String teamID, String teamName, int maxSimultaneousIncidents) {

        this.teamID = teamID;
        this.teamName = teamName;
        this.maxSimultaneousIncidents = maxSimultaneousIncidents;
        this.members = new ArrayList<>();
        this.animalCategories = new ArrayList<>();
        this.rescueSkills = new ArrayList<>();
        this.equipmentList = new ArrayList<>();
        this.currentWorkload = 0;
        this.status = "Available";
    }


    public void addMember(String name) { members.add(name); }
    public void addSkill(String skill) { rescueSkills.add(skill); }
    public void addAnimalCategory(String category) { animalCategories.add(category); }
    public void addEquipment(Equipment item) { equipmentList.add(item); }


    public boolean handlesAnimalType(String type) {
        for (int i = 0; i < animalCategories.size(); i++) {
            if (animalCategories.get(i).equalsIgnoreCase(type)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasSkill(String skill) {

        for (int i = 0; i < rescueSkills.size(); i++) {
            if (rescueSkills.get(i).equalsIgnoreCase(skill)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasEquipment(String equipmentName) {

        for (int i = 0; i < equipmentList.size(); i++) {
            if (equipmentList.get(i).getName().equalsIgnoreCase(equipmentName)) {
                return true;
            }
        }
        return false;
    }

    public synchronized boolean isAvailable() {
        return status.equals("Available") && currentWorkload < maxSimultaneousIncidents;
    }


    public synchronized void incrementWorkload() {

        currentWorkload++;
        if (currentWorkload >= maxSimultaneousIncidents) {
            status = "Assigned";
        }
    }

    public synchronized void decrementWorkload() {

        if (currentWorkload > 0) {
            currentWorkload--;
        }
        if (status.equals("Assigned") && currentWorkload < maxSimultaneousIncidents) {
            status = "Available";
        }
    }


    public String getTeamID() { return teamID; }
    public String getTeamName() { return teamName; }
    public synchronized int getCurrentWorkload() { return currentWorkload; }
    public int getMaxSimultaneousIncidents() { return maxSimultaneousIncidents; }
    public synchronized String getStatus() { return status; }
    public synchronized void setStatus(String status) { this.status = status; }
    public List<String> getMembers() { return new ArrayList<>(members); }
    public List<String> getAnimalCategories() { return new ArrayList<>(animalCategories); }
    public List<String> getRescueSkills() { return new ArrayList<>(rescueSkills); }
    public List<Equipment> getEquipmentList() { return new ArrayList<>(equipmentList); }
}
