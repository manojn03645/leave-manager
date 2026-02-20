package com.leavemanagement.dao;

import com.leavemanagement.model.Leave;
import com.leavemanagement.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LeaveDAO {

    // Apply for leave
    public boolean applyLeave(Leave leave) {
        String sql = "INSERT INTO leaves (employee_id, leave_type, from_date, to_date, days, reason) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, leave.getEmployeeId());
            pstmt.setString(2, leave.getLeaveType());
            pstmt.setDate(3, new java.sql.Date(leave.getFromDate().getTime()));
            pstmt.setDate(4, new java.sql.Date(leave.getToDate().getTime()));
            pstmt.setInt(5, leave.getDays());
            pstmt.setString(6, leave.getReason());

            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get leaves by employee ID
    public List<Leave> getLeavesByEmployeeId(int employeeId) {
        List<Leave> leaves = new ArrayList<>();
        String sql = "SELECT l.*, e.name as employee_name, a.name as approver_name " +
                "FROM leaves l " +
                "LEFT JOIN employees e ON l.employee_id = e.id " +
                "LEFT JOIN employees a ON l.approved_by = a.id " +
                "WHERE l.employee_id = ? " +
                "ORDER BY l.applied_on DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, employeeId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                leaves.add(extractLeaveFromResultSet(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return leaves;
    }

    // Get all pending leaves
    public List<Leave> getAllPendingLeaves() {
        List<Leave> leaves = new ArrayList<>();
        String sql = "SELECT l.*, e.name as employee_name, e.department " +
                "FROM leaves l " +
                "JOIN employees e ON l.employee_id = e.id " +
                "WHERE l.status = 'PENDING' " +
                "ORDER BY l.applied_on ASC";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                leaves.add(extractLeaveFromResultSet(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return leaves;
    }

    // Delete leave (cancel request)
    public boolean deleteLeave(int leaveId) {
        String sql = "DELETE FROM leaves WHERE id=? AND status='PENDING'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, leaveId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Get leave statistics
    public LeaveStatistics getLeaveStatistics(int employeeId) {
        LeaveStatistics stats = new LeaveStatistics();
        String sql = "SELECT status, SUM(days) as total FROM leaves WHERE employee_id=? GROUP BY status";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, employeeId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                String status = rs.getString("status");
                int total = rs.getInt("total");

                switch (status) {
                    case "APPROVED":
                        stats.setApproved(total);
                        break;
                    case "PENDING":
                        stats.setPending(total);
                        break;
                    case "REJECTED":
                        stats.setRejected(total);
                        break;
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return stats;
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

    // Inner class for leave statistics
    public static class LeaveStatistics {
        private int approved = 0;
        private int pending = 0;
        private int rejected = 0;

        public int getApproved() { return approved; }
        public void setApproved(int approved) { this.approved = approved; }

        public int getPending() { return pending; }
        public void setPending(int pending) { this.pending = pending; }

        public int getRejected() { return rejected; }
        public void setRejected(int rejected) { this.rejected = rejected; }

        public int getTotal() { return approved + pending + rejected; }
    }
}