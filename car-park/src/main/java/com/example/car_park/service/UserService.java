package com.example.car_park.service;

import com.example.car_park.entity.UserAccount;
import com.example.car_park.repository.UserAccountRepository;
import com.example.car_park.repository.UserVehicleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户管理服务
 * 负责用户的注册、登录、信息管理、有效期管理等功能
 */
@Service
public class UserService {
    private static final String ID_CARD_REGEX = "^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$";
    private static final String PHONE_REGEX = "^1[3-9]\\d{9}$";

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private UserVehicleRepository userVehicleRepository;

    /**
     * 检查身份证是否存在
     */
    public boolean IsExistIdCard(String idCard) {
        return userAccountRepository.ExistsUserByIdCard(idCard) != null;
    }

    /**
     * 检查手机号是否存在
     */
    public boolean IsExistPhone(String phone) {
        return userAccountRepository.ExistsUserByPhone(phone) != null;
    }

    /**
     * 检查用户ID是否存在
     */
    public boolean IsExistUserId(Long userId) {
        return userId != null && userAccountRepository.ExistsUserById(userId).isPresent();
    }

    /**
     * 新增用户
     * @return 用户ID
     */
    public long InsertUser(UserAccount user) {
        validateUser(user, null);
        userAccountRepository.InsertUser(user);
        return user.getId();
    }

    /**
     * 用户登录
     * @return 用户ID
     */
    public long UserLogin(String idCard, String password) {
        if (idCard == null || !IsExistIdCard(idCard)) {
            throw new IllegalArgumentException("用户不存在");
        }
        UserAccount loginUser = userAccountRepository.GetUserByIdCard(idCard)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        if (!password.equals(loginUser.getPasswordHash())) {
            throw new IllegalArgumentException("密码错误");
        }
        return loginUser.getId();
    }

    /**
     * 根据ID获取用户信息
     */
    public UserAccount GetUserInfo(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        return userAccountRepository.ExistsUserById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
    }

    /**
     * 获取管理员视图下的用户列表（含统计信息）
     */
    public List<Map<String, Object>> GetAdminUsers() {
        LocalDate today = LocalDate.now();
        return userAccountRepository.GetAdminUserList().stream()
                .map(row -> toAdminUser(row, today))
                .toList();
    }

    /**
     * 更新用户信息
     */
    public void UpdateUser(Long id, UserAccount user) {
        if (id == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        UserAccount existing = GetUserInfo(id);
        user.setId(id);
        if (user.getPasswordHash() == null || user.getPasswordHash().trim().isEmpty()) {
            user.setPasswordHash(existing.getPasswordHash());
        }

        validateUser(user, id);
        int affected = userAccountRepository.UpdateUser(user);
        if (affected == 0) {
            throw new RuntimeException("用户更新失败");
        }
    }

    /**
     * 更新用户有效期
     */
    public void UpdateUserExpiry(Long id, LocalDate expiryDate) {
        if (id == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        GetUserInfo(id);
        int affected = userAccountRepository.UpdateUserExpiry(id, expiryDate);
        if (affected == 0) {
            throw new RuntimeException("有效期更新失败");
        }
    }

    /**
     * 禁用用户（设置有效期为今天）
     */
    public void DisableUser(Long id) {
        UpdateUserExpiry(id, LocalDate.now());
    }

    /**
     * 验证用户信息
     */
    private void validateUser(UserAccount user, Long currentId) {
        if (user == null) {
            throw new IllegalArgumentException("用户对象不能为空");
        }
        if (user.getIdCard() == null || !user.getIdCard().matches(ID_CARD_REGEX)) {
            throw new IllegalArgumentException("身份证号格式错误");
        }
        user.setIdCard(user.getIdCard().trim().toUpperCase());
        Long duplicateIdCard = currentId == null
                ? userAccountRepository.ExistsUserByIdCard(user.getIdCard())
                : userAccountRepository.ExistsUserByIdCardExceptId(user.getIdCard(), currentId);
        if (duplicateIdCard != null) {
            throw new IllegalArgumentException("身份证已被使用");
        }
        if (user.getPhone() == null || !user.getPhone().matches(PHONE_REGEX)) {
            throw new IllegalArgumentException("手机号格式错误，应为 11 位数字");
        }
        user.setPhone(user.getPhone().trim());
        Long duplicatePhone = currentId == null
                ? userAccountRepository.ExistsUserByPhone(user.getPhone())
                : userAccountRepository.ExistsUserByPhoneExceptId(user.getPhone(), currentId);
        if (duplicatePhone != null) {
            throw new IllegalArgumentException("手机号已被使用");
        }
        if (user.getName() == null || user.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("姓名不能为空");
        }
        if (user.getPasswordHash() == null || user.getPasswordHash().trim().isEmpty()) {
            throw new IllegalArgumentException("密码不能为空");
        }

        user.setName(user.getName().trim());
    }

    /**
     * 转换为用户管理视图数据
     */
    private Map<String, Object> toAdminUser(Map<String, Object> row, LocalDate today) {
        LocalDate expiryDate = toLocalDate(row.get("expiryDate"));
        boolean permanent = expiryDate == null;
        boolean disabled = expiryDate != null && !expiryDate.isAfter(today);
        long userId = toLong(row.get("id"));

        Map<String, Object> user = new HashMap<>();

        user.put("id", row.get("id"));
        user.put("name", row.get("name"));
        user.put("phone", row.get("phone"));
        user.put("idCard", row.get("idCard"));
        user.put("accountType", permanent ? "永久" : "临时");
        user.put("status", disabled ? "禁用" : "正常");
        user.put("expiryDate", permanent ? null : expiryDate);
        user.put("plateCount", userVehicleRepository.countByUserId(userId));
        user.put("remark", null);
        user.put("createdAt", row.get("createdAt"));
        return user;
    }

    /**
     * 安全转换为LocalDate
     */
    private LocalDate toLocalDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        return LocalDate.parse(String.valueOf(value).substring(0, 10));
    }

    /**
     * 安全转换为long类型
     */
    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }
}
