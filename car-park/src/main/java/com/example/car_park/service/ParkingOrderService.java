package com.example.car_park.service;

import com.example.car_park.entity.ParkingOrder;
import com.example.car_park.entity.UserVehicle;
import com.example.car_park.repository.ParkingOrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 停车订单管理服务
 * 负责停车订单的创建、结算、支付、查询等功能
 */
@Service
public class ParkingOrderService {

    @Autowired
    private ParkingOrderRepository parkingOrderRepository;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private ParkingFeeService parkingFeeService;

    /**
     * 获取用户的停车订单列表
     */
    public List<ParkingOrder> GetUserParkingOrders(Long userId) {
        if (userId == null || !isExistUserId(userId)) {
            throw new IllegalArgumentException("用户不存在");
        }
        return parkingOrderRepository.findByUserId(userId);
    }

    /**
     * 获取所有停车订单（管理员）
     */
    public List<ParkingOrder> GetAllParkingOrders() {
        return parkingOrderRepository.findAll();
    }

    /**
     * 获取用户的当前停车订单（停车中或待支付）
     */
    public ParkingOrder GetUserCurrentOrder(Long userId) {
        if (userId == null || !isExistUserId(userId)) {
            throw new IllegalArgumentException("用户不存在");
        }
        List<UserVehicle> vehicles = vehicleService.GetUserVehicles(userId);
        for (UserVehicle vehicle : vehicles) {
            ParkingOrder order = parkingOrderRepository.findActiveByVehicleId(vehicle.getId());
            if (order != null) {
                return order;
            }
        }
        return null;
    }

    /**
     * 开始停车订单
     */
    public ParkingOrder StartParkingOrder(Long userId, Long vehicleId, Long spaceId) {
        if (spaceId == null) {
            throw new IllegalArgumentException("车位ID不能为空");
        }
        UserVehicle vehicle = vehicleService.assertUserVehicle(userId, vehicleId);
        ParkingOrder active = parkingOrderRepository.findActiveByVehicleId(vehicleId);
        if (active != null) {
            throw new IllegalArgumentException("该车辆已有未结束的停车订单");
        }

        ParkingOrder order = new ParkingOrder();
        order.setUserId(userId);
        order.setVehicleId(vehicleId);
        order.setSpaceId(spaceId);
        order.setLicensePlate(vehicle.getLicensePlate());
        order.setStartTime(LocalDateTime.now());
        order.setStatus("PARKING");
        parkingOrderRepository.insertOrder(order);
        return parkingOrderRepository.findById(order.getId());
    }

    /**
     * 结束停车订单（生成待支付账单）
     */
    public ParkingOrder FinishParkingOrder(Long orderId, Long userId) {
        ParkingOrder order = getOrderForUser(orderId, userId);
        if (!"PARKING".equals(order.getStatus())) {
            throw new IllegalArgumentException("订单当前状态不能结算");
        }

        LocalDateTime endTime = LocalDateTime.now();
        long minutes = Math.max(1, Duration.between(order.getStartTime(), endTime).toMinutes());
        order.setEndTime(endTime);
        order.setDurationMinutes((int) minutes);
        order.setAmount(calculateParkingAmount(minutes));
        order.setStatus("UNPAID");
        parkingOrderRepository.finishOrder(order);
        return parkingOrderRepository.findById(orderId);
    }

    /**
     * 支付停车订单
     */
    public ParkingOrder PayParkingOrder(Long orderId, Long userId) {
        ParkingOrder order = getOrderForUser(orderId, userId);
        if (!"UNPAID".equals(order.getStatus())) {
            throw new IllegalArgumentException("只有待支付订单可以支付");
        }
        parkingOrderRepository.payOrder(orderId);
        return parkingOrderRepository.findById(orderId);
    }

    /**
     * 获取用户的未支付订单
     */
    public List<ParkingOrder> getUnpaidOrdersByUserId(Long userId) {
        return parkingOrderRepository.findUnpaidByUserId(userId);
    }

    /**
     * 获取车辆的进行中订单
     */
    public ParkingOrder getInProgressOrderByVehicleId(Long vehicleId) {
        return parkingOrderRepository.findInProgressByVehicleId(vehicleId);
    }

    /**
     * 获取收费统计（管理员）
     */
    public Map<String, Object> GetFeeStatistics(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("开始日期和结束日期不能为空");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("开始日期不能晚于结束日期");
        }

        List<ParkingOrder> allOrders = parkingOrderRepository.findAll();
        List<ParkingOrder> filteredOrders = allOrders.stream()
                .filter(order -> order.getEndTime() != null)
                .filter(order -> {
                    LocalDateTime startDateTime = startDate.atStartOfDay();
                    LocalDateTime endDateTime = endDate.atTime(23, 59, 59);
                    return !order.getEndTime().isBefore(startDateTime) && !order.getEndTime().isAfter(endDateTime);
                })
                .toList();

        long totalOrders = filteredOrders.size();
        long paidOrders = filteredOrders.stream().filter(o -> "PAID".equals(o.getStatus())).count();
        long unpaidOrders = filteredOrders.stream().filter(o -> "UNPAID".equals(o.getStatus())).count();
        BigDecimal totalRevenue = filteredOrders.stream()
                .filter(o -> "PAID".equals(o.getStatus()))
                .map(ParkingOrder::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expectedRevenue = filteredOrders.stream()
                .map(ParkingOrder::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> result = new HashMap<>();
        result.put("totalOrders", totalOrders);
        result.put("paidOrders", paidOrders);
        result.put("unpaidOrders", unpaidOrders);
        result.put("totalRevenue", totalRevenue.setScale(2, java.math.RoundingMode.HALF_UP));
        result.put("expectedRevenue", expectedRevenue.setScale(2, java.math.RoundingMode.HALF_UP));
        result.put("startDate", startDate);
        result.put("endDate", endDate);
        return result;
    }

    /**
     * 检查用户是否存在
     */
    private boolean isExistUserId(Long userId) {
        // 这里需要注入UserService，但由于循环依赖问题，暂时使用简单判断
        return userId != null;
    }

    /**
     * 获取并验证用户订单
     */
    private ParkingOrder getOrderForUser(Long orderId, Long userId) {
        if (orderId == null) {
            throw new IllegalArgumentException("订单ID不能为空");
        }
        ParkingOrder order = parkingOrderRepository.findById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (userId != null && !order.getUserId().equals(userId)) {
            throw new IllegalArgumentException("订单不属于当前用户");
        }
        return order;
    }

    /**
     * 计算停车费用（委托给ParkingFeeService）
     */
    private BigDecimal calculateParkingAmount(long durationMinutes) {
        Map<String, Object> feeResult = parkingFeeService.CalculateParkingFee(durationMinutes);
        return (BigDecimal) feeResult.get("amount");
    }
}
