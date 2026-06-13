package com.attendx.dto;

import com.attendx.entity.AttendanceRecord;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Data Transfer Object for AttendanceRecord entity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceRecordDTO {
    private Long id;
    private Long attendanceSessionId;
    private Long studentId;
    private Long subjectId;
    private Long teacherId;
    private String studentName;
    private String subjectName;
    private AttendanceRecord.AttendanceStatus status;
    private String notes;
    private LocalDateTime markedAt;
    private LocalDateTime updatedAt;
}
