package com.example.studentmanagement.model;

public class Student {
    private String id;
    private String fullName;
    private String email;
    private String className;
    private String dateOfBirth;

    public Student(){

    }

    public Student(String id , String fullName, String email, String className, String dateOfBirth) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.className = className;
        this.dateOfBirth = dateOfBirth;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(String dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }
}
