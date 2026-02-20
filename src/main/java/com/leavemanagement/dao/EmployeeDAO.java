package com.leavemanagement.dao;

import com.leavemanagement.model.Employee;
import com.leavemanagement.util.DBConnection;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDAO {

    // Register new employee
    public boolean registerEmployee(Employee employee) {
        String sql = "INSERT INTO employees (employee_id, name, email, password, department, designation, joining_date, role) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String empId = generateEmployeeId();
            employee.setEmployeeId(empId);

            String hashedPassword = BCrypt.hashpw(employee.getPassword(), BCrypt.gensalt());

            pstmt.setString(1, empId);
            pstmt.setString(2, employee.getName());
            pstmt.setString(3, employee.getEmail());
            pstmt.setString(4, hashedPassword);
            pstmt.setString(5, employee.getDepartment());
            pstmt.setString(6, employee.getDesignation());
            pstmt.setDate(7, new java.sql.Date(employee.getJoiningDate().getTime()));
            pstmt.setString(8, employee.getRole() != null ? employee.getRole() : "EMPLOYEE");

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Login employee
    public Employee loginEmployee(String email, String password) {
        String sql = "SELECT * FROM employees WHERE email = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, email);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String hashedPassword = rs.getString("password");
                if (BCrypt.checkpw(password, hashedPassword)) {
                    return extractEmployeeFromResultSet(rs);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // Get employee by ID
    public Employee getEmployeeById(int id) {
        String sql = "SELECT * FROM employees WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractEmployeeFromResultSet(rs);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // Update leave balance
    public boolean updateLeaveBalance(int employeeId, int usedLeaves) {
        String sql = "UPDATE employees SET remaining_leaves = remaining_leaves - ? WHERE id = ? AND remaining_leaves >= ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, usedLeaves);
            pstmt.setInt(2, employeeId);
            pstmt.setInt(3, usedLeaves);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Generate unique employee ID
    private String generateEmployeeId() {
        String sql = "SELECT COUNT(*) FROM employees";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                int count = rs.getInt(1) + 1;
                return String.format("EMP%03d", count);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "EMP" + System.currentTimeMillis();
    }

    // Extract employee from ResultSet
    private Employee extractEmployeeFromResultSet(ResultSet rs) throws SQLException {
        Employee employee = new Employee();
        employee.setId(rs.getInt("id"));
        employee.setEmployeeId(rs.getString("employee_id"));
        employee.setName(rs.getString("name"));
        employee.setEmail(rs.getString("email"));
        employee.setDepartment(rs.getString("department"));
        employee.setDesignation(rs.getString("designation"));
        employee.setJoiningDate(rs.getDate("joining_date"));
        employee.setTotalLeaves(rs.getInt("total_leaves"));
        employee.setRemainingLeaves(rs.getInt("remaining_leaves"));
        employee.setRole(rs.getString("role"));
        employee.setCreatedAt(rs.getTimestamp("created_at"));
        employee.setUpdatedAt(rs.getTimestamp("updated_at"));
        return employee;
    }
}