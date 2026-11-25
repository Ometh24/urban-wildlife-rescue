package model;

import exception.FileOperationException;
import exception.InvalidAnimalTypeException;
import exception.InvalidCSVDataException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class FileManager {
    private static final String TEAM_HEADER =
            "teamID,teamName,maxIncidents,status,members,animalCategories,skills,equipment";
    private static final String INCIDENT_HEADER =
            "incidentID,animalType,species,animalFlag,condition,location,count,danger,"
                    + "requirements,contact,priorityScore,priorityCategory,status,assignedTeamID";

    private static final String[] ANIMAL_TYPES = {"Bird", "Reptile", "Mammal"};
    private static final String[] CONDITIONS = {"Injured", "Trapped", "Displaced", "Abandoned"};
    private static final String[] CATEGORIES = {"Critical", "High", "Medium", "Low"};
    private static final String[] INCIDENT_STATUSES =
            {"Pending Assignment", "Assigned", "In Progress", "Completed"};
    private static final String[] TEAM_STATUSES = {"Available", "Assigned", "Unavailable"};

    // problems found while loading (bad rows are skipped, not fatal)
    private List<String> warnings = new ArrayList<>();

    public List<String> getWarnings() {
        return warnings;
    }

    public boolean fileExists(String path) {
        return new File(path).isFile();
    }

    // keeps a copy of a file before it is rewritten (used when some rows were skipped)
    public void backupFile(String path) throws FileOperationException {
        try {
            Files.copy(Paths.get(path), Paths.get(path + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new FileOperationException("Cannot back up " + path + ": " + e.getMessage());
        }
    }

    //loading

    public List<RescueTeam> loadTeams(String path)
            throws FileOperationException, InvalidCSVDataException {
        warnings.clear();
        List<RescueTeam> teams = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(Paths.get(path))) {
            checkHeader(reader.readLine(), TEAM_HEADER, path);
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> fields = parseCsvLine(line, lineNumber);
                    teams.add(parseTeam(fields, lineNumber));
                } catch (InvalidCSVDataException e) {
                    warnings.add(e.getMessage());      // skip this row, keep going
                }
            }
        } catch (IOException e) {
            throw new FileOperationException("Cannot read " + path + ": " + e.getMessage());
        }
        return teams;
    }

    public List<RescueIncident> loadIncidents(String path, List<RescueTeam> teams)
            throws FileOperationException, InvalidCSVDataException {
        warnings.clear();
        List<RescueIncident> incidents = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(Paths.get(path))) {
            checkHeader(reader.readLine(), INCIDENT_HEADER, path);
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> fields = parseCsvLine(line, lineNumber);
                    incidents.add(parseIncident(fields, lineNumber, teams));
                } catch (InvalidCSVDataException e) {
                    warnings.add(e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new FileOperationException("Cannot read " + path + ": " + e.getMessage());
        }
        return incidents;
    }

    private void checkHeader(String header, String expected, String path)
            throws InvalidCSVDataException {
        if (header == null) {
            throw new InvalidCSVDataException(path + " is empty");
        }
        if (!header.trim().equals(expected)) {
            throw new InvalidCSVDataException(path + " does not have the expected header row");
        }
    }

    private RescueTeam parseTeam(List<String> f, int line) throws InvalidCSVDataException {
        if (f.size() != 8) {
            throw new InvalidCSVDataException("Line " + line + ": expected 8 fields but found " + f.size());
        }
        String id = f.get(0).trim();
        String name = f.get(1).trim();
        if (id.isEmpty() || name.isEmpty()) {
            throw new InvalidCSVDataException("Line " + line + ": the team ID or name is missing");
        }
        if (!isWholeNumber(f.get(2)) || Integer.parseInt(f.get(2).trim()) < 1) {
            throw new InvalidCSVDataException("Line " + line + ": maximum incidents must be a number of at least 1");
        }
        int max = Integer.parseInt(f.get(2).trim());
        String status = f.get(3).trim();
        if (!inList(status, TEAM_STATUSES)) {
            throw new InvalidCSVDataException("Line " + line + ": invalid team status '" + status + "'");
        }
        List<String> categories = splitItems(f.get(5));
        for (int i = 0; i < categories.size(); i++) {
            if (!inList(categories.get(i), ANIMAL_TYPES)) {
                throw new InvalidCSVDataException("Line " + line + ": invalid animal category '"
                        + categories.get(i) + "'");
            }
        }

        RescueTeam team = new RescueTeam(id, name, max);
        List<String> members = splitItems(f.get(4));
        for (int i = 0; i < members.size(); i++) {
            team.addMember(members.get(i));
        }
        for (int i = 0; i < categories.size(); i++) {
            team.addAnimalCategory(categories.get(i));
        }
        List<String> skills = splitItems(f.get(6));
        for (int i = 0; i < skills.size(); i++) {
            team.addSkill(skills.get(i));
        }
        List<String> equipment = splitItems(f.get(7));
        for (int i = 0; i < equipment.size(); i++) {
            team.addEquipment(new Equipment(id + "-E" + (i + 1), equipment.get(i), "General"));
        }
        if (status.equals("Unavailable")) {
            team.setStatus("Unavailable");
        }
        return team;
    }

    private RescueIncident parseIncident(List<String> f, int line, List<RescueTeam> teams)
            throws InvalidCSVDataException {
        if (f.size() != 14) {
            throw new InvalidCSVDataException("Line " + line + ": expected 14 fields but found " + f.size());
        }
        String id = f.get(0).trim();
        if (id.isEmpty()) {
            throw new InvalidCSVDataException("Line " + line + ": the incident ID is missing");
        }
        boolean flag = parseBoolean(f.get(3), line, "animal flag");
        Animal animal;
        try {
            animal = AnimalFactory.create(f.get(1).trim(), f.get(2).trim(), flag);
        } catch (InvalidAnimalTypeException e) {
            throw new InvalidCSVDataException("Line " + line + ": " + e.getMessage());
        }
        String condition = f.get(4).trim();
        if (!inList(condition, CONDITIONS)) {
            throw new InvalidCSVDataException("Line " + line + ": invalid condition '" + condition + "'");
        }
        String location = f.get(5).trim();
        if (location.isEmpty()) {
            throw new InvalidCSVDataException("Line " + line + ": the location is missing");
        }
        if (!isWholeNumber(f.get(6)) || Integer.parseInt(f.get(6).trim()) < 1) {
            throw new InvalidCSVDataException("Line " + line + ": the number of animals must be at least 1");
        }
        int count = Integer.parseInt(f.get(6).trim());
        boolean danger = parseBoolean(f.get(7), line, "immediate danger");
        String requirements = f.get(8).trim();
        if (requirements.isEmpty()) {
            requirements = "None";
        }
        String contact = f.get(9).trim();
        if (!isWholeNumber(f.get(10))) {
            throw new InvalidCSVDataException("Line " + line + ": the priority score must be a number");
        }
        int score = Integer.parseInt(f.get(10).trim());
        String category = f.get(11).trim();
        if (!inList(category, CATEGORIES)) {
            throw new InvalidCSVDataException("Line " + line + ": invalid priority category '" + category + "'");
        }
        String status = f.get(12).trim();
        if (!inList(status, INCIDENT_STATUSES)) {
            throw new InvalidCSVDataException("Line " + line + ": invalid status '" + status + "'");
        }
        String teamID = f.get(13).trim();
        RescueTeam team = null;
        if (!teamID.isEmpty()) {
            team = findTeam(teams, teamID);
            if (team == null) {
                throw new InvalidCSVDataException("Line " + line + ": unknown team '" + teamID + "'");
            }
        }
        if (team == null && !status.equals("Pending Assignment")) {
            throw new InvalidCSVDataException("Line " + line + ": status '" + status
                    + "' needs an assigned team");
        }

        RescueIncident incident = new RescueIncident(id, animal, condition, location,
                count, danger, requirements, contact);
        incident.setPriorityScore(score);
        incident.setPriorityCategory(category);
        incident.setStatus(status);
        incident.setAssignedTeam(team);
        return incident;
    }

    //saving

    public void saveTeams(String path, List<RescueTeam> teams) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (int i = 0; i < teams.size(); i++) {
            RescueTeam t = teams.get(i);
            lines.add(csvField(t.getTeamID()) + ","
                    + csvField(t.getTeamName()) + ","
                    + t.getMaxSimultaneousIncidents() + ","
                    + t.getStatus() + ","
                    + csvField(String.join(";", t.getMembers())) + ","
                    + csvField(String.join(";", t.getAnimalCategories())) + ","
                    + csvField(String.join(";", t.getRescueSkills())) + ","
                    + csvField(equipmentNames(t)));
        }
        writeLines(path, lines);
    }

    public void saveIncidents(String path, List<RescueIncident> incidents)
            throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);
        for (int i = 0; i < incidents.size(); i++) {
            RescueIncident inc = incidents.get(i);
            String teamID = (inc.getAssignedTeam() == null) ? "" : inc.getAssignedTeam().getTeamID();
            lines.add(csvField(inc.getIncidentID()) + ","
                    + csvField(inc.getAnimal().getAnimalType()) + ","
                    + csvField(inc.getAnimal().getSpeciesCategory()) + ","
                    + inc.getAnimal().getAnimalFlag() + ","
                    + csvField(inc.getCondition()) + ","
                    + csvField(inc.getLocation()) + ","
                    + inc.getNumberCount() + ","
                    + inc.isImmediateDanger() + ","
                    + csvField(inc.getSpecialRequirements()) + ","
                    + csvField(inc.getReporterContact()) + ","
                    + inc.getPriorityScore() + ","
                    + csvField(inc.getPriorityCategory()) + ","
                    + csvField(inc.getStatus()) + ","
                    + csvField(teamID));
        }
        writeLines(path, lines);
    }

    public void exportReport(String path, String content) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        String[] parts = content.split("\n");
        for (int i = 0; i < parts.length; i++) {
            lines.add(parts[i]);
        }
        writeLines(path, lines);
    }

    // writes to a temporary file first, then swaps it in, so a failure
    // half-way through can never destroy the existing file

    private void writeLines(String path, List<String> lines) throws FileOperationException {
        File parent = new File(path).getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        Path target = Paths.get(path);
        Path temp = Paths.get(path + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temp)) {
            for (int i = 0; i < lines.size(); i++) {
                writer.write(lines.get(i));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new FileOperationException("Cannot write " + path + ": " + e.getMessage());
        }
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new FileOperationException("Cannot replace " + path + ": " + e.getMessage());
        }
    }

    // CSV helpers

    // a field containing a comma or a quote is wrapped in quotes: Galle Road, Colombo 3 -> "Galle Road, Colombo 3"

    private String csvField(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    // splits one line into fields, respecting quotes

    private List<String> parseCsvLine(String line, int lineNumber) throws InvalidCSVDataException {
        List<String> fields = new ArrayList<>();
        String current = "";
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current += '"';        // "" inside quotes means one quote
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current += c;
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(current);
                    current = "";
                } else {
                    current += c;
                }
            }
        }
        if (inQuotes) {
            throw new InvalidCSVDataException("Line " + lineNumber + ": a quote is never closed");
        }
        fields.add(current);
        return fields;
    }

    // "Bird;Reptile" -> ["Bird", "Reptile"]

    private List<String> splitItems(String text) {
        List<String> result = new ArrayList<>();
        String[] parts = text.split(";");
        for (int i = 0; i < parts.length; i++) {
            String item = parts[i].trim();
            if (!item.isEmpty()) {
                result.add(item);
            }
        }
        return result;
    }

    private String equipmentNames(RescueTeam team) {
        List<Equipment> list = team.getEquipmentList();
        List<String> names = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            names.add(list.get(i).getName());
        }
        return String.join(";", names);
    }

    private boolean isWholeNumber(String text) {
        String t = text.trim();
        if (t.isEmpty() || t.length() > 9) {
            return false;
        }
        for (int i = 0; i < t.length(); i++) {
            if (!Character.isDigit(t.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private boolean parseBoolean(String text, int line, String fieldName)
            throws InvalidCSVDataException {
        String t = text.trim();
        if (t.equalsIgnoreCase("true")) {
            return true;
        } else if (t.equalsIgnoreCase("false")) {
            return false;
        }
        throw new InvalidCSVDataException("Line " + line + ": " + fieldName + " must be true or false");
    }

    private boolean inList(String value, String[] options) {
        for (int i = 0; i < options.length; i++) {
            if (options[i].equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    private RescueTeam findTeam(List<RescueTeam> teams, String teamID) {
        for (int i = 0; i < teams.size(); i++) {
            if (teams.get(i).getTeamID().equalsIgnoreCase(teamID)) {
                return teams.get(i);
            }
        }
        return null;
    }
}