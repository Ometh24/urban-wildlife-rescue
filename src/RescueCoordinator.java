import exception.*;
import model.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import concurrency.*;

public class RescueCoordinator {
    private static final String[] ANIMAL_CATEGORIES = {"Bird", "Reptile", "Mammal"};
    private static final String[] EQUIPMENT_OPTIONS =
            {"Climbing equipment", "Animal carrier", "Net", "Ladder"};
    private static final String[] SKILL_OPTIONS =
            {"Climbing", "Animal handling", "First aid", "Venomous animal handling"};

    private static final int SIMULATED_WORK_MS = 300;   // pretend time to process one report

    private static final String TEAMS_FILE = "data/teams.csv";
    private static final String INCIDENTS_FILE = "data/incidents.csv";
    private static final String REPORT_FILE = "data/rescue_report.txt";

    private IncidentManager incidentManager;
    private FileManager fileManager;
    private ConcurrentProcessor processor;
    private Scanner scanner;
    private int nextEquipmentNumber;

    public RescueCoordinator() {
        incidentManager = new IncidentManager();
        scanner = new Scanner(System.in);
        nextEquipmentNumber = 1;
        fileManager = new FileManager();
        processor = new ConcurrentProcessor(incidentManager, SIMULATED_WORK_MS, true);
        loadData();   // from the CSV files (or the sample teams on the very first run)
    }

    //menus

