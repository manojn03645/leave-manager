// Define API base URL (relative path — works regardless of deployment context)
const API_BASE_URL = 'api';

// Check authentication on page load
document.addEventListener('DOMContentLoaded', function() {
    const path = window.location.pathname;
    const currentPage = path.split('/').pop();

    // Public pages that don't require authentication
    const publicPages = ['index.html', 'login.html', 'register.html'];

    if (publicPages.includes(currentPage)) {
        if (currentPage === 'login.html' || currentPage === 'register.html') {
            checkSession();
        }
        return;
    }

    // Check authentication for protected pages
    checkAuthentication();
});

// Check if user is authenticated
function checkAuthentication() {
    fetch(API_BASE_URL + '/auth/session')
        .then(response => response.json())
        .then(data => {
            if (!data.authenticated) {
                window.location.href = 'login.html';
            } else {
                updateUserInfo(data.employee);
                loadPageData();
            }
        })
        .catch(error => {
            console.error('Error checking session:', error);
            window.location.href = 'login.html';
        });
}

// Check session on login/register pages
function checkSession() {
    fetch(API_BASE_URL + '/auth/session')
        .then(response => response.json())
        .then(data => {
            if (data.authenticated) {
                redirectBasedOnRole(data.employee);
            }
        })
        .catch(error => console.error('Error checking session:', error));
}

// Redirect based on user role
function redirectBasedOnRole(employee) {
    if (employee.role === 'ADMIN') {
        window.location.href = 'admin-dashboard.html';
    } else {
        window.location.href = 'dashboard.html';
    }
}

// Load page data based on current page
// NOTE: admin-dashboard.html must be checked BEFORE dashboard.html to avoid false match
function loadPageData() {
    const path = window.location.pathname;

    if (path.includes('admin-dashboard.html')) {
        loadAdminDashboard();
    } else if (path.includes('admin-employees.html')) {
        loadAllEmployees();
    } else if (path.includes('admin-leaves.html')) {
        loadAllLeaves();
    } else if (path.includes('dashboard.html')) {
        loadDashboardData();
    } else if (path.includes('leave-status.html')) {
        loadLeaveStatus();
    } else if (path.includes('apply-leave.html')) {
        loadLeaveBalance();
    }
}

// Update user info in navbar
function updateUserInfo(employee) {
    const userDisplay = document.getElementById('userDisplay');
    if (userDisplay) {
        userDisplay.textContent = employee.name + ' (' + employee.employeeId + ')';
    }

    const userName = document.getElementById('userName');
    if (userName) userName.textContent = employee.name;

    const userRole = document.getElementById('userRole');
    if (userRole) userRole.textContent = employee.role;

    const userDept = document.getElementById('userDept');
    if (userDept) userDept.textContent = employee.department;

    const userEmpId = document.getElementById('userEmpId');
    if (userEmpId) userEmpId.textContent = employee.employeeId;
}

// Login form handler
if (document.getElementById('loginForm')) {
    document.getElementById('loginForm').addEventListener('submit', function(e) {
        e.preventDefault();

        const email = document.getElementById('email').value;
        const password = document.getElementById('password').value;

        fetch(API_BASE_URL + '/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, password })
        })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    showMessage('Login successful! Redirecting...', 'success');
                    setTimeout(() => redirectBasedOnRole(data.employee), 1500);
                } else {
                    showMessage(data.message, 'error');
                }
            })
            .catch(error => {
                showMessage('Error connecting to server', 'error');
                console.error('Login error:', error);
            });
    });
}

// Register form handler
if (document.getElementById('registerForm')) {
    document.getElementById('registerForm').addEventListener('submit', function(e) {
        e.preventDefault();

        const employee = {
            name: document.getElementById('regName').value,
            email: document.getElementById('regEmail').value,
            password: document.getElementById('regPassword').value,
            department: document.getElementById('regDepartment').value,
            designation: document.getElementById('regDesignation').value,
            joiningDate: document.getElementById('regJoiningDate').value
        };

        fetch(API_BASE_URL + '/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(employee)
        })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    showMessage('Registration successful! Please login.', 'success', 'registerMessage');
                    setTimeout(() => {
                        window.location.href = 'login.html';
                    }, 2000);
                } else {
                    showMessage(data.message, 'error', 'registerMessage');
                }
            })
            .catch(error => {
                showMessage('Error connecting to server', 'error', 'registerMessage');
                console.error('Registration error:', error);
            });
    });
}

