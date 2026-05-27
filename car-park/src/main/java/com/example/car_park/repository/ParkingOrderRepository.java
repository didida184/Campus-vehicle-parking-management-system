package com.example.car_park.repository;

import com.example.car_park.entity.ParkingOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ParkingOrderRepository {
    int insertOrder(ParkingOrder order);

    ParkingOrder findById(@Param("id") Long id);

    ParkingOrder findActiveByVehicleId(@Param("vehicleId") Long vehicleId);

    List<ParkingOrder> findByUserId(@Param("userId") Long userId);

    List<ParkingOrder> findAll();

    int finishOrder(ParkingOrder order);

    int payOrder(@Param("id") Long id);

    List<ParkingOrder> findUnpaidByUserId(@Param("userId") Long userId);

    ParkingOrder findInProgressByVehicleId(@Param("vehicleId") Long vehicleId);

    List<ParkingOrder> findUnpaidByLicensePlate(@Param("licensePlate") String licensePlate);
}
