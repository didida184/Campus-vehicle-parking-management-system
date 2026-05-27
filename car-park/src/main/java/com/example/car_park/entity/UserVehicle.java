package com.example.car_park.entity;

import java.time.LocalDateTime;

public class UserVehicle {
    private Long id;
    private Long userId;
    private String licensePlate;
    private Integer isPrimary;
    private Integer status;
    private LocalDateTime bindAt;
    private LocalDateTime unbindAt;

    public UserVehicle() {
    }

    public UserVehicle(Long id, Long userId, String licensePlate, Integer isPrimary, Integer status,
                       LocalDateTime bindAt, LocalDateTime unbindAt) {
        this.id = id;
        this.userId = userId;
        this.licensePlate = licensePlate;
        this.isPrimary = isPrimary;
        this.status = status;
        this.bindAt = bindAt;
        this.unbindAt = unbindAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public void setLicensePlate(String licensePlate) {
        this.licensePlate = licensePlate;
    }

    public Integer getIsPrimary() {
        return isPrimary;
    }

    public void setIsPrimary(Integer isPrimary) {
        this.isPrimary = isPrimary;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getBindAt() {
        return bindAt;
    }

    public void setBindAt(LocalDateTime bindAt) {
        this.bindAt = bindAt;
    }

    public LocalDateTime getUnbindAt() {
        return unbindAt;
    }

    public void setUnbindAt(LocalDateTime unbindAt) {
        this.unbindAt = unbindAt;
    }
}
