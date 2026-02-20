package com.leavemanagement.dao;

import com.leavemanagement.model.Employee;
import com.leavemanagement.model.Leave;
import com.leavemanagement.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminDAO {

    // Get dashboard statistics
    public Map<String, Integer> getDashboardStatistics() {
        Map<String, Integer> stats = new HashMap<>();
        String sql = "SELECT " +
                "(SELECT COUNT(*) FROM employees) as totalEmployees, " +
                "(SELECT COUNT(*) FROM leaves) as totalLeaves, " +
                "(SELECT COUNT(*) FROM leaves WHERE status='PENDING') as pendingLeaves, " +
                "(SELECT COUNT(*) FROM leaves WHERE status='APPROVED') as approvedLeaves, " +
                "(SELECT COUNT(*) FROM leaves WHERE status='REJECTED') as rejectedLeaves";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                stats.put("totalEmployees", rs.getInt("totalEmployees"));
                stats.put("totalLeaves", rs.getInt("totalLeaves"));
                stats.put("pendingLeaves", rs.getInt("pendingLeaves"));
                stats.put("approvedLeaves", rs.getInt("approvedLeaves"));
                stats.put("rejectedLeaves", rs.getInt("rejectedLeaves"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return stats;
    }

    // Get all employees with optional limit
    public List<Employee> getAllEmployees(Integer limit) {
        List<Employee> employees = new ArrayList<>();
        String sql = "SELECT * FROM employees ORDER BY id DESC";
        if (limit != null) {
            sql += " LIMIT ?";
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (limit != null) {
                pstmt.setInt(1, limit);
            }

            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                employees.add(extractEmployeeFromResultSet(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return employees;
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

    // Update employee
    public boolean updateEmployee(Employee employee) {
        String sql = "UPDATE employees SET name=?, email=?, department=?, designation=?, " +
                "role=?, total_leaves=?, remaining_leaves=? WHERE id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, employee.getName());
            pstmt.setString(2, employee.getEmail());
            pstmt.setString(3, employee.getDepartment());
            pstmt.setString(4, employee.getDesignation());
            pstmt.setString(5, employee.getRole());
            pstmt.setInt(6, employee.getTotalLeaves());
            pstmt.setInt(7, employee.getRemainingLeaves());
            pstmt.setInt(8, employee.getId());

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Delete employee
    public boolean deleteEmployee(int id) {
        String sql = "DELETE FROM employees WHERE id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get all leaves with optional limit
    public List<Leave> getAllLeaves(Integer limit) {
        List<Leave> leaves = new ArrayList<>();
        String sql = "SELECT l.*, e.name as employee_name, a.name as approver_name " +
                "FROM leaves l " +
                "LEFT JOIN employees e ON l.employee_id = e.id " +
                "LEFT JOIN employees a ON l.approved_by = a.id " +
                "ORDER BY l.applied_on DESC";
        if (limit != null) {
            sql += " LIMIT ?";
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (limit != null) {
                pstmt.setInt(1, limit);
            }

            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                leaves.add(extractLeaveFromResultSet(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return leaves;
    }

    // Update leave status
    public boolean updateLeaveStatus(int leaveId, String status, int approvedBy, String comments) {
        String sql = "UPDATE leaves SET status=?, approved_by=?, approved_on=NOW(), comments=? WHERE id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, status);
            pstmt.setInt(2, approvedBy);
            pstmt.setString(3, comments);
            pstmt.setInt(4, leaveId);

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get leave by ID
    public Leave getLeaveById(int id) {
        String sql = "SELECT l.*, e.name as employee_name, a.name as approver_name " +
                "FROM leaves l " +
                "LEFT JOIN employees e ON l.employee_id = e.id " +
                "LEFT JOIN employees a ON l.approved_by = a.id " +
                "WHERE l.id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractLeaveFromResultSet(rs);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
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

    // Extract leave from ResultSet
    private Leave extractLeaveFromResultSet(ResultSet rs) throws SQLException {
        Leave leave = new Leave();
        leave.setId(rs.getInt("id"));
        leave.setEmployeeId(rs.getInt("employee_id"));
        leave.setEmployeeName(rs.getString("employee_name"));
        leave.setLeaveType(rs.getString("leave_type"));
        leave.setFromDate(rs.getDate("from_date"));
        leave.setToDate(rs.getDate("to_date"));
        leave.setDays(rs.getInt("days"));
        leave.setReason(rs.getString("reason"));
        leave.setStatus(rs.getString("status"));
        leave.setAppliedOn(rs.getTimestamp("applied_on"));
        leave.setApprovedBy(rs.getInt("approved_by"));
        leave.setApproverName(rs.getString("approver_name"));
        leave.setApprovedOn(rs.getTimestamp("approved_on"));
        leave.setComments(rs.getString("comments"));
        return leave;
    }
}