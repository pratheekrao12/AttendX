package com.attendx.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data Transfer Object for Teacher entity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TeacherDTO {
    private Long id;
    private Long userId;
    private String employeeId;
    private String department;
    private String fullName;
    private String email;
    private String username;
    private List<Long> subjectIds;
    private LocalDateTime createdAt;
}
