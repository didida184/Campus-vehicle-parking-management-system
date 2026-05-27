package com.example.car_park.entity;

import lombok.Data;
import org.apache.ibatis.annotations.Mapper;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Timestamp;
@Data
public class parking_spots {
    private long id;
    private BigDecimal lng;//经度
    private BigDecimal lat;//纬度
    private Short status;//0:空闲 1:占用 2:禁用
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private String number;

    public parking_spots() {
        this.createdAt = new Timestamp(System.currentTimeMillis());
        this.updatedAt = new Timestamp(System.currentTimeMillis());
    }

    public parking_spots(long id, BigDecimal lng, BigDecimal lat, Short status, Timestamp createdAt, Timestamp updatedAt, String number) {
        this.id = id;
        this.lng = lng;
        this.lat = lat;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.number = number;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public BigDecimal getLng() {
        return lng;
    }

    public void setLng(BigDecimal lng) {
        this.lng = lng;
    }

    public BigDecimal getLat() {
        return lat;
    }

    public void setLat(BigDecimal lat) {
        this.lat = lat;
    }

    public Short getStatus() {
        return status;
    }

    public void setStatus(Short status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    @Override
    public String toString() {
        return "parking_spots{" +
                "id=" + id +
                ", lng=" + lng +
                ", lat=" + lat +
                ", status=" + status +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                ", number='" + number + '\'' +
                '}';
    }
}
