package com.leavemanagement.model;

import java.util.Date;

public class Leave {
    private int id;
    private int employeeId;
    private String employeeName;
    private String leaveType;
    private Date fromDate;
    private Date toDate;
    private int days;
    private String reason;
    private String status;
    private Date appliedOn;
    private Integer approvedBy;
    private String approverName;
    private Date approvedOn;
    private String comments;

    public Leave() {}

    public Leave(int employeeId, String leaveType, Date fromDate, Date toDate,
                 int days, String reason) {
        this.employeeId = employeeId;
        this.leaveType = leaveType;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.days = days;
        this.reason = reason;
        this.status = "PENDING";
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public String getLeaveType() { return leaveType; }
    public void setLeaveType(String leaveType) { this.leaveType = leaveType; }

    public Date getFromDate() { return fromDate; }
    public void setFromDate(Date fromDate) { this.fromDate = fromDate; }

    public Date getToDate() { return toDate; }
    public void setToDate(Date toDate) { this.toDate = toDate; }

    public int getDays() { return days; }
    public void setDays(int days) { this.days = days; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Date getAppliedOn() { return appliedOn; }
    public void setAppliedOn(Date appliedOn) { this.appliedOn = appliedOn; }

    public Integer getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Integer approvedBy) { this.approvedBy = approvedBy; }

    public String getApproverName() { return approverName; }
    public void setApproverName(String approverName) { this.approverName = approverName; }

    public Date getApprovedOn() { return approvedOn; }
    public void setApprovedOn(Date approvedOn) { this.approvedOn = approvedOn; }

    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
}