// Load dashboard data
function loadDashboardData() {
    fetch(API_BASE_URL + '/leaves/statistics')
        .then(response => response.json())
        .then(data => {
            document.getElementById('totalLeaves').textContent = data.totalLeaves || 20;
            document.getElementById('remainingLeaves').textContent = data.remainingLeaves || 20;
            document.getElementById('approvedLeaves').textContent = (data.statistics && data.statistics.approved) || 0;
            document.getElementById('pendingLeaves').textContent = (data.statistics && data.statistics.pending) || 0;
        })
        .catch(error => console.error('Error loading statistics:', error));

    fetch(API_BASE_URL + '/leaves/my-leaves')
        .then(response => response.json())
        .then(leaves => {
            const tbody = document.getElementById('recentLeavesTable');
            if (!tbody) return;

            if (!leaves || leaves.length === 0) {
                tbody.innerHTML = '<tr><td colspan="6" class="text-center">No leave applications found</td></tr>';
                return;
            }

            const recentLeaves = leaves.slice(0, 5);
            tbody.innerHTML = recentLeaves.map(leave => `
                <tr>
                    <td>${leave.leaveType}</td>
                    <td>${formatDate(leave.fromDate)}</td>
                    <td>${formatDate(leave.toDate)}</td>
                    <td>${leave.days}</td>
                    <td><span class="status-badge status-${leave.status.toLowerCase()}">${leave.status}</span></td>
                    <td>${formatDate(leave.appliedOn)}</td>
                </tr>
            `).join('');
        })
        .catch(error => console.error('Error loading leaves:', error));
}

// Load leave status page
function loadLeaveStatus() {
    fetch(API_BASE_URL + '/leaves/my-leaves')
        .then(response => response.json())
        .then(leaves => {
            window.allLeaves = leaves;
            displayLeaves(leaves);
        })
        .catch(error => console.error('Error loading leaves:', error));
}

// Display leaves in table
function displayLeaves(leaves) {
    const tbody = document.getElementById('leaveTableBody');
    if (!tbody) return;

    if (!leaves || leaves.length === 0) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center">No leave applications found</td></tr>';
        return;
    }

    tbody.innerHTML = leaves.map(leave => `
        <tr>
            <td>${leave.leaveType}</td>
            <td>${formatDate(leave.fromDate)}</td>
            <td>${formatDate(leave.toDate)}</td>
            <td>${leave.days}</td>
            <td>${leave.reason}</td>
            <td><span class="status-badge status-${leave.status.toLowerCase()}">${leave.status}</span></td>
            <td>${formatDate(leave.appliedOn)}</td>
            <td>${leave.comments || '-'}</td>
            <td>
                ${leave.status === 'PENDING' ?
        `<button onclick="cancelLeave(${leave.id})" class="btn-danger btn-sm">Cancel</button>` :
        '-'}
            </td>
        </tr>
    `).join('');
}

// Filter leaves on status page
function filterLeaves(status, event) {
    const btns = document.querySelectorAll('.filter-btn');
    btns.forEach(btn => btn.classList.remove('active'));
    if (event && event.target) {
        event.target.classList.add('active');
    }

    if (!window.allLeaves) return;

    if (status === 'all') {
        displayLeaves(window.allLeaves);
    } else {
        const filtered = window.allLeaves.filter(leave => leave.status === status);
        displayLeaves(filtered);
    }
}

// Cancel leave
function cancelLeave(leaveId) {
    if (!confirm('Are you sure you want to cancel this leave request?')) return;

    fetch(API_BASE_URL + '/leaves/' + leaveId, {
        method: 'DELETE'
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                alert(data.message);
                loadLeaveStatus();
            } else {
                alert(data.message);
            }
        })
        .catch(error => {
            alert('Error cancelling leave');
            console.error(error);
        });
}

