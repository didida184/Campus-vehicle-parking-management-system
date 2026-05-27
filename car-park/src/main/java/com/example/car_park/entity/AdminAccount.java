package com.example.car_park.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminAccount {
    /**
     * 主键ID
     */
    private Long id;

    /**
     * 职工号
     */
    private String employeeNo;

    /**
     * 身份证号（18位，末位可能为大写字母X）
     */
    private String idCard;

    /**
     * 手机号（11位纯数字）
     */
    private String phoneNumber;

    /**
     * 姓名（支持中文/英文）
     */
    private String name;

    /**
     * 密码
     */
    private String passwordHash;
    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime createdAt;

    public AdminAccount() {
    }

    public AdminAccount(Long id, String employeeNo, String idCard, String phoneNumber, String name, String passwordHash, LocalDateTime createdAt) {
        this.id = id;
        this.employeeNo = employeeNo;
        this.idCard = idCard;
        this.phoneNumber = phoneNumber;
        this.name = name;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getEmployeeNo() {
        return employeeNo;
    }

    public void setEmployeeNo(String employeeNo) {
        this.employeeNo = employeeNo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
