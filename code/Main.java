import java.util.Scanner;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        IRideSharingSystem system = new RideSharingSystem();

        // 1. Load the three CSV files in the required order
        int ridersLoaded = system.loadRidersFromCSV("riders_100.csv");
        int driversLoaded = system.loadDriversFromCSV("drivers_30.csv");
        int ridesLoaded = system.loadRidesFromCSV("rides_40.csv");

        System.out.println("Loaded riders: " + ridersLoaded);
        System.out.println("Loaded drivers: " + driversLoaded);
        System.out.println("Loaded rides: " + ridesLoaded);

        // 2. Interactive menu loop
        int choice;
        do {
            printMenu();
            choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1:
                    listAllRiders(system);
                    break;
                case 2:
                    searchRiderById(system);
                    break;
                case 3:
                    searchRidersByHomeCity(system);
                    break;
                case 4:
                    listAllRidesAlphabetically(system);
                    break;
                case 5:
                    showSchedule(system);
                    break;
                case 6:
                    showIndexStats(system);
                    break;
                case 7:
                    addRider(system);
                    break;
                case 8:
                    searchRidesByTimeRange(system);
                    break;
                case 9:
                    findAvailableDrivers(system);
                    break;
                case 10:
                    addRide(system);
                    break;
                case 11:
                    cancelRide(system);
                    break;
                case 12:
                    removeRider(system);
                    break;
                case 0:
                    System.out.println("Exiting the program. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice. Please enter a number between 0 and 12.");
            }
        } while (choice != 0);

        scanner.close();
    }

    private static void printMenu() {
        System.out.println("\n==================== COMMAND-LINE MENU ====================");
        System.out.println("1. List all riders");
        System.out.println("2. Search for a rider by ID + key comparisons");
        System.out.println("3. Search for riders by home city");
        System.out.println("4. List all rides alphabetically by pickup location");
        System.out.println("5. Show rider or driver schedule");
        System.out.println("6. Show index sizes and heights");
        System.out.println("7. Add a rider");
        System.out.println("8. Search rides by pickup time range");
        System.out.println("9. Find available drivers");
        System.out.println("10. Add a private or shared ride");
        System.out.println("11. Cancel a ride");
        System.out.println("12. Remove a rider");
        System.out.println("0. Exit the program");
        System.out.println("===========================================================");
    }

    // 1. List all riders
    private static void listAllRiders(IRideSharingSystem system) {
        LinkedList<IRider> riders = system.getAllRiders();
        printLinkedList(riders);
    }

    // 2. Search for a rider by ID and show the number of key comparisons
    private static void searchRiderById(IRideSharingSystem system) {
        int id = readInt("Enter Rider ID: ");
        IRider rider = system.searchRiderById(id);
        int comparisons = system.nbKeyCompRiderById(id);

        if (rider != null) {
            System.out.println(rider);
        } else {
            System.out.println("No rider found with ID " + id + ".");
        }
        System.out.println("Key comparisons: " + comparisons);
    }

    // 3. Search for riders by home city
    private static void searchRidersByHomeCity(IRideSharingSystem system) {
        System.out.print("Enter home city: ");
        String city = scanner.nextLine().trim();
        LinkedList<IRider> riders = system.searchRidersByHomeCity(city);
        printLinkedList(riders);
    }

    // 4. List all rides alphabetically by pickup location
    private static void listAllRidesAlphabetically(IRideSharingSystem system) {
        LinkedList<IRide> rides = system.getAllRidesAlphabetically();
        printLinkedList(rides);
    }

    // 5. Show the schedule of a rider or a driver in time order
    private static void showSchedule(IRideSharingSystem system) {
        int type = readInt("Show schedule for (1) Rider or (2) Driver? ");
        if (type != 1 && type != 2) {
            System.out.println("Invalid selection.");
            return;
        }

        int id = readInt("Enter ID: ");
        IPerson person = (type == 1) ? system.searchRiderById(id) : system.searchDriverById(id);
        if (person == null) {
            System.out.println("Person not found.");
            return;
        }

        IBST<ITimeSlot, IRide> schedule = person.getSchedule();
        if (schedule == null || schedule.empty()) {
            System.out.println("No results.");
        } else {
            printLinkedList(schedule.inOrder());
        }
    }

    // 6. Show size, height, and smallest possible height of all nine indexes
    private static void showIndexStats(IRideSharingSystem system) {
        System.out.printf("%-26s | %-6s | %-6s | %-15s%n", "Index Name", "Size", "Height", "Min Height");
        System.out.println("----------------------------------------------------------------");
        for (IndexName idx : IndexName.values()) {
            int size = system.indexSize(idx);
            int height = system.indexHeight(idx);
            int minHeight = (size == 0) ? 0 : (int) Math.ceil(Math.log(size + 1) / Math.log(2));
            System.out.printf("%-26s | %-6d | %-6d | %-15d%n", idx.name(), size, height, minHeight);
        }
    }

    // 7. Add a rider
    private static void addRider(IRideSharingSystem system) {
        try {
            int id = readInt("Enter Rider ID: ");
            System.out.print("Enter full name: ");
            String name = scanner.nextLine().trim();
            System.out.print("Enter email: ");
            String email = scanner.nextLine().trim();
            System.out.print("Enter phone number (10 digits): ");
            String phone = scanner.nextLine().trim();
            System.out.print("Enter home city: ");
            String city = scanner.nextLine().trim();

            IRider rider = new Rider(id, name, email, phone, city);
            if (system.addRider(rider)) {
                System.out.println("Rider added successfully.");
            } else {
                System.out.println("Failed to add rider (ID may already exist).");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid input: " + e.getMessage());
        }
    }

    // 8. List the rides whose pickup time falls in a given range
    private static void searchRidesByTimeRange(IRideSharingSystem system) {
        IDateTime from = readDateTime("Enter start date/time (MM/DD/YYYY HH:MM, 0 to return): ");
        if (from == null) {
            return;
        }
        IDateTime to = readDateTime("Enter end date/time (MM/DD/YYYY HH:MM, 0 to return): ");
        if (to == null) {
            return;
        }

        printLinkedList(system.searchRidesByPickupTimeRange(from, to));
    }

    // 9. Find available drivers of a vehicle type for a time slot
    private static void findAvailableDrivers(IRideSharingSystem system) {
        VehicleType vehicleType = readVehicleType();
        if (vehicleType == null) {
            return;
        }

        ITimeSlot slot = readTimeSlot();
        if (slot == null) {
            return;
        }

        LinkedList<IDriver> drivers = system.findAvailableDrivers(slot, vehicleType);
        printLinkedList(drivers);
    }

    // 10. Add a private or shared ride
    private static void addRide(IRideSharingSystem system) {
        int type = readInt("Ride type: (1) Private or (2) Shared? ");
        if (type != 1 && type != 2) {
            System.out.println("Invalid ride type.");
            return;
        }

        System.out.print("Enter pickup location: ");
        String pickup = scanner.nextLine().trim();
        System.out.print("Enter drop-off location: ");
        String dropoff = scanner.nextLine().trim();

        ITimeSlot slot = readTimeSlot();
        if (slot == null) {
            return;
        }

        int driverId = readInt("Enter Driver ID: ");
        int rideId;

        if (type == 1) {
            int riderId = readInt("Enter Rider ID: ");
            rideId = system.schedulePrivateRide(pickup, dropoff, slot, riderId, driverId);
        } else {
            int count = readInt("Enter number of riders (at least 2): ");
            if (count < 2) {
                System.out.println("A shared ride requires at least 2 riders.");
                return;
            }
            int[] riderIds = new int[count];
            for (int i = 0; i < count; i++) {
                riderIds[i] = readInt("Enter Rider #" + (i + 1) + " ID: ");
            }
            rideId = system.scheduleSharedRide(pickup, dropoff, slot, riderIds, driverId);
        }

        if (rideId != -1) {
            System.out.println("Ride scheduled successfully! Assigned Ride ID: " + rideId);
        } else {
            System.out.println("Failed to schedule ride (check IDs, duplicates, or time conflicts).");
        }
    }

    // 11. Cancel a ride
    private static void cancelRide(IRideSharingSystem system) {
        int rideId = readInt("Enter Ride ID to cancel: ");
        if (system.cancelRide(rideId)) {
            System.out.println("Ride " + rideId + " cancelled successfully.");
        } else {
            System.out.println("Failed to cancel ride (Ride ID not found).");
        }
    }

    // 12. Remove a rider
    private static void removeRider(IRideSharingSystem system) {
        int riderId = readInt("Enter Rider ID to remove: ");
        if (system.removeRider(riderId)) {
            System.out.println("Rider " + riderId + " removed successfully.");
        } else {
            System.out.println("Failed to remove rider (Rider ID not found).");
        }
    }

    // ==================== Input and output helpers ====================

    // Prints one item per line, or a message if the list is empty
    private static <T> void printLinkedList(LinkedList<T> list) {
        if (list == null || list.empty()) {
            System.out.println("No results.");
            return;
        }
        list.findFirst();
        while (!list.last()) {
            System.out.println(list.retrieve());
            list.findNext();
        }
        System.out.println(list.retrieve());
    }

    // Keeps asking until the user enters a valid integer
    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Invalid integer. Please try again.");
            }
        }
    }

    // Reads one date/time and repeats the question until the input is valid.