// Apply leave form handler
if (document.getElementById('leaveForm')) {
    document.getElementById('leaveForm').addEventListener('submit', function(e) {
        e.preventDefault();

        const leave = {
            leaveType: document.getElementById('leaveType').value,
            fromDate: document.getElementById('fromDate').value,
            toDate: document.getElementById('toDate').value,
            days: parseInt(document.getElementById('daysCount').textContent),
            reason: document.getElementById('reason').value
        };

        if (leave.days <= 0) {
            showMessage('Please select valid dates', 'error');
            return;
        }

        fetch(API_BASE_URL + '/leaves/apply', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(leave)
        })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    showMessage(data.message, 'success');
                    setTimeout(() => {
                        window.location.href = 'leave-status.html';
                    }, 1500);
                } else {
                    showMessage(data.message, 'error');
                }
            })
            .catch(error => {
                showMessage('Error applying for leave', 'error');
                console.error('Apply leave error:', error);
            });
    });

    document.getElementById('fromDate').addEventListener('change', calculateDays);
    document.getElementById('toDate').addEventListener('change', calculateDays);
}

// Calculate days between dates
function calculateDays() {
    const fromDate = new Date(document.getElementById('fromDate').value);
    const toDate = new Date(document.getElementById('toDate').value);
    const daysCount = document.getElementById('daysCount');

    if (fromDate && toDate && fromDate <= toDate) {
        const diffTime = Math.abs(toDate - fromDate);
        const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24)) + 1;
        daysCount.textContent = diffDays;
    } else {
        daysCount.textContent = '0';
    }
}

// Load leave balance
function loadLeaveBalance() {
    fetch(API_BASE_URL + '/leaves/statistics')
        .then(response => response.json())
        .then(data => {
            const remainingElement = document.getElementById('remainingLeaves');
            if (remainingElement) {
                remainingElement.textContent = data.remainingLeaves || 20;
            }
        })
        .catch(error => console.error('Error loading leave balance:', error));
}

// Load admin dashboard
function loadAdminDashboard() {
    fetch(API_BASE_URL + '/admin/statistics')
        .then(response => response.json())
        .then(data => {
            document.getElementById('totalEmployees').textContent = data.totalEmployees || 0;
            document.getElementById('totalLeaves').textContent = data.totalLeaves || 0;
            document.getElementById('pendingLeaves').textContent = data.pendingLeaves || 0;
            document.getElementById('approvedLeaves').textContent = data.approvedLeaves || 0;
        })
        .catch(error => console.error('Error loading statistics:', error));
}

// Load all employees for admin
function loadAllEmployees() {
    fetch(API_BASE_URL + '/admin/employees')
        .then(response => response.json())
        .then(employees => {
            window.allEmployees = employees;
            displayEmployees(employees);
        })
        .catch(error => console.error('Error loading employees:', error));
}

// Display employees in table
function displayEmployees(employees) {
    const tbody = document.getElementById('employeesTableBody');
    if (!tbody) return;

    if (!employees || employees.length === 0) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center">No employees found</td></tr>';
        return;
    }

    tbody.innerHTML = employees.map(emp => `
        <tr>
            <td>${emp.employeeId}</td>
            <td>${emp.name}</td>
            <td>${emp.email}</td>
            <td>${emp.department || '-'}</td>
            <td>${emp.designation || '-'}</td>
            <td><span class="role-badge role-${emp.role.toLowerCase()}">${emp.role}</span></td>
            <td>${emp.totalLeaves}</td>
            <td>${emp.remainingLeaves}</td>
            <td>
                <div class="action-btns">
                    <button onclick="editEmployee(${emp.id})" class="btn-warning btn-sm">Edit</button>
                    <button onclick="deleteEmployee(${emp.id})" class="btn-danger btn-sm">Delete</button>
                </div>
            </td>
        </tr>
    `).join('');
}

// Search employees
function searchEmployees() {
    if (!window.allEmployees) return;

    const searchTerm = document.getElementById('searchEmployee').value.toLowerCase();
    const filterRole = document.getElementById('filterRole').value;

    let filtered = window.allEmployees.filter(emp =>
        emp.name.toLowerCase().includes(searchTerm) ||
        emp.email.toLowerCase().includes(searchTerm) ||
        (emp.department && emp.department.toLowerCase().includes(searchTerm))
    );

    if (filterRole) {
        filtered = filtered.filter(emp => emp.role === filterRole);
    }

    displayEmployees(filtered);
}

// Filter employees
function filterEmployees() {
    searchEmployees();
}

