package com.example.car_park.repository;

import com.example.car_park.entity.AdminAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface AdminAccountRepository {
    Long ExistsAdminByEmployeeNo(String employeeNo);

    Long ExistsAdminByEmployeeNoExceptId(@Param("employeeNo") String employeeNo, @Param("id") Long id);

    void insertAdmin(AdminAccount admin);

    List<AdminAccount> GetAllAdmins();

    Optional<AdminAccount> GetAdminByEmployeeNo(@Param("employeeNo") String employeeNo);

    Optional<AdminAccount> GetAdminById(@Param("id") Long id);

    int UpdateAdmin(AdminAccount admin);

    int DeleteAdmin(@Param("id") Long id);
}
