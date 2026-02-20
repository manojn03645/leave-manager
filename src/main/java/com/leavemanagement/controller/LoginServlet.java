package com.leavemanagement.controller;

import com.leavemanagement.dao.EmployeeDAO;
import com.leavemanagement.model.Employee;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@WebServlet("/api/auth/*")
public class LoginServlet extends HttpServlet {
    private EmployeeDAO employeeDAO = new EmployeeDAO();
    private ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String pathInfo = request.getPathInfo();
        response.setContentType("application/json");

        if (pathInfo == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        switch (pathInfo) {
            case "/login":
                handleLogin(request, response);
                break;
            case "/register":
                handleRegister(request, response);
                break;
            case "/logout":
                handleLogout(request, response);
                break;
            default:
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void handleLogin(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        Map<String, String> credentials = objectMapper.readValue(request.getReader(), Map.class);
        String email = credentials.get("email");
        String password = credentials.get("password");

        Employee employee = employeeDAO.loginEmployee(email, password);
        Map<String, Object> result = new HashMap<>();

        if (employee != null) {
            HttpSession session = request.getSession();
            session.setAttribute("employee", employee);
            session.setMaxInactiveInterval(30 * 60);

            result.put("success", true);
            result.put("message", "Login successful");
            result.put("employee", employee);
        } else {
            result.put("success", false);
            result.put("message", "Invalid email or password");
        }

        response.getWriter().write(objectMapper.writeValueAsString(result));
    }

    private void handleRegister(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        Employee employee = objectMapper.readValue(request.getReader(), Employee.class);
        boolean registered = employeeDAO.registerEmployee(employee);

        Map<String, Object> result = new HashMap<>();
        result.put("success", registered);
        result.put("message", registered ? "Registration successful" : "Registration failed");

        response.getWriter().write(objectMapper.writeValueAsString(result));
    }

    private void handleLogout(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "Logout successful");

        response.getWriter().write(objectMapper.writeValueAsString(result));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String pathInfo = request.getPathInfo();
        response.setContentType("application/json");

        if ("/session".equals(pathInfo)) {
            HttpSession session = request.getSession(false);
            Map<String, Object> result = new HashMap<>();

            if (session != null && session.getAttribute("employee") != null) {
                result.put("authenticated", true);
                result.put("employee", session.getAttribute("employee"));
            } else {
                result.put("authenticated", false);
            }

            response.getWriter().write(objectMapper.writeValueAsString(result));
        }
    }
}