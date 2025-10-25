import java.io.*;
import java.sql.*;
import java.util.*;

// ===== Room Base Class =====
class Room {
    protected int roomId;
    protected String type;
    protected double price;
    protected boolean available;

    public Room(int roomId, String type, double price, boolean available) {
        this.roomId = roomId;
        this.type = type;
        this.price = price;
        this.available = available;
    }

    public int getRoomId() { return roomId; }
    public String getType() { return type; }
    public double getPrice() { return price; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public void displayRoomDetails() {
        System.out.printf("%-5d %-10s %-10.2f %-10s%n", roomId, type, price, available ? "Yes" : "No");
    }
}

// ===== Subclasses (Inheritance + Polymorphism) =====
class SingleRoom extends Room {
    public SingleRoom(int id, double price, boolean available) {
        super(id, "Single", price, available);
    }

    @Override
    public void displayRoomDetails() {
        System.out.printf("%-5d %-10s %-10.2f %-10s%n", roomId, "Single", price, available ? "Yes" : "No");
    }
}

class DeluxeRoom extends Room {
    public DeluxeRoom(int id, double price, boolean available) {
        super(id, "Deluxe", price, available);
    }

    @Override
    public void displayRoomDetails() {
        System.out.printf("%-5d %-10s %-10.2f %-10s%n", roomId, "Deluxe", price, available ? "Yes" : "No");
    }
}

class SuiteRoom extends Room {
    public SuiteRoom(int id, double price, boolean available) {
        super(id, "Suite", price, available);
    }

    @Override
    public void displayRoomDetails() {
        System.out.printf("%-5d %-10s %-10.2f %-10s%n", roomId, "Suite", price, available ? "Yes" : "No");
    }
}

// ===== Booking Class =====
class Booking {
    private String customerName;
    private String contact;
    private int roomId;
    private int days;
    private double totalAmount;

    public Booking(String customerName, String contact, int roomId, int days, double totalAmount) {
        this.customerName = customerName;
        this.contact = contact;
        this.roomId = roomId;
        this.days = days;
        this.totalAmount = totalAmount;
    }

    public String getCustomerName() { return customerName; }
    public String getContact() { return contact; }
    public int getRoomId() { return roomId; }
    public int getDays() { return days; }
    public double getTotalAmount() { return totalAmount; }
}

// ===== File Handling =====
class FileHandler {
    private static final String FILE_PATH = "bookings.txt";

    public void saveBookingToFile(Booking booking) {
        try (FileWriter fw = new FileWriter(FILE_PATH, true)) {
            fw.write("Customer: " + booking.getCustomerName() + ", Contact: " + booking.getContact() +
                    ", Room ID: " + booking.getRoomId() + ", Days: " + booking.getDays() +
                    ", Total: " + booking.getTotalAmount() + "\n");
        } catch (IOException e) {
            System.out.println("File write error: " + e.getMessage());
        }
    }
}

// ===== Database Manager (JDBC) =====
class DatabaseManager {
    private final String URL = "jdbc:mysql://localhost:3306/hotel_db";
    private final String USER = "root"; // change if needed
    private final String PASS = "mani";     // your MySQL password

    public DatabaseManager() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (Exception e) {
            System.out.println("MySQL Driver not found!");
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    // Display all available rooms
    public void displayAvailableRooms() {
        System.out.println("\nAvailable Rooms:");
        System.out.printf("%-5s %-10s %-10s %-10s%n", "ID", "Type", "Price", "Available");
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM rooms WHERE is_available = TRUE");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Room r;
                String type = rs.getString("type");
                if (type.equalsIgnoreCase("Single"))
                    r = new SingleRoom(rs.getInt(1), rs.getDouble(3), rs.getBoolean(4));
                else if (type.equalsIgnoreCase("Deluxe"))
                    r = new DeluxeRoom(rs.getInt(1), rs.getDouble(3), rs.getBoolean(4));
                else
                    r = new SuiteRoom(rs.getInt(1), rs.getDouble(3), rs.getBoolean(4));
                r.displayRoomDetails();
            }
        } catch (Exception e) {
            System.out.println("Error fetching rooms: " + e.getMessage());
        }
    }

