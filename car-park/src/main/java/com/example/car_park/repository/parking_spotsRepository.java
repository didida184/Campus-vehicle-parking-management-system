package com.example.car_park.repository;

import com.example.car_park.entity.parking_spots;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface parking_spotsRepository {
    List<parking_spots> getAllParkingSpots();

    parking_spots findById(@Param("id") long id);

    Map<String, Object> getParkingStats();

    void insertSpots(parking_spots spots);

    void updateSpot(parking_spots spots);

    void updateStatus(@Param("id") long id, @Param("status") Short status);

    parking_spots findByLngAndLat(@Param("lng") BigDecimal lng, @Param("lat") BigDecimal lat);

    List<parking_spots> findNearbySpots(@Param("lng") BigDecimal lng, 
                                         @Param("lat") BigDecimal lat, 
                                         @Param("lngMin") BigDecimal lngMin,
                                         @Param("lngMax") BigDecimal lngMax,
                                         @Param("latMin") BigDecimal latMin,
                                         @Param("latMax") BigDecimal latMax);
}
