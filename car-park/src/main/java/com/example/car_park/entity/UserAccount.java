package com.example.car_park.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class UserAccount {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 身份证号（18位，末位可能为大写X）
     * 对应数据库字段：id_card
     */
    private String idCard;

    /**
     * 手机号（11位纯数字）
     * 对应数据库字段：phone
     */
    private String phone;

    /**
     * 姓名（支持中文/英文）
     * 对应数据库字段：name
     */
    private String name;

    /**
     * 登录密码
     * 对应数据库字段：password_hash
     */
    private String passwordHash;

    /**
     * 创建时间
     * 对应数据库字段：created_at
     */
    private LocalDateTime createdAt;

    /**
     * 注销时间（NULL表示账号正常）
     * 对应数据库字段：canceled_at
     */
    private LocalDate canceledAt;

    public UserAccount() {
    }

    public UserAccount(Long id, String idCard, String phone, String name, String passwordHash, LocalDateTime createdAt, LocalDate canceledAt) {
        this.id = id;
        this.idCard = idCard;
        this.phone = phone;
        this.name = name;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
        this.canceledAt = canceledAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDate getCanceledAt() {
        return canceledAt;
    }

    public void setCanceledAt(LocalDate canceledAt) {
        this.canceledAt = canceledAt;
    }
}
