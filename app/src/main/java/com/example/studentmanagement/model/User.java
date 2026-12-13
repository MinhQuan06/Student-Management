package com.example.studentmanagement.model;

public class User {
    private String id;
    private String userID;
    private String name;
    private String email;
    private String phone;
    private int age;
    private String status;
    private String role;
    private String avatarBase64;

    public User() {
    }

    public User(String id, String name, String phone, int age, String status) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.age = age;
        this.status = status;
    }

    public User(String id, String userID, String name, String email, String phone, int age, String status, String role) {
        this.id = id;
        this.userID = userID;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.age = age;
        this.status = status;
        this.role = role;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserID() {
        return userID;
    }

    public void setUserID(String userID) {
        this.userID = userID;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getAvatarBase64() {
        return avatarBase64;
    }

    public void setAvatarBase64(String avatarBase64) {
        this.avatarBase64 = avatarBase64;
    }
}
