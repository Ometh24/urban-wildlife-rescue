package model;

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

    // true only if the team passes every check

    public boolean validateMatching(RescueIncident incident, RescueTeam team) {
        if (!team.isAvailable()) {
            return false;
        }
        if (!team.handlesAnimalType(incident.getAnimal().getAnimalType())) {
            return false;
        }
        return meetsRequirements(incident.getSpecialRequirements(), team);
    }

    // each requirement must be an item of equipment OR a skill the team has

    private boolean meetsRequirements(String requirements, RescueTeam team) {
        if (requirements == null || requirements.trim().isEmpty()
                || requirements.equalsIgnoreCase("none")) {
            return true;
        }
        String[] items = requirements.split(",");
        for (int i = 0; i < items.length; i++) {
            String item = items[i].trim();
            if (!team.hasEquipment(item) && !team.hasSkill(item)) {
                return false;
            }
        }
        return true;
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