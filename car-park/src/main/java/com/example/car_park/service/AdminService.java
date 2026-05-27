package com.example.car_park.service;

import com.example.car_park.entity.AdminAccount;
import com.example.car_park.repository.AdminAccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理员管理服务
 * 负责管理员的CRUD、登录验证等功能
 */
@Service
public class AdminService {
    private static final String EMPLOYEE_NO_REGEX = "^NCWU\\d{6}$";
    private static final String ID_CARD_REGEX = "^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$";
    private static final String PHONE_REGEX = "^1[3-9]\\d{9}$";

    @Autowired
    private AdminAccountRepository adminAccountRepository;

    /**
     * 检查工号是否存在
     */
    public boolean IsExistEmployeeNo(String employeeNo) {
        return adminAccountRepository.ExistsAdminByEmployeeNo(employeeNo) != null;
    }

    /**
     * 获取所有管理员列表
     */
    public List<AdminAccount> GetAllAdmins() {
        return adminAccountRepository.GetAllAdmins();
    }

    /**
     * 根据ID获取管理员信息
     */
    public AdminAccount GetAdminInfo(Long adminId) {
        if (adminId == null) {
            throw new IllegalArgumentException("管理员ID不能为空");
        }
        return adminAccountRepository.GetAdminById(adminId)
                .orElseThrow(() -> new RuntimeException("管理员不存在"));
    }

    /**
     * 新增管理员
     */
    public void InsertAdmin(AdminAccount admin) {
        validateAdmin(admin, null, true);
        admin.setCreatedAt(LocalDateTime.now());
        adminAccountRepository.insertAdmin(admin);
    }

    /**
     * 更新管理员信息
     */
    public void UpdateAdmin(Long id, AdminAccount admin) {
        if (id == null) {
            throw new IllegalArgumentException("管理员ID不能为空");
        }

        AdminAccount existing = GetAdminInfo(id);
        admin.setId(id);
        if (admin.getPasswordHash() == null || admin.getPasswordHash().trim().isEmpty()) {
            admin.setPasswordHash(existing.getPasswordHash());
        }

        validateAdmin(admin, id, false);
        int affected = adminAccountRepository.UpdateAdmin(admin);
        if (affected == 0) {
            throw new RuntimeException("管理员更新失败");
        }
    }

    /**
     * 删除管理员
     */
    public void DeleteAdmin(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("管理员ID不能为空");
        }
        GetAdminInfo(id);
        int affected = adminAccountRepository.DeleteAdmin(id);
        if (affected == 0) {
            throw new RuntimeException("管理员删除失败");
        }
    }

    /**
     * 管理员登录
     * @return 管理员ID
     */
    public long AdminLogin(String employeeId, String password) {
        if (employeeId == null || !IsExistEmployeeNo(employeeId)) {
            throw new IllegalArgumentException("管理员不存在");
        }
        AdminAccount loginAdmin = adminAccountRepository.GetAdminByEmployeeNo(employeeId)
                .orElseThrow(() -> new RuntimeException("管理员不存在"));
        if (!password.equals(loginAdmin.getPasswordHash())) {
            throw new IllegalArgumentException("密码错误");
        }
        return loginAdmin.getId();
    }

    /**
     * 验证管理员信息
     */
    private void validateAdmin(AdminAccount admin, Long currentId, boolean requirePassword) {
        if (admin == null) {
            throw new IllegalArgumentException("管理员对象不能为空");
        }
        if (admin.getEmployeeNo() == null || !admin.getEmployeeNo().matches(EMPLOYEE_NO_REGEX)) {
            throw new IllegalArgumentException("工号格式错误，应为 NCWU 加 6 位数字");
        }
        Long duplicateId = currentId == null
                ? adminAccountRepository.ExistsAdminByEmployeeNo(admin.getEmployeeNo())
                : adminAccountRepository.ExistsAdminByEmployeeNoExceptId(admin.getEmployeeNo(), currentId);
        if (duplicateId != null) {
            throw new IllegalArgumentException("工号已存在");
        }
        if (admin.getIdCard() == null || !admin.getIdCard().matches(ID_CARD_REGEX)) {
            throw new IllegalArgumentException("身份证号格式错误");
        }
        if (admin.getPhoneNumber() == null || !admin.getPhoneNumber().matches(PHONE_REGEX)) {
            throw new IllegalArgumentException("手机号格式错误，应为 11 位数字");
        }
        if (admin.getName() == null || admin.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("姓名不能为空");
        }
        if (requirePassword && (admin.getPasswordHash() == null || admin.getPasswordHash().trim().isEmpty())) {
            throw new IllegalArgumentException("密码不能为空");
        }

        admin.setEmployeeNo(admin.getEmployeeNo().trim().toUpperCase());
        admin.setIdCard(admin.getIdCard().trim().toUpperCase());
        admin.setPhoneNumber(admin.getPhoneNumber().trim());
        admin.setName(admin.getName().trim());
    }
}
