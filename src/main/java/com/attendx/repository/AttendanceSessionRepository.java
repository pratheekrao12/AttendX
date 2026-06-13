package com.attendx.repository;

import com.attendx.entity.AttendanceSession;
import com.attendx.entity.Subject;
import com.attendx.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {
    Optional<AttendanceSession> findBySubjectAndSessionDateAndTeacher(Subject subject, LocalDate date, Teacher teacher);
    List<AttendanceSession> findBySubject(Subject subject);
    List<AttendanceSession> findByTeacher(Teacher teacher);
    List<AttendanceSession> findBySessionDate(LocalDate date);
    List<AttendanceSession> findBySubjectAndSessionDateBetween(Subject subject, LocalDate startDate, LocalDate endDate);
}
