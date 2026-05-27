package com.example.car_park.repository;

import com.example.car_park.entity.ParkingFeeRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

    @Mapper
    public interface ParkingFeeRuleRepository {
    ParkingFeeRule getActiveRule();
    int disableAll();
    int insertRule(ParkingFeeRule rule);
    int updateRule(ParkingFeeRule rule);
    ParkingFeeRule findById(@Param("id") Long id);
    }