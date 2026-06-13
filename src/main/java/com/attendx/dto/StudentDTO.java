package com.attendx.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Data Transfer Object for Student entity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentDTO {
    private Long id;
    private Long userId;
    private String enrollmentNumber;
    private String admissionNumber;
    private Integer admissionYear;
    private String fullName;
    private String email;
    private String username;
    private LocalDateTime createdAt;
}
