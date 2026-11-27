package com.studentcertificate.repository;

import com.studentcertificate.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentRepository extends JpaRepository<Student, String> {

    Student findByUsn(String usn);

    boolean existsByUsn(String usn);

    boolean existsByMobile(String mobile);

    boolean existsByEmailIdIgnoreCase(String emailId);

    @Query("SELECT s.usn FROM Student s ORDER BY s.usn")
    List<String> findAllUsns();
}