// Edit employee
function editEmployee(id) {
    const employee = window.allEmployees.find(emp => emp.id === id);
    if (!employee) return;

    document.getElementById('editEmployeeId').value = employee.id;
    document.getElementById('editName').value = employee.name;
    document.getElementById('editEmail').value = employee.email;
    document.getElementById('editDepartment').value = employee.department || '';
    document.getElementById('editDesignation').value = employee.designation || '';
    document.getElementById('editRole').value = employee.role;
    document.getElementById('editTotalLeaves').value = employee.totalLeaves;
    document.getElementById('editRemainingLeaves').value = employee.remainingLeaves;

    document.getElementById('editEmployeeModal').style.display = 'block';
}

// Close edit modal
function closeEditModal() {
    document.getElementById('editEmployeeModal').style.display = 'none';
}

// Edit form handler
if (document.getElementById('editEmployeeForm')) {
    document.getElementById('editEmployeeForm').addEventListener('submit', function(e) {
        e.preventDefault();

        const employee = {
            id: parseInt(document.getElementById('editEmployeeId').value),
            name: document.getElementById('editName').value,
            email: document.getElementById('editEmail').value,
            department: document.getElementById('editDepartment').value,
            designation: document.getElementById('editDesignation').value,
            role: document.getElementById('editRole').value,
            totalLeaves: parseInt(document.getElementById('editTotalLeaves').value),
            remainingLeaves: parseInt(document.getElementById('editRemainingLeaves').value)
        };

        fetch(API_BASE_URL + '/admin/employees/' + employee.id, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(employee)
        })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    alert('Employee updated successfully');
                    closeEditModal();
                    loadAllEmployees();
                } else {
                    alert('Error: ' + data.message);
                }
            })
            .catch(error => {
                alert('Error updating employee');
                console.error(error);
            });
    });
}

// Delete employee
function deleteEmployee(id) {
    if (!confirm('Are you sure you want to delete this employee?')) return;

    fetch(API_BASE_URL + '/admin/employees/' + id, {
        method: 'DELETE'
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                alert('Employee deleted successfully');
                loadAllEmployees();
            } else {
                alert('Error: ' + data.message);
            }
        })
        .catch(error => {
            alert('Error deleting employee');
            console.error(error);
        });
}

// Load all leaves for admin
function loadAllLeaves() {
    fetch(API_BASE_URL + '/admin/leaves')
        .then(response => response.json())
        .then(leaves => {
            window.allLeaves = leaves;
            displayAdminLeaves(leaves);
        })
        .catch(error => console.error('Error loading leaves:', error));
}

// Display leaves for admin
function displayAdminLeaves(leaves) {
    const tbody = document.getElementById('adminLeavesTableBody');
    if (!tbody) return;

    if (!leaves || leaves.length === 0) {
        tbody.innerHTML = '<tr><td colspan="9" class="text-center">No leave requests found</td></tr>';
        return;
    }

    tbody.innerHTML = leaves.map(leave => `
        <tr>
            <td>${leave.employeeName}</td>
            <td>${leave.leaveType}</td>
            <td>${formatDate(leave.fromDate)}</td>
            <td>${formatDate(leave.toDate)}</td>
            <td>${leave.days}</td>
            <td>${leave.reason ? leave.reason.substring(0, 30) + (leave.reason.length > 30 ? '...' : '') : '-'}</td>
            <td><span class="status-badge status-${leave.status.toLowerCase()}">${leave.status}</span></td>
            <td>${formatDate(leave.appliedOn)}</td>
            <td>
                ${leave.status === 'PENDING' ?
        `<div class="action-btns">
                        <button onclick="openLeaveModal(${leave.id}, 'APPROVE')" class="btn-success btn-sm">Approve</button>
                        <button onclick="openLeaveModal(${leave.id}, 'REJECT')" class="btn-danger btn-sm">Reject</button>
                    </div>` :
        `<button onclick="viewLeaveDetails(${leave.id})" class="btn-secondary btn-sm">View</button>`
    }
            </td>
        </tr>
    `).join('');
}