    public void startConsoleUI() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("=== Urban Wildlife Rescue System ===");
            System.out.println("1. Reporter");
            System.out.println("2. Rescue Coordinator");
            System.out.println("3. Rescue Team");
            System.out.println("0. Exit");
            int choice = readInt("Choose your role: ", 0, 3);
            if (choice == 1) {
                reporterMenu();
            } else if (choice == 2) {
                coordinatorMenu();
            } else if (choice == 3) {
                rescueTeamMenu();
            } else {
                running = false;
            }
        }
        System.out.println("Goodbye.");
    }

    private void reporterMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- Reporter ---");
            System.out.println("1. Report an incident");
            System.out.println("0. Back");
            int choice = readInt("Choose: ", 0, 1);
            if (choice == 1) {
                handleReportIncident();
            } else {
                back = true;
            }
        }
    }

    private void coordinatorMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- Rescue Coordinator ---");
            System.out.println("1. View incidents");
            System.out.println("2. Assign a rescue team");
            System.out.println("3. Register a rescue team");
            System.out.println("4. Generate rescue report");
            System.out.println("5. Concurrent processing (threads)");
            System.out.println("0. Back");
            int choice = readInt("Choose: ", 0, 5);
            if (choice == 1) {
                handleViewIncidents();
            } else if (choice == 2) {
                handleAssignTeam();
            } else if (choice == 3) {
                handleRegisterTeam();
            } else if (choice == 4) {
                handleGenerateReport();
            } else if (choice == 5) {
                concurrentMenu();
            } else {
                back = true;
            }
        }
    }

    private void rescueTeamMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- Rescue Team ---");
            System.out.println("1. Update an incident status");
            System.out.println("0. Back");
            int choice = readInt("Choose: ", 0, 1);
            if (choice == 1) {
                handleUpdateStatus();
            } else {
                back = true;
            }
        }
    }

    //use cases

    // Report Incident
    private void handleReportIncident() {
        System.out.println();
        System.out.println("--- Report an incident ---");
        System.out.println("Animal type: 1. Bird   2. Reptile   3. Mammal");
        int typeChoice = readInt("Choose animal type: ", 1, 3);

        String animalType;
        String flagQuestion;
        if (typeChoice == 1) {
            animalType = "Bird";
            flagQuestion = "Can the bird fly? (y/n): ";
        } else if (typeChoice == 2) {
            animalType = "Reptile";
            flagQuestion = "Is the reptile venomous? (y/n): ";
        } else {
            animalType = "Mammal";
            flagQuestion = "Does the mammal need sedation? (y/n): ";
        }

        String species = readLine("Species or notes (optional, e.g. owl, brown, injured wing): ");
        if (species.isEmpty()) {
            species = "Not specified";
        }
        boolean animalFlag = readYesNo(flagQuestion);

        System.out.println("Condition: 1. Injured   2. Trapped   3. Displaced   4. Abandoned");
        int conditionChoice = readInt("Choose condition: ", 1, 4);
        String condition = conditionName(conditionChoice);

        String location = readNonEmpty("Approximate location: ");
        int count = readInt("Number of animals (1-50): ", 1, 50);
        boolean danger = readYesNo("Is there immediate danger? (y/n): ");
        System.out.println("What might the rescue need? (press Enter if you are not sure)");
        List<String> chosenRequirements = readChoices(EQUIPMENT_OPTIONS, true);
        String requirements = "None";
        if (!chosenRequirements.isEmpty()) {
            requirements = String.join(", ", chosenRequirements);
        }
        String contact = readNonEmpty("Your contact details: ");

        Map<String, String> details = new HashMap<>();
        details.put("animalType", animalType);
        details.put("species", species);
        details.put("animalFlag", String.valueOf(animalFlag));
        details.put("condition", condition);
        details.put("location", location);
        details.put("count", String.valueOf(count));
        details.put("danger", String.valueOf(danger));
        details.put("requirements", requirements);
        details.put("contact", contact);

        try {
            RescueIncident incident = incidentManager.createIncident(details);
            System.out.println();
            System.out.println("Incident reported. Your incident ID is " + incident.getIncidentID());
            System.out.println("Priority: " + incident.getPriorityCategory()
                    + " (score " + incident.getPriorityScore() + ")");
            saveData();
        } catch (RescueSystemException e) {
            System.out.println("The incident could not be recorded: " + e.getMessage());
        }
    }

    // View Incident
    private void handleViewIncidents() {
        List<RescueIncident> list = incidentManager.getIncidentsSortedByPriority();
        if (list.isEmpty()) {
            System.out.println("No incidents have been reported yet.");
            return;
        }
        System.out.println();
        System.out.println("--- Incidents (highest priority first) ---");
        for (int i = 0; i < list.size(); i++) {
            RescueIncident inc = list.get(i);
            System.out.println((i + 1) + ". " + inc.getIncidentID() + " | "
                    + inc.getPriorityCategory() + " (" + inc.getPriorityScore() + ") | "
                    + inc.getAnimal().getAnimalType() + " | " + inc.getStatus());
        }
        String id = readLine("Enter an incident ID to see its details (or press Enter to go back): ");
        if (id.isEmpty()) {
            return;
        }
        RescueIncident incident = incidentManager.findIncident(id);
        if (incident == null) {
            System.out.println("No incident with that ID.");
        } else {
            printDetails(incident);
        }
    }

    // Assign Rescue Team (includes Search Available Teams)
    private void handleAssignTeam() {
        List<RescueIncident> sorted = incidentManager.getIncidentsSortedByPriority();
        List<RescueIncident> pending = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            if (sorted.get(i).getStatus().equals("Pending Assignment")) {
                pending.add(sorted.get(i));
            }
        }
        if (pending.isEmpty()) {
            System.out.println("There are no incidents waiting for assignment.");
            return;
        }
        System.out.println();
        System.out.println("--- Incidents waiting for assignment ---");
        for (int i = 0; i < pending.size(); i++) {
            System.out.println((i + 1) + ". " + pending.get(i));
        }
        int choice = readInt("Choose an incident (0 to cancel): ", 0, pending.size());
        if (choice == 0) {
            return;
        }
        RescueIncident incident = pending.get(choice - 1);

        List<RescueTeam> suitable = incidentManager.findSuitableTeams(incident);
        if (suitable.isEmpty()) {
            System.out.println("No suitable team is available. "
                    + incident.getIncidentID() + " stays in Pending Assignment.");
            return;
        }
        System.out.println("Suitable teams (least busy first):");
        for (int i = 0; i < suitable.size(); i++) {
            RescueTeam t = suitable.get(i);
            System.out.println((i + 1) + ". " + t.getTeamID() + " - " + t.getTeamName()
                    + " (workload " + t.getCurrentWorkload() + "/" + t.getMaxSimultaneousIncidents() + ")");
        }
        int teamChoice = readInt("Choose a team (0 to cancel): ", 0, suitable.size());
        if (teamChoice == 0) {
            return;
        }
        RescueTeam team = suitable.get(teamChoice - 1);
        try {
            incidentManager.assignTeamToIncident(incident.getIncidentID(), team.getTeamID());
            System.out.println(team.getTeamName() + " has been assigned to " + incident.getIncidentID() + ".");
            saveData();
        } catch (TeamUnavailableException e) {
            System.out.println("The team is unavailable: " + e.getMessage());
        } catch (MissingEquipmentException e) {
            System.out.println("Missing equipment: " + e.getMessage());
        } catch (RescueSystemException e) {
            System.out.println("The team could not be assigned: " + e.getMessage());
        }
    }

    // Register Rescue Team
    private void handleRegisterTeam() {
        System.out.println();
        System.out.println("--- Register a rescue team ---");
        String id;
        while (true) {
            id = readNonEmpty("Team ID (e.g. T08): ");
            if (incidentManager.findTeam(id) == null) {
                break;
            }
            System.out.println("That team ID already exists. Please use a different one.");
        }
        String name = readNonEmpty("Team name: ");
        int max = readInt("Maximum simultaneous incidents (1-10): ", 1, 10);
        RescueTeam team = new RescueTeam(id, name, max);

        List<String> members = readMembers();
        for (int i = 0; i < members.size(); i++) {
            team.addMember(members.get(i));
        }

        System.out.println("Animal categories this team can handle:");
        List<String> categories = readChoices(ANIMAL_CATEGORIES, false);
        for (int i = 0; i < categories.size(); i++) {
            team.addAnimalCategory(categories.get(i));
        }

        System.out.println("Rescue skills (press Enter to skip):");
        List<String> skills = readChoices(SKILL_OPTIONS, true);
        for (int i = 0; i < skills.size(); i++) {
            team.addSkill(skills.get(i));
        }

        System.out.println("Equipment the team has (press Enter to skip):");
        List<String> equipment = readChoices(EQUIPMENT_OPTIONS, true);
        for (int i = 0; i < equipment.size(); i++) {
            String equipmentID = String.format("EQ-%03d", nextEquipmentNumber);
            nextEquipmentNumber++;
            team.addEquipment(new Equipment(equipmentID, equipment.get(i), "General"));
        }

        try {
            incidentManager.registerTeam(team);
            System.out.println("Team " + team.getTeamID() + " (" + team.getTeamName()
                    + ") registered with status " + team.getStatus() + ".");
            saveData();
        } catch (InvalidTeamException e) {
            System.out.println("The team could not be registered: " + e.getMessage());
        }
    }

    // Generate Rescue Report
    private void handleGenerateReport() {
        String report = incidentManager.generateRescueReport();
        System.out.println();
        System.out.print(report);
        try {
            fileManager.exportReport(REPORT_FILE, report);
            System.out.println("Report saved to " + REPORT_FILE);
        } catch (FileOperationException e) {
            System.out.println("The report could not be saved: " + e.getMessage());
        }
    }

    // Update Incident Status
    private void handleUpdateStatus() {
        String teamID = readNonEmpty("Enter your team ID: ");
        RescueTeam team = incidentManager.findTeam(teamID);
        if (team == null) {
            System.out.println("No team with that ID.");
            return;
        }
        List<RescueIncident> mine = new ArrayList<>();
        List<RescueIncident> all = incidentManager.getIncidents();
        for (int i = 0; i < all.size(); i++) {
            RescueIncident inc = all.get(i);
            if (inc.getAssignedTeam() != null
                    && inc.getAssignedTeam().getTeamID().equals(team.getTeamID())
                    && !inc.getStatus().equals("Completed")) {
                mine.add(inc);
            }
        }
        if (mine.isEmpty()) {
            System.out.println("You have no assigned incidents.");
            return;
        }
        System.out.println();
        System.out.println("--- Your assigned incidents ---");
        for (int i = 0; i < mine.size(); i++) {
            System.out.println((i + 1) + ". " + mine.get(i));
        }
        int choice = readInt("Choose an incident (0 to cancel): ", 0, mine.size());
        if (choice == 0) {
            return;
        }
        RescueIncident incident = mine.get(choice - 1);
        System.out.println("New status: 1. In Progress   2. Completed");
        int statusChoice = readInt("Choose status: ", 1, 2);
        String newStatus = (statusChoice == 1) ? "In Progress" : "Completed";

        try {
            incidentManager.updateIncidentStatus(incident.getIncidentID(), newStatus);
            System.out.println(incident.getIncidentID() + " is now " + newStatus + ".");
            saveData();
        } catch (RescueSystemException e) {
            System.out.println("The status could not be updated: " + e.getMessage());
        }
    }

    //small helpers

    private void printDetails(RescueIncident inc) {
        String team = (inc.getAssignedTeam() == null) ? "none" : inc.getAssignedTeam().getTeamName();
        System.out.println();
        System.out.println("Incident ID:          " + inc.getIncidentID());
        System.out.println("Animal:               " + inc.getAnimal().getAnimalType()
                + " (" + inc.getAnimal().getSpeciesCategory() + ")");
        System.out.println("Condition:            " + inc.getCondition());
        System.out.println("Location:             " + inc.getLocation());
        System.out.println("Number of animals:    " + inc.getNumberCount());
        System.out.println("Immediate danger:     " + (inc.isImmediateDanger() ? "Yes" : "No"));
        System.out.println("Special requirements: " + inc.getSpecialRequirements());
        System.out.println("Reporter contact:     " + inc.getReporterContact());
        System.out.println("Priority:             " + inc.getPriorityCategory()
                + " (score " + inc.getPriorityScore() + ")");
        System.out.println("Status:               " + inc.getStatus());
        System.out.println("Assigned team:        " + team);
    }

    private String conditionName(int choice) {
        if (choice == 1) {
            return "Injured";
        } else if (choice == 2) {
            return "Trapped";
        } else if (choice == 3) {
            return "Displaced";
        }
        return "Abandoned";
    }

    // reads a line of text from the keyboard
    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    // keeps asking until the user types something
    private String readNonEmpty(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (!text.isEmpty()) {
                return text;
            }
            System.out.println("This cannot be empty.");
        }
    }

    // keeps asking until the user types a whole number between min and max
    private int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            if (!isNumber(text)) {
                System.out.println("Please enter a number.");
            } else {
                int value = Integer.parseInt(text);
                if (value < min || value > max) {
                    System.out.println("Please enter a number from " + min + " to " + max + ".");
                } else {
                    return value;
                }
            }
        }
    }

    private boolean isNumber(String text) {
        if (text.isEmpty() || text.length() > 9) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            if (!Character.isDigit(text.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (text.equalsIgnoreCase("y") || text.equalsIgnoreCase("yes")) {
                return true;
            } else if (text.equalsIgnoreCase("n") || text.equalsIgnoreCase("no")) {
                return false;
            }
            System.out.println("Please type y or n.");
        }
    }

    // "Kamal, Nuwan" -> ["Kamal", "Nuwan"]
    private List<String> splitList(String text) {
        List<String> result = new ArrayList<>();
        String[] parts = text.split(",");
        for (int i = 0; i < parts.length; i++) {
            String item = parts[i].trim();
            if (!item.isEmpty()) {
                result.add(item);
            }
        }
        return result;
    }

    // at least one member name is required
    private List<String> readMembers() {
        while (true) {
            List<String> names = splitList(readLine("Team members (names, comma separated): "));
            if (!names.isEmpty()) {
                return names;
            }
            System.out.println("A team needs at least one member.");
        }
    }

    // shows a numbered list and lets the user pick one or more, e.g. 1,3
    private List<String> readChoices(String[] options, boolean allowEmpty) {
        for (int i = 0; i < options.length; i++) {
            System.out.println("  " + (i + 1) + ". " + options[i]);
        }
        while (true) {
            String text = readLine("Enter numbers separated by commas (e.g. 1,3)"
                    + (allowEmpty ? ", or press Enter for none: " : ": "));
            List<String> chosen = new ArrayList<>();
            boolean valid = true;
            if (text.isEmpty()) {
                valid = allowEmpty;
            } else {
                String[] parts = text.split(",");
                for (int i = 0; i < parts.length; i++) {
                    String part = parts[i].trim();
                    if (!isNumber(part)) {
                        valid = false;
                    } else {
                        int number = Integer.parseInt(part);
                        if (number < 1 || number > options.length) {
                            valid = false;
                        } else if (!chosen.contains(options[number - 1])) {
                            chosen.add(options[number - 1]);   // ignore repeats like 1,1
                        }
                    }
                }
            }
            if (valid) {
                return chosen;
            }
            System.out.println("Please enter valid numbers from 1 to " + options.length + ", separated by commas.");
        }
    }

    // ================= concurrency =================

    private void concurrentMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- Concurrent processing (" + ConcurrentProcessor.THREADS + " threads) ---");
            System.out.println("1. Process a batch of incoming reports");
            System.out.println("2. Recalculate all incident priorities");
            System.out.println("3. Search teams for all pending incidents");
            System.out.println("0. Back");
            int choice = readInt("Choose: ", 0, 3);
            if (choice == 1) {
                handleProcessBatch();
            } else if (choice == 2) {
                handleRecalculatePriorities();
            } else if (choice == 3) {
                handleSearchPending();
            } else {
                back = true;
            }
        }
    }

    // a) several reports arrive at the same time and are processed on separate threads
    private void handleProcessBatch() {
        int count = readInt("How many incoming reports to simulate (1-30): ", 1, 30);
        System.out.println("Processing " + count + " reports on "
                + ConcurrentProcessor.THREADS + " threads...");
        BatchResult result = processor.processReports(makeSampleReports(count));

        System.out.println();
        System.out.println("Created " + result.getCreated().size() + " incidents, "
                + result.getFailures().size() + " failed.");
        for (int i = 0; i < result.getFailures().size(); i++) {
            System.out.println("  " + result.getFailures().get(i));
        }
        System.out.println("Time taken: " + result.getElapsedMillis() + " ms. One at a time it would take about "
                + (count * SIMULATED_WORK_MS) + " ms.");
        saveData();
    }

    // b) priorities are calculated on several threads
    private void handleRecalculatePriorities() {
        System.out.println("Recalculating priorities...");
        int updated = processor.recalculatePriorities();
        System.out.println("Priorities recalculated for " + updated + " incidents.");
        saveData();
    }

    // c) the team search for each pending incident runs on its own thread
    private void handleSearchPending() {
        System.out.println("Searching teams for pending incidents...");
        Map<String, List<RescueTeam>> results = processor.searchTeamsForPendingIncidents();
        if (results.isEmpty()) {
            System.out.println("There are no pending incidents.");
            return;
        }
        System.out.println();
        for (Map.Entry<String, List<RescueTeam>> entry : results.entrySet()) {
            List<RescueTeam> teams = entry.getValue();
            if (teams.isEmpty()) {
                System.out.println(entry.getKey() + ": no suitable team - stays Pending Assignment");
            } else {
                String names = "";
                for (int i = 0; i < teams.size(); i++) {
                    names += teams.get(i).getTeamName();
                    if (i < teams.size() - 1) {
                        names += ", ";
                    }
                }
                System.out.println(entry.getKey() + ": " + names);
            }
        }
    }

    // simulated incoming reports; every 10th one has no location, to show an error inside a thread
    private List<Map<String, String>> makeSampleReports(int count) {
        String[] types = {"Bird", "Reptile", "Mammal"};
        String[] flags = {"true", "false", "false"};
        String[] conditions = {"Injured", "Trapped", "Displaced", "Abandoned"};
        String[] locations = {"Galle Road, Colombo 3", "Rooftop, Mount Lavinia",
                "Park Street, Nugegoda", "Temple Lane, Kandy", "River Road, Kelaniya"};
        String[] requirements = {"None", "Ladder", "Net", "Animal carrier", "Climbing equipment"};

        List<Map<String, String>> reports = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Map<String, String> d = new HashMap<>();
            d.put("animalType", types[i % 3]);
            d.put("species", "Not specified");
            d.put("animalFlag", flags[i % 3]);
            d.put("condition", conditions[i % 4]);
            d.put("location", ((i + 1) % 10 == 0) ? "" : locations[i % 5]);
            d.put("count", String.valueOf(1 + i % 3));
            d.put("danger", String.valueOf(i % 2 == 0));
            d.put("requirements", requirements[i % 5]);
            d.put("contact", "077" + (1000000 + i));
            reports.add(d);
        }
        return reports;
    }

    // files

    // loads teams and incidents from the CSV files; the very first run
    // (no team file yet) starts with the sample teams and creates the files
    private void loadData() {
        if (fileManager.fileExists(TEAMS_FILE)) {
            loadTeamsFromFile();
        } else {
            System.out.println("No team file found. Creating " + TEAMS_FILE + " with sample teams.");
            loadSampleData();
            saveData();
        }
        if (fileManager.fileExists(INCIDENTS_FILE)) {
            loadIncidentsFromFile();
        }
    }

    private void loadTeamsFromFile() {
        try {
            List<RescueTeam> teams = fileManager.loadTeams(TEAMS_FILE);
            for (int i = 0; i < teams.size(); i++) {
                try {
                    incidentManager.registerTeam(teams.get(i));
                } catch (InvalidTeamException e) {
                    System.out.println("  Skipped a team: " + e.getMessage());
                }
            }
            reportLoadProblems(TEAMS_FILE);
            System.out.println("Loaded " + incidentManager.getTeams().size() + " teams from " + TEAMS_FILE);
        } catch (FileOperationException e) {
            System.out.println("Could not read the team file: " + e.getMessage());
        } catch (InvalidCSVDataException e) {
            System.out.println("The team file is not valid: " + e.getMessage());
        }
    }

    private void loadIncidentsFromFile() {
        try {
            List<RescueIncident> incidents =
                    fileManager.loadIncidents(INCIDENTS_FILE, incidentManager.getTeams());
            for (int i = 0; i < incidents.size(); i++) {
                try {
                    incidentManager.addIncident(incidents.get(i));
                } catch (DuplicateIncidentException e) {
                    System.out.println("  Skipped an incident: " + e.getMessage());
                }
            }
            incidentManager.rebuildTeamWorkloads();
            reportLoadProblems(INCIDENTS_FILE);
            System.out.println("Loaded " + incidentManager.getIncidents().size()
                    + " incidents from " + INCIDENTS_FILE);
        } catch (FileOperationException e) {
            System.out.println("Could not read the incident file: " + e.getMessage());
        } catch (InvalidCSVDataException e) {
            System.out.println("The incident file is not valid: " + e.getMessage());
        }
    }

    // shows the rows that were skipped and keeps a backup copy of the file,
    // because saving later will rewrite the file without those rows
    private void reportLoadProblems(String path) {
        List<String> warnings = fileManager.getWarnings();
        if (warnings.isEmpty()) {
            return;
        }
        for (int i = 0; i < warnings.size(); i++) {
            System.out.println("  Skipped row - " + warnings.get(i));
        }
        try {
            fileManager.backupFile(path);
            System.out.println("  A backup of the original was saved as " + path + ".bak");
        } catch (FileOperationException e) {
            System.out.println("  Could not make a backup: " + e.getMessage());
        }
    }

    // saves teams and incidents after every change
    private void saveData() {
        try {
            fileManager.saveTeams(TEAMS_FILE, incidentManager.getTeams());
            fileManager.saveIncidents(INCIDENTS_FILE, incidentManager.getIncidents());
        } catch (FileOperationException e) {
            System.out.println("Warning: the data could not be saved. " + e.getMessage());
        }
    }

    // temporary sample data
    // (only used on the very first run, to create data/teams.csv)

    // builds a team and registers it with the manager
    private RescueTeam makeTeam(String id, String name, int max, String[] members,
                                String[] categories, String[] skills, String[] equipment) {
        RescueTeam team = new RescueTeam(id, name, max);
        for (int i = 0; i < members.length; i++) {
            team.addMember(members[i]);
        }
        for (int i = 0; i < categories.length; i++) {
            team.addAnimalCategory(categories[i]);
        }
        for (int i = 0; i < skills.length; i++) {
            team.addSkill(skills[i]);
        }
        for (int i = 0; i < equipment.length; i++) {
            String equipmentID = String.format("EQ-%03d", nextEquipmentNumber);
            nextEquipmentNumber++;
            team.addEquipment(new Equipment(equipmentID, equipment[i], "General"));
        }
        try {
            incidentManager.registerTeam(team);
        } catch (InvalidTeamException e) {
            System.out.println("Sample data error: " + e.getMessage());
        }
        return team;
    }

    private void loadSampleData() {
        makeTeam("T01", "Wing Rescue", 3,
                new String[]{"Nimal Perera", "Kasun Silva"},
                new String[]{"Bird"},
                new String[]{"Climbing", "First aid"},
                EQUIPMENT_OPTIONS);

        makeTeam("T02", "Scale Response", 3,
                new String[]{"Dilani Fernando", "Ruwan Jayasinghe"},
                new String[]{"Reptile"},
                new String[]{"Venomous animal handling", "Animal handling"},
                EQUIPMENT_OPTIONS);

        makeTeam("T03", "Ground Rescue", 3,
                new String[]{"Amal Wickramasinghe", "Sanduni Rajapaksa"},
                new String[]{"Mammal"},
                new String[]{"Animal handling", "First aid"},
                EQUIPMENT_OPTIONS);

        // Teams with fewer abilities, so the matching has real choices to make.
        makeTeam("T04", "Roof Rescue", 3,
                new String[]{"Chamara Bandara", "Tharindu Gunawardena"},
                new String[]{"Bird", "Reptile"},
                new String[]{"Climbing"},
                new String[]{"Climbing equipment", "Ladder"});

        makeTeam("T05", "Net and Carrier Unit", 2,
                new String[]{"Madhavi Senanayake", "Pradeep Kumara"},
                new String[]{"Bird", "Mammal"},
                new String[]{"Animal handling"},
                new String[]{"Net", "Animal carrier"});

        makeTeam("T06", "Wildlife First Response", 4,
                new String[]{"Ishara Dissanayake", "Lakmal Herath"},
                new String[]{"Bird", "Reptile", "Mammal"},
                new String[]{"Animal handling", "First aid"},
                new String[]{"Animal carrier"});

        // An unavailable team: it must never appear in the suitable list.
        RescueTeam night = makeTeam("T07", "Night Rescue", 2,
                new String[]{"Hasini Abeysekera", "Roshan Gamage"},
                new String[]{"Bird", "Mammal"},
                new String[]{"Animal handling"},
                new String[]{"Net"});
        night.setStatus("Unavailable");
    }
}