// Returns null if the user enters 0 to return to the menu.
private static IDateTime readDateTime(String prompt) {
    while (true) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();

        if (input.equals("0")) {
            return null;
        }

        try {
            // Expected format: MM/DD/YYYY HH:MM
            String[] parts = input.split("\\s+");
            if (parts.length != 2) {
                throw new IllegalArgumentException();
            }
            String[] date = parts[0].split("/");
            String[] time = parts[1].split(":");
            if (date.length != 3 || time.length != 2) {
                throw new IllegalArgumentException();
            }

            int month = Integer.parseInt(date[0]);
            int day = Integer.parseInt(date[1]);
            int year = Integer.parseInt(date[2]);
            int hour = Integer.parseInt(time[0]);
            int minute = Integer.parseInt(time[1]);

            return new DateTime(year, month, day, hour, minute);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid date/time. Try again, or enter 0 to return to the menu.");
        }
    }
}

// Reads the pickup and drop-off date/times and repeats both questions
// until the pickup is before the drop-off.
// Returns null if the user enters 0 to return to the menu.
private static ITimeSlot readTimeSlot() {
    while (true) {
        IDateTime start = readDateTime("Enter pickup date/time (MM/DD/YYYY HH:MM, 0 to return): ");
        if (start == null) {
            return null;
        }
        IDateTime end = readDateTime("Enter drop-off date/time (MM/DD/YYYY HH:MM, 0 to return): ");
        if (end == null) {
            return null;
        }

        try {
            return new TimeSlot(start, end);
        } catch (IllegalArgumentException e) {
            System.out.println("Drop-off must be after pickup. Please try again.");
        }
    }
}

    // Reads a vehicle type; returns null if it does not exist
    private static VehicleType readVehicleType() {
        System.out.println("Available Vehicle Types: SEDAN, LUXURY_SEDAN, SUV, VAN");
        System.out.print("Enter vehicle type: ");
        String input = scanner.nextLine().trim().toUpperCase();
        try {
            return VehicleType.valueOf(input);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid vehicle type.");
            return null;
        }
    }
}
