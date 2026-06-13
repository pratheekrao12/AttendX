package com.attendx.repository;

import com.attendx.entity.AttendanceRecord;
import com.attendx.entity.AttendanceSession;
import com.attendx.entity.Student;
import com.attendx.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {
    Optional<AttendanceRecord> findByAttendanceSessionAndStudent(AttendanceSession session, Student student);
    
    List<AttendanceRecord> findByStudent(Student student);
    
    List<AttendanceRecord> findBySubject(Subject subject);
    
    List<AttendanceRecord> findByAttendanceSession(AttendanceSession session);
    
    /**
     * Find all attendance records for a specific student in a specific subject.
     */
    @Query("SELECT ar FROM AttendanceRecord ar WHERE ar.student = :student AND ar.subject = :subject ORDER BY ar.markedAt DESC")
    List<AttendanceRecord> findByStudentAndSubject(@Param("student") Student student, @Param("subject") Subject subject);
    
    /**
     * Find attendance records for a student within a date range.
     */
    @Query("SELECT ar FROM AttendanceRecord ar WHERE ar.student = :student AND DATE(ar.markedAt) BETWEEN :startDate AND :endDate ORDER BY ar.markedAt DESC")
    List<AttendanceRecord> findByStudentAndDateRange(@Param("student") Student student, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
    
    /**
     * Count present records for a student in a subject.
     */
    @Query("SELECT COUNT(ar) FROM AttendanceRecord ar WHERE ar.student = :student AND ar.subject = :subject AND ar.status = 'PRESENT'")
    long countPresentByStudentAndSubject(@Param("student") Student student, @Param("subject") Subject subject);
    
    /**
     * Count total records for a student in a subject (excluding EXCUSED if needed for analytics).
     */
    @Query("SELECT COUNT(ar) FROM AttendanceRecord ar WHERE ar.student = :student AND ar.subject = :subject")
    long countTotalByStudentAndSubject(@Param("student") Student student, @Param("subject") Subject subject);

    long countByStatus(AttendanceRecord.AttendanceStatus status);
}
