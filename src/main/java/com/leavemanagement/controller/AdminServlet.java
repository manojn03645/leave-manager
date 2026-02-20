package com.leavemanagement.controller;

import com.leavemanagement.dao.AdminDAO;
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

@WebServlet("/api/admin/*")
public class AdminServlet extends HttpServlet {
    private AdminDAO adminDAO = new AdminDAO();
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
        if (!"ADMIN".equals(currentUser.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        response.setContentType("application/json");
        String pathInfo = request.getPathInfo();

        try {
            if (pathInfo == null || pathInfo.equals("/")) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            switch (pathInfo) {
                case "/statistics":
                    getStatistics(response);
                    break;
                case "/employees":
                    String limitParam = request.getParameter("limit");
                    Integer limit = limitParam != null ? Integer.parseInt(limitParam) : null;
                    List<Employee> employees = adminDAO.getAllEmployees(limit);
                    response.getWriter().write(objectMapper.writeValueAsString(employees));
                    break;
                case "/leaves":
                    limitParam = request.getParameter("limit");
                    limit = limitParam != null ? Integer.parseInt(limitParam) : null;
                    List<Leave> leaves = adminDAO.getAllLeaves(limit);
                    response.getWriter().write(objectMapper.writeValueAsString(leaves));
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    break;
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
        if (!"ADMIN".equals(currentUser.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        response.setContentType("application/json");
        String pathInfo = request.getPathInfo();

        try {
            if (pathInfo == null || pathInfo.equals("/")) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            if (pathInfo.startsWith("/leaves/")) {
                String[] parts = pathInfo.split("/");
                if (parts.length == 4) {
                    int leaveId = Integer.parseInt(parts[2]);
                    String action = parts[3];

                    Map<String, String> requestBody = objectMapper.readValue(request.getReader(), Map.class);
                    String comments = requestBody.get("comments");

                    String status = action.equalsIgnoreCase("approve") ? "APPROVED" : "REJECTED";
                    boolean updated = adminDAO.updateLeaveStatus(leaveId, status, currentUser.getId(), comments);

                    Map<String, Object> result = new HashMap<>();
                    result.put("success", updated);
                    result.put("message", updated ? "Leave " + status.toLowerCase() + "d successfully" : "Failed to update leave");

                    response.getWriter().write(objectMapper.writeValueAsString(result));
                } else {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                }
            } else {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("employee") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        Employee currentUser = (Employee) session.getAttribute("employee");
        if (!"ADMIN".equals(currentUser.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        response.setContentType("application/json");
        String pathInfo = request.getPathInfo();

        try {
            if (pathInfo == null || pathInfo.equals("/")) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            if (pathInfo.startsWith("/employees/")) {
                int id = Integer.parseInt(pathInfo.substring(11));
                Employee employee = objectMapper.readValue(request.getReader(), Employee.class);
                employee.setId(id);

                boolean updated = adminDAO.updateEmployee(employee);

                Map<String, Object> result = new HashMap<>();
                result.put("success", updated);
                result.put("message", updated ? "Employee updated successfully" : "Failed to update employee");

                response.getWriter().write(objectMapper.writeValueAsString(result));
            } else {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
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

        Employee currentUser = (Employee) session.getAttribute("employee");
        if (!"ADMIN".equals(currentUser.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        response.setContentType("application/json");
        String pathInfo = request.getPathInfo();

        try {
            if (pathInfo == null || pathInfo.equals("/")) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            if (pathInfo.startsWith("/employees/")) {
                int id = Integer.parseInt(pathInfo.substring(11));

                if (id == currentUser.getId()) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", false);
                    result.put("message", "You cannot delete your own account");
                    response.getWriter().write(objectMapper.writeValueAsString(result));
                    return;
                }

                boolean deleted = adminDAO.deleteEmployee(id);

                Map<String, Object> result = new HashMap<>();
                result.put("success", deleted);
                result.put("message", deleted ? "Employee deleted successfully" : "Failed to delete employee");

                response.getWriter().write(objectMapper.writeValueAsString(result));
            } else {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private void getStatistics(HttpServletResponse response) throws IOException {
        Map<String, Integer> stats = adminDAO.getDashboardStatistics();
        response.getWriter().write(objectMapper.writeValueAsString(stats));
    }
}