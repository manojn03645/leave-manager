package com.leavemanagement.controller;

import com.leavemanagement.dao.EmployeeDAO;
import com.leavemanagement.dao.LeaveDAO;
import com.leavemanagement.model.Employee;
import com.leavemanagement.model.Leave;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/leaves/*")
public class LeaveServlet extends HttpServlet {
    private LeaveDAO leaveDAO = new LeaveDAO();
    private EmployeeDAO employeeDAO = new EmployeeDAO();
    private ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void init() throws ServletException {
        super.init();
        objectMapper.setDateFormat(new SimpleDateFormat("yyyy-MM-dd"));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("employee") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        Employee currentUser = (Employee) session.getAttribute("employee");
        response.setContentType("application/json");

        String pathInfo = request.getPathInfo();

        try {
            if (pathInfo == null || pathInfo.equals("/")) {
                List<Leave> leaves;
                if ("ADMIN".equals(currentUser.getRole())) {
                    leaves = leaveDAO.getAllPendingLeaves();
                } else {
                    leaves = leaveDAO.getLeavesByEmployeeId(currentUser.getId());
                }
                response.getWriter().write(objectMapper.writeValueAsString(leaves));

            } else if (pathInfo.equals("/pending")) {
                if (!"ADMIN".equals(currentUser.getRole())) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
                List<Leave> pendingLeaves = leaveDAO.getAllPendingLeaves();
                response.getWriter().write(objectMapper.writeValueAsString(pendingLeaves));

            } else if (pathInfo.equals("/my-leaves")) {
                List<Leave> myLeaves = leaveDAO.getLeavesByEmployeeId(currentUser.getId());
                response.getWriter().write(objectMapper.writeValueAsString(myLeaves));

            } else if (pathInfo.equals("/statistics")) {
                LeaveDAO.LeaveStatistics stats = leaveDAO.getLeaveStatistics(currentUser.getId());
                Map<String, Object> result = new HashMap<>();
                result.put("statistics", stats);
                result.put("remainingLeaves", currentUser.getRemainingLeaves());
                result.put("totalLeaves", currentUser.getTotalLeaves());
                response.getWriter().write(objectMapper.writeValueAsString(result));
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("employee") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        Employee currentUser = (Employee) session.getAttribute("employee");
        response.setContentType("application/json");

        String pathInfo = request.getPathInfo();

        try {
            if (pathInfo == null || pathInfo.equals("/apply")) {
                Leave leave = objectMapper.readValue(request.getReader(), Leave.class);
                leave.setEmployeeId(currentUser.getId());

                if (leave.getDays() > currentUser.getRemainingLeaves()) {
                    Map<String, Object> error = new HashMap<>();
                    error.put("success", false);
                    error.put("message", "Insufficient leave balance");
                    response.getWriter().write(objectMapper.writeValueAsString(error));
                    return;
                }

                boolean applied = leaveDAO.applyLeave(leave);

                Map<String, Object> result = new HashMap<>();
                if (applied) {
                    employeeDAO.updateLeaveBalance(currentUser.getId(), leave.getDays());

                    currentUser.setRemainingLeaves(currentUser.getRemainingLeaves() - leave.getDays());
                    session.setAttribute("employee", currentUser);

                    result.put("success", true);
                    result.put("message", "Leave applied successfully");
                } else {
                    result.put("success", false);
                    result.put("message", "Failed to apply for leave");
                }

                response.getWriter().write(objectMapper.writeValueAsString(result));
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("employee") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String pathInfo = request.getPathInfo();
        if (pathInfo != null && pathInfo.startsWith("/")) {
            try {
                int leaveId = Integer.parseInt(pathInfo.substring(1));
                boolean deleted = leaveDAO.deleteLeave(leaveId);

                Map<String, Object> result = new HashMap<>();
                result.put("success", deleted);
                result.put("message", deleted ? "Leave cancelled successfully" : "Failed to cancel leave");

                response.setContentType("application/json");
                response.getWriter().write(objectMapper.writeValueAsString(result));

            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        }
    }
}