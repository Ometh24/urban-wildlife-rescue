package model;

import exception.MissingEquipmentException;
import exception.RescueSystemException;
import exception.TeamUnavailableException;
import java.util.ArrayList;
import java.util.List;

public class TeamMatcher {

    // returns all suitable teams, least busy first

    public List<RescueTeam> findSuitableTeams(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> suitable = new ArrayList<>();
        for (int i = 0; i < teams.size(); i++) {
            RescueTeam team = teams.get(i);
            if (validateMatching(incident, team)) {
                suitable.add(team);
            }
        }
        sortByWorkload(suitable);
        return suitable;
    }

    // true only if the team passes every check (used when searching)

    public boolean validateMatching(RescueIncident incident, RescueTeam team) {
        if (!team.isAvailable()) {
            return false;
        }
        if (!team.handlesAnimalType(incident.getAnimal().getAnimalType())) {
            return false;
        }
        return findMissingRequirements(incident.getSpecialRequirements(), team).isEmpty();
    }

    // same checks, but explains WHY a team is refused (used when assigning)

    public void checkTeamForIncident(RescueIncident incident, RescueTeam team)
            throws RescueSystemException {
        if (!team.isAvailable()) {
            throw new TeamUnavailableException("Team " + team.getTeamID()
                    + " (" + team.getTeamName() + ") is not available");
        }
        String animalType = incident.getAnimal().getAnimalType();
        if (!team.handlesAnimalType(animalType)) {
            throw new RescueSystemException("Team " + team.getTeamID()
                    + " does not handle " + animalType + " incidents");
        }
        List<String> missing = findMissingRequirements(incident.getSpecialRequirements(), team);
        if (!missing.isEmpty()) {
            throw new MissingEquipmentException("Team " + team.getTeamID()
                    + " lacks the required: " + String.join(", ", missing));
        }
    }

    // the requirements the team can NOT meet (an equipment item or a skill counts)

    private List<String> findMissingRequirements(String requirements, RescueTeam team) {
        List<String> missing = new ArrayList<>();
        if (requirements == null || requirements.trim().isEmpty()
                || requirements.equalsIgnoreCase("none")) {
            return missing;
        }
        String[] items = requirements.split(",");
        for (int i = 0; i < items.length; i++) {
            String item = items[i].trim();
            if (!team.hasEquipment(item) && !team.hasSkill(item)) {
                missing.add(item);
            }
        }
        return missing;
    }

    // simple bubble sort: lowest current workload first

    private void sortByWorkload(List<RescueTeam> list) {
        for (int i = 0; i < list.size() - 1; i++) {
            for (int j = 0; j < list.size() - 1 - i; j++) {
                if (list.get(j).getCurrentWorkload() > list.get(j + 1).getCurrentWorkload()) {
                    RescueTeam temp = list.get(j);
                    list.set(j, list.get(j + 1));
                    list.set(j + 1, temp);
                }
            }
        }
    }
}