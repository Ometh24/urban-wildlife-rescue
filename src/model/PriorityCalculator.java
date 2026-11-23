package model;

import exception.InvalidPriorityException;

public class PriorityCalculator {
    private static final int INJURED_SCORE = 40;
    private static final int TRAPPED_SCORE = 30;
    private static final int ABANDONED_SCORE = 20;
    private static final int DISPLACED_SCORE = 15;
    private static final int DANGER_BONUS = 30;
    private static final int PER_ANIMAL_BONUS = 5;
    private static final int MAX_ANIMAL_BONUS = 20;
    private static final int LOCATION_RISK_BONUS = 15;
    private static final String[] RISKY_LOCATIONS =
            {"road", "highway", "rooftop", "roof", "drain", "railway", "river"};

    public int calculatePriority(RescueIncident incident) throws InvalidPriorityException {
        if (incident.getCondition() == null) {
            throw new InvalidPriorityException("The animal condition is missing");
        }
        if (incident.getNumberCount() < 1) {
            throw new InvalidPriorityException("The number of animals must be at least 1");
        }

        int score = 0;

        // 1. animal condition

        String condition = incident.getCondition().toLowerCase();
        if (condition.equals("injured")) {
            score += INJURED_SCORE;
        } else if (condition.equals("trapped")) {
            score += TRAPPED_SCORE;
        } else if (condition.equals("abandoned")) {
            score += ABANDONED_SCORE;
        } else if (condition.equals("displaced")) {
            score += DISPLACED_SCORE;
        } else {
            throw new InvalidPriorityException("Invalid animal condition: " + incident.getCondition());
        }

        // 2. immediate danger
        if (incident.isImmediateDanger()) {
            score += DANGER_BONUS;
        }

        // 3. number of animals (capped so a big group doesn't dominate)

        int animalBonus = incident.getNumberCount() * PER_ANIMAL_BONUS;
        if (animalBonus > MAX_ANIMAL_BONUS) {
            animalBonus = MAX_ANIMAL_BONUS;
        }
        score += animalBonus;

        // 4. location / environmental risk

        score += locationRisk(incident.getLocation());

        // 5. the animal's own risk (polymorphism: Bird, Reptile or Mammal version)

        score += incident.getAnimal().getRiskScore();

        return score;
    }

    public String determineCategory(int score) {
        if (score >= 90) {
            return "Critical";
        } else if (score >= 65) {
            return "High";
        } else if (score >= 40) {
            return "Medium";
        } else {
            return "Low";
        }
    }

    private int locationRisk(String location) {
        String lower = location.toLowerCase();
        for (int i = 0; i < RISKY_LOCATIONS.length; i++) {
            if (lower.contains(RISKY_LOCATIONS[i])) {
                return LOCATION_RISK_BONUS;
            }
        }
        return 0;
    }
}