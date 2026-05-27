package com.example.car_park.repository;

import com.example.car_park.entity.ParkingSpace;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface ParkingSpaceRepository {
    Optional<ParkingSpace> findById(@Param("id") Long id);

     void save(ParkingSpace ps) ;
}
