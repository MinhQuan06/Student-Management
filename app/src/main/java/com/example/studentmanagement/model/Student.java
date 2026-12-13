package com.example.studentmanagement.model;

public class Student {
    private String id;
    private String studentCode;
    private String fullName;
    private String email;
    private String phone;
    private String className;
    private String major;
    private String dateOfBirth;
    private double gpa;

    public Student() {
    }

    public Student(String id, String fullName, String email, String className, String dateOfBirth) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.className = className;
        this.dateOfBirth = dateOfBirth;
    }

    public Student(String id, String studentCode, String fullName, String email, String phone,
                   String className, String major, String dateOfBirth, double gpa) {
        this.id = id;
        this.studentCode = studentCode;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.className = className;
        this.major = major;
        this.dateOfBirth = dateOfBirth;
        this.gpa = gpa;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getStudentCode() {
        return studentCode;
    }

    public void setStudentCode(String studentCode) {
        this.studentCode = studentCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getMajor() {
        return major;
    }

    public void setMajor(String major) {
        this.major = major;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(String dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public double getGpa() {
        return gpa;
    }

    public void setGpa(double gpa) {
        this.gpa = gpa;
    }
}
