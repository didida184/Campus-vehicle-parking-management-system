package com.example.car_park.repository;

import com.example.car_park.entity.UserVehicle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface UserVehicleRepository {
    void insertUserVehicle(UserVehicle userVehicle);

    List<UserVehicle> findUserVehicleByUserId(Long userId);

    void clearPrimaryVehicle(@Param("userId") Long userId);

    void setPrimaryVehicle(@Param("vehicleId") Long vehicleId, @Param("userId") Long userId);

    void updateUnbindStatus(@Param("vehicleId") Long vehicleId);

    UserVehicle findById(@Param("vehicleId") Long vehicleId);

    long countByUserId(@Param("userId") Long userId);

    UserVehicle findByLicensePlate(@Param("licensePlate") String licensePlate);
}
