package com.attendx.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Data Transfer Object for AttendanceSession entity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSessionDTO {
    private Long id;
    private Long subjectId;
    private Long teacherId;
    private String subjectName;
    private String teacherName;
    private LocalDate sessionDate;
    private String remarks;
    private List<AttendanceRecordDTO> attendanceRecords;
    private LocalDateTime createdAt;

    public int getTotalStudents() {
        return attendanceRecords != null ? attendanceRecords.size() : 0;
    }

    public long getPresentCount() {
        if (attendanceRecords == null) return 0;
        return attendanceRecords.stream()
                .filter(r -> r.getStatus() != null && r.getStatus().name().equals("PRESENT"))
                .count();
    }

    public long getAbsentCount() {
        if (attendanceRecords == null) return 0;
        return attendanceRecords.stream()
                .filter(r -> r.getStatus() != null && r.getStatus().name().equals("ABSENT"))
                .count();
    }

    public long getLateCount() {
        if (attendanceRecords == null) return 0;
        return attendanceRecords.stream()
                .filter(r -> r.getStatus() != null && r.getStatus().name().equals("LATE"))
                .count();
    }
}
