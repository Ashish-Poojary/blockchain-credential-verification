package com.studentcertificate.repository;

import com.studentcertificate.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StudentRepository extends JpaRepository<Student, String> {

    Student findByUsn(String usn);

    boolean existsByUsn(String usn);

    boolean existsByMobile(String mobile);

    boolean existsByEmailIdIgnoreCase(String emailId);
}