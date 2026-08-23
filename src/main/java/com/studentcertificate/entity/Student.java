package com.studentcertificate.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import java.util.Date;

@Entity
@Table(name = "student")
public class Student {

    @Id
    @Column(name = "usn", nullable = false, unique = true)
    private String usn;

    private String name;
    private String mobile;
    @Column(name = "emailid")
    private String emailId;
    @Column(name = "pwd")
    private String password;
    @Column(name = "fpath")
    private String registeredFilePath;
    @Column(name = "generated_hash")
    private String generatedHash;
    @jakarta.persistence.Temporal(jakarta.persistence.TemporalType.TIMESTAMP)
    @Column(name = "registration_date")
    private Date registrationDate;
    private String branch;

    // Getters and Setters
    public String getUsn() { return usn; }
    public void setUsn(String usn) { this.usn = usn; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }

    public String getEmailId() { return emailId; }
    public void setEmailId(String emailId) { this.emailId = emailId; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRegisteredFilePath() { return registeredFilePath; }
    public void setRegisteredFilePath(String registeredFilePath) { this.registeredFilePath = registeredFilePath; }

    public String getGeneratedHash() { return generatedHash; }
    public void setGeneratedHash(String generatedHash) { this.generatedHash = generatedHash; }

    public Date getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(Date registrationDate) { this.registrationDate = registrationDate; }

    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }
}