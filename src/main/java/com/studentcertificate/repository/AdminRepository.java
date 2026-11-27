package com.studentcertificate.repository;

import com.studentcertificate.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminRepository extends JpaRepository<Admin, String> {

    Admin findByEmailIdIgnoreCase(String emailId);
}
