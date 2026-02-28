import java.io.*;
import java.sql.*;
import java.util.*;

public class StudentManagementSystem {

    static final String URL = "jdbc:mysql://localhost:3306/studentdb";
    static final String USER = "root";
    static final String PASSWORD = "vineeth";

    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD)) {

            // ================= LOGIN =================
            System.out.println("===== LOGIN =====");
            System.out.print("Username: ");
            String username = sc.nextLine();

            System.out.print("Password: ");
            String password = sc.nextLine();

            PreparedStatement loginStmt = conn.prepareStatement(
                    "SELECT role FROM admin WHERE username=? AND password=?");
            loginStmt.setString(1, username);
            loginStmt.setString(2, password);

            ResultSet loginRs = loginStmt.executeQuery();

            if (!loginRs.next()) {
                System.out.println("Invalid Credentials!");
                return;
            }

            String role = loginRs.getString("role");
            System.out.println("Login Successful! Role: " + role);

            while (true) {

                System.out.println("\n1.Add Student");
                System.out.println("2.View Students");
                System.out.println("3.Update Student");
                System.out.println("4.Delete Student");
                System.out.println("5.Search Student");
                System.out.println("6.Sort by Marks");
                System.out.println("7.Top 3 Toppers");
                System.out.println("8.Export to CSV");
                System.out.println("9.Logout");
                System.out.print("Choose: ");

                int choice = sc.nextInt();
                sc.nextLine();

                switch (choice) {

                    // ================= ADD =================
                    case 1:
                        if (!role.equals("admin")) {
                            System.out.println("Access Denied! Admin Only.");
                            break;
                        }

                        System.out.print("Name: ");
                        String name = sc.nextLine();

                        PreparedStatement check = conn.prepareStatement(
                                "SELECT * FROM students WHERE name=?");
                        check.setString(1, name);
                        ResultSet dup = check.executeQuery();

                        if (dup.next()) {
                            System.out.println("Student already exists!");
                            break;
                        }

                        System.out.print("Department: ");
                        String dept = sc.nextLine();

                        System.out.print("Marks (0-100): ");
                        int marks = sc.nextInt();
                        if (marks < 0 || marks > 100) {
                            System.out.println("Invalid Marks!");
                            break;
                        }

                        System.out.print("Attendance (0-100%): ");
                        int attendance = sc.nextInt();
                        if (attendance < 0 || attendance > 100) {
                            System.out.println("Invalid Attendance!");
                            break;
                        }

                        PreparedStatement pst = conn.prepareStatement(
                                "INSERT INTO students(name,department,marks,attendance) VALUES(?,?,?,?)");
                        pst.setString(1, name);
                        pst.setString(2, dept);
                        pst.setInt(3, marks);
                        pst.setInt(4, attendance);
                        pst.executeUpdate();

                        System.out.println("Student Added Successfully!");
                        break;

                    // ================= VIEW =================
                    case 2:
                        displayQuery(conn, "SELECT * FROM students");
                        break;

                    // ================= UPDATE =================
                    case 3:
                        if (!role.equals("admin")) {
                            System.out.println("Access Denied! Admin Only.");
                            break;
                        }

                        System.out.print("Enter ID: ");
                        int upId = sc.nextInt();

                        System.out.print("New Marks: ");
                        int newMarks = sc.nextInt();

                        System.out.print("New Attendance: ");
                        int newAttendance = sc.nextInt();

                        PreparedStatement update = conn.prepareStatement(
                                "UPDATE students SET marks=?, attendance=? WHERE id=?");
                        update.setInt(1, newMarks);
                        update.setInt(2, newAttendance);
                        update.setInt(3, upId);
                        update.executeUpdate();

                        System.out.println("Updated Successfully!");
                        break;

                    // ================= DELETE =================
                    case 4:
                        if (!role.equals("admin")) {
                            System.out.println("Access Denied! Admin Only.");
                            break;
                        }

                        System.out.print("Enter ID: ");
                        int delId = sc.nextInt();

                        PreparedStatement delete = conn.prepareStatement(
                                "DELETE FROM students WHERE id=?");
                        delete.setInt(1, delId);
                        delete.executeUpdate();

                        System.out.println("Deleted Successfully!");
                        break;

                    // ================= SEARCH =================
                    case 5:
                        System.out.print("Enter ID: ");
                        int searchId = sc.nextInt();

                        PreparedStatement search = conn.prepareStatement(
                                "SELECT * FROM students WHERE id=?");
                        search.setInt(1, searchId);
                        ResultSet rs = search.executeQuery();

                        if (rs.next()) {
                            printHeader();
                            printRow(rs);
                            printFooter();
                        } else {
                            System.out.println("Student Not Found!");
                        }
                        break;

                    // ================= SORT =================
                    case 6:
                        System.out.println("1.Ascending  2.Descending");
                        int sortChoice = sc.nextInt();

                        String query = (sortChoice == 1)
                                ? "SELECT * FROM students ORDER BY marks ASC"
                                : "SELECT * FROM students ORDER BY marks DESC";

                        displayQuery(conn, query);
                        break;

                    // ================= TOP 3 =================
                    case 7:
                        displayQuery(conn,
                                "SELECT * FROM students ORDER BY marks DESC LIMIT 3");
                        break;

                    // ================= CSV =================
                    case 8:
                        exportCSV(conn);
                        break;

                    case 9:
                        System.out.println("Logged out.");
                        return;

                    default:
                        System.out.println("Invalid Option!");
                }
            }
        }
    }

    // ================= TABLE FORMATTING =================

    static void printHeader() {
        System.out.println("----------------------------------------------------------------------------");
        System.out.printf("%-5s %-15s %-10s %-8s %-12s %-6s%n",
                "ID", "Name", "Dept", "Marks", "Attendance", "Grade");
        System.out.println("----------------------------------------------------------------------------");
    }

    static void printFooter() {
        System.out.println("----------------------------------------------------------------------------");
    }

    static void displayQuery(Connection conn, String query) throws Exception {
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(query);

        printHeader();
        while (rs.next()) {
            printRow(rs);
        }
        printFooter();
    }

    static void printRow(ResultSet rs) throws Exception {
        int marks = rs.getInt("marks");
        String grade = calculateGrade(marks);

        System.out.printf("%-5d %-15s %-10s %-8d %-12d %-6s%n",
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("department"),
                marks,
                rs.getInt("attendance"),
                grade);
    }

    static String calculateGrade(int marks) {
        if (marks >= 90) return "A";
        else if (marks >= 75) return "B";
        else if (marks >= 60) return "C";
        else return "Fail";
    }

    static void exportCSV(Connection conn) throws Exception {
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery("SELECT * FROM students");

        FileWriter fw = new FileWriter("students.csv");
        fw.write("ID,Name,Department,Marks,Attendance\n");

        while (rs.next()) {
            fw.write(rs.getInt("id") + "," +
                    rs.getString("name") + "," +
                    rs.getString("department") + "," +
                    rs.getInt("marks") + "," +
                    rs.getInt("attendance") + "\n");
        }

        fw.close();
        System.out.println("Data Exported to students.csv");
    }
}