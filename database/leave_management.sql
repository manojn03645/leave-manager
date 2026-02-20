-- Create database
CREATE DATABASE IF NOT EXISTS leave_management;
USE leave_management;

-- Employees table
CREATE TABLE employees (
                           id INT PRIMARY KEY AUTO_INCREMENT,
                           employee_id VARCHAR(20) UNIQUE NOT NULL,
                           name VARCHAR(100) NOT NULL,
                           email VARCHAR(100) UNIQUE NOT NULL,
                           password VARCHAR(255) NOT NULL,
                           department VARCHAR(50),
                           designation VARCHAR(50),
                           joining_date DATE,
                           total_leaves INT DEFAULT 20,
                           remaining_leaves INT DEFAULT 20,
                           role ENUM('EMPLOYEE', 'MANAGER', 'ADMIN') DEFAULT 'EMPLOYEE',
                           created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                           updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Leaves table
CREATE TABLE leaves (
                        id INT PRIMARY KEY AUTO_INCREMENT,
                        employee_id INT NOT NULL,
                        leave_type ENUM('CASUAL', 'SICK', 'EARNED', 'MATERNITY', 'PATERNITY') NOT NULL,
                        from_date DATE NOT NULL,
                        to_date DATE NOT NULL,
                        days INT NOT NULL,
                        reason TEXT NOT NULL,
                        status ENUM('PENDING', 'APPROVED', 'REJECTED') DEFAULT 'PENDING',
                        applied_on TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        approved_by INT,
                        approved_on TIMESTAMP NULL,
                        comments TEXT,
                        FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
                        FOREIGN KEY (approved_by) REFERENCES employees(id) ON DELETE SET NULL
);

-- Insert ONE admin user
-- Password: admin123 (you need to generate proper BCrypt hash)
INSERT INTO employees (employee_id, name, email, password, department, designation, role, total_leaves, remaining_leaves, joining_date)
VALUES ('ADMIN001', 'Administrator', 'admin@leavemanagement.com', '$2a$10$bUcQdP3LHY.yCna8wgDGI.S1J3IrjwBIMA0MHn2ZDd1941PefjzE6', 'Administration', 'System Administrator', 'ADMIN', 20, 20, CURDATE());

-- Create indexes for better performance
CREATE INDEX idx_employee_email ON employees(email);
CREATE INDEX idx_employee_role ON employees(role);
CREATE INDEX idx_leave_status ON leaves(status);
CREATE INDEX idx_leave_employee ON leaves(employee_id);
CREATE INDEX idx_leave_applied ON leaves(applied_on);

-- Display inserted admin user
SELECT 'Database setup complete!' as 'Message';
SELECT 'Admin user created with email: admin@leavemanagement.com' as 'Info';