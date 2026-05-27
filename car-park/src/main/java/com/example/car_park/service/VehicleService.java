package com.example.car_park.service;

import com.example.car_park.entity.UserVehicle;
import com.example.car_park.repository.UserVehicleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 车辆管理服务
 * 负责用户车辆的绑定、解绑、主车设置等功能
 */
@Service
public class VehicleService {
    private static final String LICENSE_PLATE_REGEX = "^[\\u4e00-\\u9fa5][A-HJ-NP-Z][A-HJ-NP-Z0-9]{4}[A-HJ-NP-Z0-9\\u6302\\u5b66\\u8b66\\u6e2f\\u6fb3]$";

    @Autowired
    private UserVehicleRepository userVehicleRepository;

    @Autowired
    private UserService userService;

    /**
     * 绑定用户车辆
     */
    public void InsertUserVehicle(UserVehicle userVehicle) {
        if (userVehicle == null) {
            throw new IllegalArgumentException("用户车辆信息不能为空");
        }
        if (userVehicle.getUserId() == null || !userService.IsExistUserId(userVehicle.getUserId())) {
            throw new IllegalArgumentException("用户不存在");
        }
        if (userVehicle.getLicensePlate() == null || userVehicle.getLicensePlate().trim().isEmpty()) {
            throw new IllegalArgumentException("车牌号不能为空");
        }

        String normalizedPlate = userVehicle.getLicensePlate().trim().toUpperCase();
        if (!normalizedPlate.matches(LICENSE_PLATE_REGEX)) {
            throw new IllegalArgumentException("车牌号格式错误");
        }

        Integer isPrimary = userVehicle.getIsPrimary() == null ? 0 : userVehicle.getIsPrimary();
        if (isPrimary != 0 && isPrimary != 1) {
            throw new IllegalArgumentException("是否主车字段错误");
        }

        Integer status = userVehicle.getStatus() == null ? 1 : userVehicle.getStatus();
        if (status < 1 || status > 3) {
            throw new IllegalArgumentException("车辆绑定状态错误");
        }

        userVehicle.setLicensePlate(normalizedPlate);
        userVehicle.setIsPrimary(isPrimary);
        userVehicle.setStatus(status);
        userVehicleRepository.insertUserVehicle(userVehicle);
    }

    /**
     * 获取用户的车辆列表
     */
    public List<UserVehicle> GetUserVehicles(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("获取用户ID失败");
        }
        return userVehicleRepository.findUserVehicleByUserId(userId);
    }

    /**
     * 根据ID获取车辆信息
     */
    public UserVehicle GetUserVehicleById(Long vehicleId) {
        if (vehicleId == null) {
            throw new IllegalArgumentException("车辆ID不能为空");
        }
        return userVehicleRepository.findById(vehicleId);
    }

    /**
     * 设置用户的主车辆
     */
    public void SetPrimaryVehicle(Long userId, Long vehicleId) {
        if (userId == null || vehicleId == null) {
            throw new IllegalArgumentException("用户ID和车辆ID不能为空");
        }

        UserVehicle vehicle = userVehicleRepository.findById(vehicleId);
        if (vehicle == null) {
            throw new IllegalArgumentException("车辆不存在");
        }
        if (!vehicle.getUserId().equals(userId)) {
            throw new IllegalArgumentException("车辆不属于当前用户");
        }

        userVehicleRepository.clearPrimaryVehicle(userId);
        userVehicleRepository.setPrimaryVehicle(vehicleId, userId);
    }

    /**
     * 解绑车辆
     */
    public void UnbindVehicle(Long vehicleId) {
        if (vehicleId == null) {
            throw new IllegalArgumentException("车辆ID不能为空");
        }

        UserVehicle vehicle = userVehicleRepository.findById(vehicleId);
        if (vehicle == null) {
            throw new IllegalArgumentException("车辆不存在");
        }

        userVehicleRepository.updateUnbindStatus(vehicleId);
    }

    /**
     * 验证并获取用户车辆（用于订单操作）
     */
    public UserVehicle assertUserVehicle(Long userId, Long vehicleId) {
        if (userId == null || !userService.IsExistUserId(userId)) {
            throw new IllegalArgumentException("用户不存在");
        }
        if (vehicleId == null) {
            throw new IllegalArgumentException("车辆ID不能为空");
        }
        UserVehicle vehicle = userVehicleRepository.findById(vehicleId);
        if (vehicle == null || vehicle.getStatus() == null || vehicle.getStatus() == 3) {
            throw new IllegalArgumentException("车辆不存在或已解绑");
        }
        if (!vehicle.getUserId().equals(userId)) {
            throw new IllegalArgumentException("车辆不属于当前用户");
        }
        return vehicle;
    }
}