// Filter admin leaves
function filterAdminLeaves(status, event) {
    const btns = document.querySelectorAll('.filter-btn');
    btns.forEach(btn => btn.classList.remove('active'));
    if (event && event.target) {
        event.target.classList.add('active');
    }

    if (!window.allLeaves) return;

    if (status === 'all') {
        displayAdminLeaves(window.allLeaves);
    } else {
        const filtered = window.allLeaves.filter(leave => leave.status === status);
        displayAdminLeaves(filtered);
    }
}

// Search leaves
function searchLeaves() {
    if (!window.allLeaves) return;

    const searchTerm = document.getElementById('searchLeave').value.toLowerCase();
    const filtered = window.allLeaves.filter(leave =>
        leave.employeeName && leave.employeeName.toLowerCase().includes(searchTerm)
    );
    displayAdminLeaves(filtered);
}

// Open leave action modal
function openLeaveModal(leaveId, action) {
    const leave = window.allLeaves.find(l => l.id === leaveId);
    if (!leave) return;

    document.getElementById('actionLeaveId').value = leaveId;
    document.getElementById('actionType').value = action;
    document.getElementById('modalTitle').textContent = action === 'APPROVE' ? 'Approve Leave Request' : 'Reject Leave Request';
    document.getElementById('actionButton').textContent = action === 'APPROVE' ? 'Approve' : 'Reject';
    document.getElementById('actionButton').className = action === 'APPROVE' ? 'btn-success' : 'btn-danger';

    document.getElementById('leaveDetails').innerHTML = `
        <p><strong>Employee:</strong> ${leave.employeeName}</p>
        <p><strong>Type:</strong> ${leave.leaveType}</p>
        <p><strong>From:</strong> ${formatDate(leave.fromDate)}</p>
        <p><strong>To:</strong> ${formatDate(leave.toDate)}</p>
        <p><strong>Days:</strong> ${leave.days}</p>
        <p><strong>Reason:</strong> ${leave.reason}</p>
    `;

    document.getElementById('leaveActionModal').style.display = 'block';
}

// Close leave modal
function closeLeaveModal() {
    document.getElementById('leaveActionModal').style.display = 'none';
    document.getElementById('comments').value = '';
}

// View leave details
function viewLeaveDetails(id) {
    const leave = window.allLeaves.find(l => l.id === id);
    if (!leave) return;

    alert('Leave Details:\n' +
        'Employee: ' + leave.employeeName + '\n' +
        'Type: ' + leave.leaveType + '\n' +
        'From: ' + formatDate(leave.fromDate) + '\n' +
        'To: ' + formatDate(leave.toDate) + '\n' +
        'Days: ' + leave.days + '\n' +
        'Reason: ' + leave.reason + '\n' +
        'Status: ' + leave.status + '\n' +
        'Applied: ' + formatDate(leave.appliedOn) + '\n' +
        'Comments: ' + (leave.comments || 'No comments'));
}

// Leave action form handler
if (document.getElementById('leaveActionForm')) {
    document.getElementById('leaveActionForm').addEventListener('submit', function(e) {
        e.preventDefault();

        const leaveId = document.getElementById('actionLeaveId').value;
        const action = document.getElementById('actionType').value;
        const comments = document.getElementById('comments').value;

        fetch(API_BASE_URL + '/admin/leaves/' + leaveId + '/' + action.toLowerCase(), {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ comments })
        })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    alert('Leave ' + action.toLowerCase() + 'd successfully');
                    closeLeaveModal();
                    loadAllLeaves();
                } else {
                    alert('Error: ' + data.message);
                }
            })
            .catch(error => {
                alert('Error processing leave');
                console.error(error);
            });
    });
}

// Logout function
function logout() {
    fetch(API_BASE_URL + '/auth/logout', {
        method: 'POST'
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                window.location.href = 'login.html';
            }
        })
        .catch(error => {
            console.error('Logout error:', error);
            window.location.href = 'login.html';
        });
}

// Show message
function showMessage(message, type, elementId) {
    elementId = elementId || 'message';
    const messageEl = document.getElementById(elementId);
    if (messageEl) {
        messageEl.textContent = message;
        messageEl.className = 'message ' + type;
    }
}

// Format date
function formatDate(dateString) {
    if (!dateString) return '-';
    try {
        const date = new Date(dateString);
        return date.toLocaleDateString('en-US', {
            year: 'numeric',
            month: 'short',
            day: 'numeric'
        });
    } catch (e) {
        return dateString;
    }
}
