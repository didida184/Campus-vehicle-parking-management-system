package com.example.car_park.service;

import com.example.car_park.entity.ParkingOrder;
import com.example.car_park.entity.UserVehicle;
import com.example.car_park.repository.ParkingOrderRepository;
import com.example.car_park.repository.UserVehicleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 车辆进出验证服务
 * 负责车辆进出校的业务验证逻辑
 */
@Service
public class VehicleValidationService {

    @Autowired
    private UserVehicleRepository userVehicleRepository;

    @Autowired
    private ParkingOrderRepository parkingOrderRepository;

    @Autowired
    private ParkingOrderService parkingOrderService;

    /**
     * 根据车牌号获取用户车辆信息
     */
    public UserVehicle getUserVehicleByLicensePlate(String licensePlate) {
        return userVehicleRepository.findByLicensePlate(licensePlate);
    }

    /**
     * 验证车辆进出校操作
     * @param plate 车牌号
     * @param action 操作类型: "enter"(进校) 或 "exit"(出校)
     * @return 验证结果代码:
     *         "0" - 成功
     *         "1" - 车辆未注册
     *         "2" - 有未结清订单（进校时）
     *         "3" - 其他错误（已有进行中订单/无进行中订单等）
     */
    public String validateVehicleAction(String plate, String action) {
        if (plate == null || plate.trim().isEmpty()) {
            return "3";
        }
        plate = plate.trim().toUpperCase();
        UserVehicle vehicle = userVehicleRepository.findByLicensePlate(plate);
        
        if (vehicle == null) {
            return "1";
        }
        
        Long userId = vehicle.getUserId();
        Long vehicleId = vehicle.getId();
        
        if ("enter".equals(action)) {
            // 进校验证逻辑
            // 检查用户是否有未结清订单
            List<ParkingOrder> unpaidOrders = parkingOrderRepository.findUnpaidByUserId(userId);
            if (!unpaidOrders.isEmpty()) {
                return "2";
            }
            // 检查车辆是否有进行中的订单
            ParkingOrder inProgressOrder = parkingOrderRepository.findInProgressByVehicleId(vehicleId);
            if (inProgressOrder != null) {
                return "3";
            }
            // 为正常车辆创建新订单
            parkingOrderService.StartParkingOrder(userId, vehicleId, (long) 1);
            return "0";
        } else if ("exit".equals(action)) {
            // 出校验证逻辑
            // 检查车辆是否有未支付订单
            List<ParkingOrder> unpaidOrders = parkingOrderRepository.findUnpaidByLicensePlate(plate);
            if (!unpaidOrders.isEmpty()) {
                return "3";
            }
            // 检查车辆是否有进行中的订单
            ParkingOrder inProgressOrder = parkingOrderRepository.findInProgressByVehicleId(vehicleId);
            if (inProgressOrder == null) {
                // 找不到进行中的订单
                return "3";
            } else {
                // 找到进行中的订单，尝试结束订单
                parkingOrderService.FinishParkingOrder(inProgressOrder.getId(), userId);
                return "0";
            }
        }
        
        return null;
    }
}
