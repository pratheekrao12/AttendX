package com.attendx.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for Attendance Percentage Summary.
 * Used for calculating and displaying attendance analytics.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttendancePercentageDTO {
    private Long studentId;
    private Long subjectId;
    private String studentName;
    private String enrollmentNumber;
    private String subjectName;
    private Long presentCount;
    private Long totalCount;
    private Double attendancePercentage;
    private Boolean isShortage; // true if percentage < 75%
    private String status; // "At Risk", "Good Standing", "Excellent"

    public AttendancePercentageDTO(Long studentId, Long subjectId, String studentName, 
                                    String subjectName, Long presentCount, Long totalCount) {
        this.studentId = studentId;
        this.subjectId = subjectId;
        this.studentName = studentName;
        this.subjectName = subjectName;
        this.presentCount = presentCount;
        this.totalCount = totalCount;
        
        // Calculate percentage
        if (totalCount != null && totalCount > 0) {
            this.attendancePercentage = (double) presentCount / totalCount * 100;
        } else {
            this.attendancePercentage = 0.0;
        }
        
        // Determine shortage and status
        this.isShortage = this.attendancePercentage < 75.0;
        if (this.attendancePercentage >= 90) {
            this.status = "Excellent";
        } else if (this.attendancePercentage >= 75) {
            this.status = "Good Standing";
        } else {
            this.status = "At Risk";
        }
    }

    public String getFormattedPercentage() {
        return String.format("%.1f%%", this.attendancePercentage);
    }
}