    // Get specific room details
    public Room getRoomById(int id) {
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM rooms WHERE room_id = ?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String type = rs.getString(2);
                if (type.equalsIgnoreCase("Single"))
                    return new SingleRoom(rs.getInt(1), rs.getDouble(3), rs.getBoolean(4));
                else if (type.equalsIgnoreCase("Deluxe"))
                    return new DeluxeRoom(rs.getInt(1), rs.getDouble(3), rs.getBoolean(4));
                else
                    return new SuiteRoom(rs.getInt(1), rs.getDouble(3), rs.getBoolean(4));
            }
        } catch (Exception e) {
            System.out.println("Error fetching room: " + e.getMessage());
        }
        return null;
    }

    // Add new booking
    public void addBooking(Booking booking) {
        try (Connection conn = connect()) {
            String sql = "INSERT INTO bookings (customer_name, contact, room_id, days, total_amount) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, booking.getCustomerName());
            ps.setString(2, booking.getContact());
            ps.setInt(3, booking.getRoomId());
            ps.setInt(4, booking.getDays());
            ps.setDouble(5, booking.getTotalAmount());
            ps.executeUpdate();

            PreparedStatement update = conn.prepareStatement("UPDATE rooms SET is_available = FALSE WHERE room_id = ?");
            update.setInt(1, booking.getRoomId());
            update.executeUpdate();

            System.out.println("✅ Booking added successfully!");
        } catch (Exception e) {
            System.out.println("Error saving booking: " + e.getMessage());
        }
    }

    // Cancel booking
    public void cancelBooking(int id) {
        try (Connection conn = connect()) {
            PreparedStatement ps = conn.prepareStatement("SELECT room_id FROM bookings WHERE booking_id = ?");
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int roomId = rs.getInt(1);
                PreparedStatement del = conn.prepareStatement("DELETE FROM bookings WHERE booking_id = ?");
                del.setInt(1, id);
                del.executeUpdate();

                PreparedStatement update = conn.prepareStatement("UPDATE rooms SET is_available = TRUE WHERE room_id = ?");
                update.setInt(1, roomId);
                update.executeUpdate();

                System.out.println("✅ Booking canceled successfully.");
            } else {
                System.out.println("Booking not found!");
            }
        } catch (Exception e) {
            System.out.println("Error canceling booking: " + e.getMessage());
        }
    }

    // Display all bookings
    public void displayBookings() {
        System.out.println("\nAll Bookings:");
        System.out.printf("%-5s %-15s %-15s %-8s %-8s %-10s%n", "ID", "Name", "Contact", "Room", "Days", "Total");
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM bookings");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                System.out.printf("%-5d %-15s %-15s %-8d %-8d %-10.2f%n",
                        rs.getInt(1), rs.getString(2), rs.getString(3),
                        rs.getInt(4), rs.getInt(5), rs.getDouble(6));
            }
        } catch (Exception e) {
            System.out.println("Error fetching bookings: " + e.getMessage());
        }
    }
}

// ===== Main Application =====
public class HotelRoomBookingSystem {
    private static final Scanner sc = new Scanner(System.in);
    private static final DatabaseManager db = new DatabaseManager();
    private static final FileHandler fileHandler = new FileHandler();

    public static void main(String[] args) {
        System.out.println("🏨 Welcome to Hotel Room Booking System 🏨");

        while (true) {
            try {
                System.out.println("\n-------- MAIN MENU --------");
                System.out.println("1. View Available Rooms");
                System.out.println("2. Book a Room");
                System.out.println("3. Cancel Booking");
                System.out.println("4. View All Bookings");
                System.out.println("5. Exit");
                System.out.print("Enter your choice: ");
                int choice = Integer.parseInt(sc.nextLine());

                switch (choice) {
                    case 1 -> db.displayAvailableRooms();
                    case 2 -> bookRoom();
                    case 3 -> cancelBooking();
                    case 4 -> db.displayBookings();
                    case 5 -> {
                        System.out.println("👋 Thank you! Exiting...");
                        System.exit(0);
                    }
                    default -> System.out.println("Invalid choice! Try again.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // Booking logic
    private static void bookRoom() {
        try {
            System.out.print("Enter your name: ");
            String name = sc.nextLine();
            System.out.print("Enter contact number: ");
            String contact = sc.nextLine();

            db.displayAvailableRooms();
            System.out.print("Enter Room ID to book: ");
            int roomId = Integer.parseInt(sc.nextLine());
            System.out.print("Enter number of days: ");
            int days = Integer.parseInt(sc.nextLine());

            Room room = db.getRoomById(roomId);
            if (room == null || !room.isAvailable()) {
                System.out.println("❌ Room not available!");
                return;
            }

            double total = room.getPrice() * days;
            Booking booking = new Booking(name, contact, roomId, days, total);
            db.addBooking(booking);
            fileHandler.saveBookingToFile(booking);
        } catch (Exception e) {
            System.out.println("Error booking room: " + e.getMessage());
        }
    }

    // Cancel logic
    private static void cancelBooking() {
        try {
            System.out.print("Enter Booking ID to cancel: ");
            int id = Integer.parseInt(sc.nextLine());
            db.cancelBooking(id);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
