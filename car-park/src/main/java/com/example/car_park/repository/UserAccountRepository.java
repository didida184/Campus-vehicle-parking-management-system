package com.example.car_park.repository;

import com.example.car_park.entity.UserAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Mapper
public interface UserAccountRepository {
    Long ExistsUserByIdCard(String idCard);

    Long ExistsUserByIdCardExceptId(@Param("idCard") String idCard, @Param("id") Long id);

    Long ExistsUserByPhone(String phone);

    Long ExistsUserByPhoneExceptId(@Param("phone") String phone, @Param("id") Long id);

    Optional <UserAccount> ExistsUserById(@Param("id") Long id);

    List<Map<String, Object>> GetAdminUserList();

    int InsertUser(UserAccount userAccount);

    int UpdateUser(UserAccount userAccount);

    int UpdateUserExpiry(@Param("id") Long id, @Param("canceledAt") LocalDate canceledAt);

    Optional <UserAccount> GetUserByIdCard(@Param("idCard") String idCard);
}
