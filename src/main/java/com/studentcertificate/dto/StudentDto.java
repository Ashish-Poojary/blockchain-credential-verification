package com.studentcertificate.dto;

import com.studentcertificate.entity.Student;

import java.util.Date;

/**
 * Public/API representation of a student without password or internal server file paths.
 */
public record StudentDto(
        String usn,
        String name,
        String mobile,
        String emailId,
        String generatedHash,
        Date registrationDate,
        String branch
) {
    public static StudentDto from(Student student) {
        return new StudentDto(
                student.getUsn(),
                student.getName(),
                student.getMobile(),
                student.getEmailId(),
                student.getGeneratedHash(),
                student.getRegistrationDate(),
                student.getBranch()
        );
    }
}
