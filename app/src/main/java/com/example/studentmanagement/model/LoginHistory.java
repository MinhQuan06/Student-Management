package com.example.studentmanagement.model;

import com.google.firebase.Timestamp;

public class LoginHistory {
    private String id;
    private String userId;
    private Timestamp loginTime;

    public LoginHistory(){

    }

    public LoginHistory(String id, String userId, Timestamp loginTime) {
        this.id = id;
        this.userId = userId;
        this.loginTime = loginTime;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Timestamp getLoginTime() {
        return loginTime;
    }

    public void setLoginTime(Timestamp loginTime) {
        this.loginTime = loginTime;
    }
}
