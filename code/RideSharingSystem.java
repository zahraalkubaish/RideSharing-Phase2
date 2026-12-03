import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class RideSharingSystem implements IRideSharingSystem {
    private final IBST<Integer, IRider> ridersById = new BST<>();
    private final IBST<String, IBST<Integer, IRider>> ridersByName = new BST<>();
    private final IBST<String, IBST<Integer, IRider>> ridersByHomeCity = new BST<>();
    private final IBST<Integer, IDriver> driversById = new BST<>();
    private final IBST<String, IDriver> driversByPlate = new BST<>();
    private final IBST<VehicleType, IBST<Integer, IDriver>> driversByVehicleType = new BST<>();
    private final IBST<Integer, IRide> ridesById = new BST<>();
    private final IBST<String, IBST<Integer, IRide>> ridesByPickupLocation = new BST<>();
    private final IBST<IDateTime, IBST<Integer, IRide>> ridesByPickupTime = new BST<>();
    private int nextRideId = 1;

    public RideSharingSystem() { }

    // Create an inner tree only when the outer key is new.
    private <K extends Comparable<K>, T> void addNested(IBST<K, IBST<Integer,T>> index, K key, int id, T value) {
        IBST<Integer,T> inner;
        if (index.findKey(key)) inner = index.retrieve();
        else {
            inner = new BST<Integer,T>();
            index.insert(key, inner);
        }
        inner.insert(id, value);
    }

    private <K extends Comparable<K>, T> void removeNested(IBST<K, IBST<Integer,T>> index, K key, int id) {
        if (index.findKey(key)) {
            IBST<Integer,T> inner = index.retrieve();
            inner.removeKey(id);
            if (inner.empty()) index.removeKey(key);
        }
    }

    private <K extends Comparable<K>, T> LinkedList<T> searchNested(IBST<K, IBST<Integer,T>> index, K key) {
        if (key != null && index.findKey(key)) return index.retrieve().inOrder();
        return new LinkedList<T>();
    }

    public boolean addRider(IRider rider) {
        if (rider == null || rider.getName() == null || rider.getHomeCity() == null || ridersById.findKey(rider.getId())) return false;
        ridersById.insert(rider.getId(), rider);
        addNested(ridersByName, rider.getName(), rider.getId(), rider);
        addNested(ridersByHomeCity, rider.getHomeCity(), rider.getId(), rider);
        return true;
    }
    public IRider searchRiderById(int id) {
        if (ridersById.findKey(id)) return ridersById.retrieve();
        return null;
    }
    public LinkedList<IRider> searchRidersByName(String name) { return searchNested(ridersByName, name); }
    public LinkedList<IRider> searchRidersByHomeCity(String city) { return searchNested(ridersByHomeCity, city); }
    public LinkedList<IRider> getAllRiders() { return ridersById.inOrder(); }

    public boolean addDriver(IDriver driver) {
        if (driver == null || driver.getVehiclePlate() == null || driver.getVehicleType() == null || driversById.findKey(driver.getId()) || driversByPlate.findKey(driver.getVehiclePlate())) return false;
        driversById.insert(driver.getId(), driver);
        driversByPlate.insert(driver.getVehiclePlate(), driver);
        addNested(driversByVehicleType, driver.getVehicleType(), driver.getId(), driver);
        return true;
    }
    public IDriver searchDriverById(int id) {
        if (driversById.findKey(id)) return driversById.retrieve();
        return null;
    }
    public LinkedList<IDriver> searchDriversByVehicleType(VehicleType type) { return searchNested(driversByVehicleType, type); }
    public LinkedList<IDriver> getAllDrivers() { return driversById.inOrder(); }

    public boolean removeRider(int id) {
        IRider rider = searchRiderById(id);
        if (rider == null) return false;
        // A traversal result is a snapshot; cancellation changes the actual schedule.
        LinkedList<IRide> rides = rider.getSchedule().inOrder();
        if (!rides.empty()) {
            rides.findFirst();
            while (true) {
                IRide ride = rides.retrieve();
                if (ride instanceof ISharedRide) {
                    ISharedRide shared = (ISharedRide) ride;
                    shared.removeParticipantById(id);
                    rider.getSchedule().removeKey(ride.getTimeSlot());
                    if (shared.isEmpty()) cancelRide(ride.getRideId());
                } else cancelRide(ride.getRideId());
                if (rides.last()) break;
                rides.findNext();
            }
        }
        ridersById.removeKey(id);
        removeNested(ridersByName, rider.getName(), id);
        removeNested(ridersByHomeCity, rider.getHomeCity(), id);
        return true;
    }
    public boolean removeDriver(int id) {
        IDriver driver = searchDriverById(id);
        if (driver == null) return false;
        LinkedList<IRide> rides = driver.getSchedule().inOrder();
        if (!rides.empty()) {
            rides.findFirst();
            while (true) {
                cancelRide(rides.retrieve().getRideId());
                if (rides.last()) break;
                rides.findNext();
            }
        }
        driversById.removeKey(id);
        driversByPlate.removeKey(driver.getVehiclePlate());
        removeNested(driversByVehicleType, driver.getVehicleType(), id);
        return true;
    }
    public int nbKeyCompRiderById(int id) { return ridersById.nbKeyComp(id); }
    private IBST<?,?> getIndex(IndexName index) {
        switch (index) {
            case RIDERS_BY_ID: return ridersById;
            case RIDERS_BY_NAME: return ridersByName;
            case RIDERS_BY_HOME_CITY: return ridersByHomeCity;
            case DRIVERS_BY_ID: return driversById;
            case DRIVERS_BY_PLATE: return driversByPlate;
            case DRIVERS_BY_VEHICLE_TYPE: return driversByVehicleType;
            case RIDES_BY_ID: return ridesById;
            case RIDES_BY_PICKUP_LOCATION: return ridesByPickupLocation;
            case RIDES_BY_PICKUP_TIME: return ridesByPickupTime;
            default: throw new IllegalArgumentException("Unknown index");
        }
    }
    public int indexSize(IndexName index) { return getIndex(index).size(); }
    public int indexHeight(IndexName index) { return getIndex(index).height(); }

    public int loadRidersFromCSV(String path) {
        if (path == null || path.trim().isEmpty()) {
            return -1;
        }
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] p = line.split(",", -1);
                if (p.length != 5) continue;
                try {
                    if (addRider(new Rider(Integer.parseInt(p[0].trim()), p[1].trim(), p[2].trim(), p[3].trim(), p[4].trim()))) count++;
                } catch (IllegalArgumentException e) { /* Skip invalid record. */ }
            }
        } catch (IOException e) { return -1; }
        return count;
    }
    public int loadDriversFromCSV(String path) {
        if (path == null || path.trim().isEmpty()) {
            return -1;
        }
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] p = line.split(",", -1);
                if (p.length != 5) continue;
                try {
                    if (addDriver(new Driver(Integer.parseInt(p[0].trim()), p[1].trim(), p[2].trim(), p[3].trim(), VehicleType.valueOf(p[4].trim())))) count++;
                } catch (IllegalArgumentException e) { /* Skip invalid record. */ }
            }
        } catch (IOException e) { return -1; }
        return count;
    }

     /*
      Schedules every ride in the file, in file order.
      Line layout: type,pickup,start,end,dropoff,driverId,riderIds
      Returns the number of rides scheduled, or -1 if the file cannot be opened.
     */
    @Override
    public int loadRidesFromCSV(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            return -1;
        }

        // Open the file separately so that a missing file returns -1
        BufferedReader br;
        try {
            br = new BufferedReader(new FileReader(filePath.trim()));
        } catch (IOException e) {
            return -1;
        }

        int loadedCount = 0;
        try (BufferedReader reader = br) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                // A bad line is skipped without stopping the loading
                try {
                    String[] parts = line.split(",", -1);
                    if (parts.length != 7) {
                        continue;
                    }

                    String type = parts[0].trim();
                    String pickupLocation = parts[1].trim();
                    String startStr = parts[2].trim();
                    String endStr = parts[3].trim();
                    String dropoffLocation = parts[4].trim();
                    int driverId = Integer.parseInt(parts[5].trim());
                    String ridersPart = parts[6].trim();

                    if (pickupLocation.isEmpty() || dropoffLocation.isEmpty() || ridersPart.isEmpty()) {
                        continue;
                    }

                    IDateTime start = DateTime.parse(startStr);
                    IDateTime end = DateTime.parse(endStr);
                    ITimeSlot timeSlot = new TimeSlot(start, end);

                    // Private rides have one rider ID; shared rides separate IDs with ';'
                    int rideId = -1;
                    if (type.equalsIgnoreCase("PRIVATE")) {
                        if (ridersPart.contains(";")) {
                            continue;
                        }
                        int riderId = Integer.parseInt(ridersPart);
                        rideId = schedulePrivateRide(pickupLocation, dropoffLocation, timeSlot, riderId, driverId);
                    } else if (type.equalsIgnoreCase("SHARED")) {
                        String[] riderTokens = ridersPart.split(";");
                        int[] riderIds = new int[riderTokens.length];
                        for (int i = 0; i < riderTokens.length; i++) {
                            riderIds[i] = Integer.parseInt(riderTokens[i].trim());
                        }
                        rideId = scheduleSharedRide(pickupLocation, dropoffLocation, timeSlot, riderIds, driverId);
                    } else {
                        continue;
                    }

                    if (rideId != -1) {
                        loadedCount++;
                    }
                } catch (Exception rowEx) {
                    // Skip malformed line and continue loading remaining rows
                }
            }
        } catch (IOException e) {
            return loadedCount;
        }

        return loadedCount;
    }

     /*
      Schedules a ride for one rider.
      Returns the new ride ID, or -1 if the input is invalid, the rider or driver
      does not exist, or either of them has an overlapping ride.
     */
    @Override
    public int schedulePrivateRide(String pickupLocation, String dropoffLocation,
                                   ITimeSlot timeSlot, int riderId, int driverId) {
        if (pickupLocation == null || pickupLocation.trim().isEmpty()
                || dropoffLocation == null || dropoffLocation.trim().isEmpty()
                || timeSlot == null) {
            return -1;
        }

        IRider rider = searchRiderById(riderId);
        IDriver driver = searchDriverById(driverId);
        if (rider == null || driver == null) {
            return -1;
        }

        // Slots compare as equal when they overlap, so findKey detects conflicts
        if (rider.getSchedule().findKey(timeSlot) || driver.getSchedule().findKey(timeSlot)) {
            return -1;
        }

        // The ID is consumed only after all checks pass
        int rideId = nextRideId;
        IRide ride = new PrivateRide(rideId, pickupLocation.trim(), dropoffLocation.trim(),
                timeSlot, rider, driver);

        rider.getSchedule().insert(timeSlot, ride);
        driver.getSchedule().insert(timeSlot, ride);
        addRideToIndexes(ride);

        nextRideId++;
        return rideId;
    }

    /*
      Schedules a ride for two or more different riders.
      All checks are done before any change, so a failed request changes nothing.
      Returns the new ride ID, or -1.
     */
    @Override
    public int scheduleSharedRide(String pickupLocation, String dropoffLocation,
                                  ITimeSlot timeSlot, int[] riderIds, int driverId) {
        if (pickupLocation == null || pickupLocation.trim().isEmpty()
                || dropoffLocation == null || dropoffLocation.trim().isEmpty()
                || timeSlot == null || riderIds == null || riderIds.length < 2) {
            return -1;
        }

        // Reject duplicate rider IDs
        for (int i = 0; i < riderIds.length; i++) {
            for (int j = i + 1; j < riderIds.length; j++) {
                if (riderIds[i] == riderIds[j]) {
                    return -1;
                }
            }
        }

        // The driver must exist and be free
        IDriver driver = searchDriverById(driverId);
        if (driver == null || driver.getSchedule().findKey(timeSlot)) {
            return -1;
        }

        // Every rider must exist and be free
        IRider[] riders = new IRider[riderIds.length];
        for (int i = 0; i < riderIds.length; i++) {
            IRider r = searchRiderById(riderIds[i]);
            if (r == null || r.getSchedule().findKey(timeSlot)) {
                return -1;
            }
            riders[i] = r;
        }

        // All checks passed: create the ride and update every schedule
        int rideId = nextRideId;
        SharedRide ride = new SharedRide(rideId, pickupLocation.trim(), dropoffLocation.trim(),
                timeSlot, driver);

        for (int i = 0; i < riders.length; i++) {
            ride.addParticipant(riders[i]);
            riders[i].getSchedule().insert(timeSlot, ride);
        }

        driver.getSchedule().insert(timeSlot, ride);
        addRideToIndexes(ride);

        nextRideId++;
        return rideId;
    }

     /*
      Deletes a ride from the schedules of its driver and riders and from the
      ride indexes. Returns false if there is no ride with this ID.
     */
    @Override
    public boolean cancelRide(int rideId) {
        IRide ride = searchRideById(rideId);
        if (ride == null) {
            return false;
        }

        // Free the time slot in the driver's schedule
        IDriver driver = ride.getDriver();
        if (driver != null) {
            driver.getSchedule().removeKey(ride.getTimeSlot());
        }

        // Free the time slot in the schedule of each rider
        if (ride instanceof PrivateRide) {
            IRider rider = ((PrivateRide) ride).getRider();
            if (rider != null) {
                rider.getSchedule().removeKey(ride.getTimeSlot());
            }
        } else if (ride instanceof SharedRide) {
            LinkedList<IRider> participants = ((SharedRide) ride).getParticipants();
            if (participants != null && !participants.empty()) {
                participants.findFirst();
                while (true) {
                    IRider r = participants.retrieve();
                    if (r != null) {
                        r.getSchedule().removeKey(ride.getTimeSlot());
                    }
                    if (participants.last()) {
                        break;
                    }
                    participants.findNext();
                }
            }
        }

        removeRideFromIndexes(ride);
        return true;
    }

     /*
      Returns the rides from this pickup location, sorted by ride ID.
     */
    @Override
    public LinkedList<IRide> searchRidesByPickupLocation(String pickupLocation) {
        LinkedList<IRide> result = new LinkedList<IRide>();
        if (pickupLocation == null || pickupLocation.trim().isEmpty()) {
            return result;
        }

        IBST<String, IBST<Integer, IRide>> locationIndex = ridesByPickupLocation;
        if (locationIndex == null || !locationIndex.findKey(pickupLocation.trim())) {
            return result;
        }

        IBST<Integer, IRide> innerRides = locationIndex.retrieve();
        if (innerRides != null) {
            return innerRides.inOrder();
        }
        return result;
    }

     /*
      Returns the rides of every rider with this full name,
      each ride once, sorted by ride ID.
     */
    @Override
    public LinkedList<IRide> searchRidesByRiderName(String riderName) {
        if (riderName == null || riderName.trim().isEmpty()) {
            return new LinkedList<IRide>();
        }

        // Temporary BST keyed by ride ID: removes duplicates and keeps the order
        BST<Integer, IRide> uniqueSortedRides = new BST<Integer, IRide>();
        LinkedList<IRider> matchingRiders = searchRidersByName(riderName.trim());

        if (matchingRiders != null && !matchingRiders.empty()) {
            matchingRiders.findFirst();
            while (true) {
                IRider rider = matchingRiders.retrieve();
                if (rider != null && rider.getSchedule() != null) {
                    LinkedList<IRide> riderRides = rider.getSchedule().inOrder();
                    if (riderRides != null && !riderRides.empty()) {
                        riderRides.findFirst();
                        while (true) {
                            IRide ride = riderRides.retrieve();
                            if (ride != null) {
                                uniqueSortedRides.insert(ride.getRideId(), ride);
                            }
                            if (riderRides.last()) {
                                break;
                            }
                            riderRides.findNext();
                        }
                    }
                }

                if (matchingRiders.last()) {
                    break;
                }
                matchingRiders.findNext();
            }
        }

        return uniqueSortedRides.inOrder();
    }

     /*
      Returns the rides whose pickup time is between from and to (inclusive),
      sorted by pickup time, then ride ID.
     */
    @Override
    public LinkedList<IRide> searchRidesByPickupTimeRange(IDateTime from, IDateTime to) {
        LinkedList<IRide> result = new LinkedList<IRide>();
        if (from == null || to == null || from.compareTo(to) > 0) {
            return result;
        }

        IBST<IDateTime, IBST<Integer, IRide>> timeIndex = ridesByPickupTime;
        if (timeIndex == null) {
            return result;
        }

        // Each result is the inner tree of rides that share one pickup time
        LinkedList<IBST<Integer, IRide>> matchingBuckets = timeIndex.rangeSearch(from, to);
        if (matchingBuckets != null && !matchingBuckets.empty()) {
            matchingBuckets.findFirst();
            while (true) {
                IBST<Integer, IRide> innerRides = matchingBuckets.retrieve();
                if (innerRides != null) {
                    LinkedList<IRide> bucketRides = innerRides.inOrder();
                    if (bucketRides != null && !bucketRides.empty()) {
                        bucketRides.findFirst();
                        while (true) {
                            result.insert(bucketRides.retrieve());
                            if (bucketRides.last()) {
                                break;
                            }
                            bucketRides.findNext();
                        }
                    }
                }

                if (matchingBuckets.last()) {
                    break;
                }
                matchingBuckets.findNext();
            }
        }

        return result;
    }

     /*
      Returns the participants of a shared ride, sorted by rider ID.
      The list is empty if the ID is not a shared ride.
     */
    @Override
    public LinkedList<IRider> getSharedRideParticipants(int rideId) {
        IRide ride = searchRideById(rideId);
        if (ride == null || !(ride instanceof SharedRide)) {
            return new LinkedList<IRider>();
        }

        LinkedList<IRider> participants = ((SharedRide) ride).getParticipants();
        return (participants != null) ? participants : new LinkedList<IRider>();
    }

     /*
      Returns all rides alphabetically by pickup location (ties by ride ID).
     */
    @Override
    public LinkedList<IRide> getAllRidesAlphabetically() {
        LinkedList<IRide> result = new LinkedList<IRide>();

        IBST<String, IBST<Integer, IRide>> locationIndex = ridesByPickupLocation;
        if (locationIndex == null) {
            return result;
        }

        // In-order over locations, then in-order over ride IDs: no sorting needed
        LinkedList<IBST<Integer, IRide>> innerTrees = locationIndex.inOrder();
        if (innerTrees != null && !innerTrees.empty()) {
            innerTrees.findFirst();
            while (true) {
                IBST<Integer, IRide> innerRides = innerTrees.retrieve();
                if (innerRides != null) {
                    LinkedList<IRide> locationRides = innerRides.inOrder();
                    if (locationRides != null && !locationRides.empty()) {
                        locationRides.findFirst();
                        while (true) {
                            result.insert(locationRides.retrieve());
                            if (locationRides.last()) {
                                break;
                            }
                            locationRides.findNext();
                        }
                    }
                }

                if (innerTrees.last()) {
                    break;
                }
                innerTrees.findNext();
            }
        }

        return result;
    }

     /*
      Returns the drivers of this vehicle type who are free during the time slot,
      sorted by ID.
     */
    @Override
    public LinkedList<IDriver> findAvailableDrivers(ITimeSlot timeSlot, VehicleType vehicleType) {
        LinkedList<IDriver> result = new LinkedList<IDriver>();
        if (timeSlot == null || vehicleType == null) {
            return result;
        }

        IBST<VehicleType, IBST<Integer, IDriver>> vehicleIndex = driversByVehicleType;
        if (vehicleIndex == null || !vehicleIndex.findKey(vehicleType)) {
            return result;
        }

        // Only drivers of the requested type are checked
        IBST<Integer, IDriver> innerDrivers = vehicleIndex.retrieve();
        LinkedList<IDriver> driversByType = (innerDrivers != null) ? innerDrivers.inOrder() : null;
        if (driversByType != null && !driversByType.empty()) {
            driversByType.findFirst();
            while (true) {
                IDriver driver = driversByType.retrieve();
                if (driver != null && driver.getSchedule() != null
                        && !driver.getSchedule().findKey(timeSlot)) {
                    result.insert(driver);
                }

                if (driversByType.last()) {
                    break;
                }
                driversByType.findNext();
            }
        }

        return result;
    }

    // Helper methods for the three ride indexes

    // Returns the ride with this ID, or null if there is none.
    private IRide searchRideById(int rideId) {
        if (ridesById.findKey(rideId)) return ridesById.retrieve();
        return null;
    }

    // Inserts a new ride into the three ride indexes.
    private void addRideToIndexes(IRide ride) {
        ridesById.insert(ride.getRideId(), ride);
        addNested(ridesByPickupLocation, ride.getPickupLocation(), ride.getRideId(), ride);
        addNested(ridesByPickupTime, ride.getTimeSlot().getStart(), ride.getRideId(), ride);
    }

    // Removes a ride from the three ride indexes.
    private void removeRideFromIndexes(IRide ride) {
        ridesById.removeKey(ride.getRideId());
        removeNested(ridesByPickupLocation, ride.getPickupLocation(), ride.getRideId());
        removeNested(ridesByPickupTime, ride.getTimeSlot().getStart(), ride.getRideId());
    }
}
