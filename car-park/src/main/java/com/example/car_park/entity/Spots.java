package com.example.car_park.entity;

import org.apache.ibatis.annotations.Mapper;

import java.math.BigDecimal;
@Mapper
public class Spots {
    private BigDecimal lng;//经度
    private BigDecimal lat;//纬度
    private Short status;
    private String number;
    public Spots() {
    }

    public Spots(BigDecimal lng, BigDecimal lat, Short status) {
        this.lng = lng;
        this.lat = lat;
        this.status = status;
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

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    @Override
    public String toString() {
        return "Spots{" +
                "lng=" + lng +
                ", lat=" + lat +
                ", status=" + status +
                ", number='" + number + '\'' +
                '}';
    }
}
