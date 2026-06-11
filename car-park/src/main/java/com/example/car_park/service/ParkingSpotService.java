package com.example.car_park.service;

import com.example.car_park.entity.parking_spots;
import com.example.car_park.repository.parking_spotsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 停车位管理服务
 * 负责停车位的增删改查、状态管理、地理去重等功能
 */
@Service
public class ParkingSpotService {
    private static final int GEO_COORD_SCALE = 6;
    private static final double GEO_DUPLICATE_DISTANCE_METERS = 2.0d;

    @Autowired
    private parking_spotsRepository parkingSpotsRepository;

    /**
     * 获取所有停车位
     */
    public List<parking_spots> GetAllParkingSpots() {
        return parkingSpotsRepository.getAllParkingSpots();
    }

    /**
     * 根据 ID 获取停车位详情
     */
    public parking_spots GetParkingSpotById(long id) {
        parking_spots spot = parkingSpotsRepository.findById(id);
        if (spot == null) {
            throw new IllegalArgumentException("停车位不存在");
        }
        return spot;
    }

    /**
     * 获取停车位统计信息
     */
    public Map<String, Object> GetParkingStats() {
        Map<String, Object> rawStats = parkingSpotsRepository.getParkingStats();
        long totalSpaces = toLong(rawStats.get("totalSpaces"));
        long freeSpaces = toLong(rawStats.get("freeSpaces"));
        long occupiedSpaces = toLong(rawStats.get("occupiedSpaces"));
        long disabledSpaces = toLong(rawStats.get("disabledSpaces"));
        long availableSpaces = freeSpaces + occupiedSpaces;

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalSpaces", totalSpaces);
        stats.put("freeSpaces", freeSpaces);
        stats.put("occupiedSpaces", occupiedSpaces);
        stats.put("disabledSpaces", disabledSpaces);
        stats.put("freeRate", rate(freeSpaces, availableSpaces));
        stats.put("occupiedRate", rate(occupiedSpaces, availableSpaces));
        return stats;
    }

    /**
     * 添加停车位（含地理去重检查）
     */
    public Map<String, Object> InsertSpots(parking_spots spots) {
        validateParkingSpot(spots);
        parking_spots normalizedSpot = normalizeParkingSpot(spots);
        parking_spots existing = findDuplicateParkingSpot(normalizedSpot);
        if (existing != null) {
            Map<String, Object> result = new HashMap<>();
            result.put("exists", true);
            result.put("id", existing.getId());
            result.put("distanceMeters", distanceMeters(existing, normalizedSpot));
            result.put("message", "停车位已存在");
            return result;
        }
        parkingSpotsRepository.insertSpots(normalizedSpot);
        Map<String, Object> result = new HashMap<>();
        result.put("exists", false);
        result.put("message", "停车位添加成功");
        return result;
    }

    /**
     * 更新停车位状态
     */
    public void UpdateParkingSpotStatus(long id, Short status) {
        parkingSpotsRepository.updateStatus(id, status);
    }

    /**
     * 更新停车位基础信息
     */
    public parking_spots UpdateParkingSpot(parking_spots spots) {
        validateParkingSpot(spots);
        if (spots.getId() <= 0) {
            throw new IllegalArgumentException("停车位 ID 不能为空");
        }
        parking_spots existing = GetParkingSpotById(spots.getId());
        parking_spots normalizedSpot = normalizeParkingSpot(spots);
        if (normalizedSpot.getNumber() == null || normalizedSpot.getNumber().trim().isEmpty()) {
            normalizedSpot.setNumber(existing.getNumber());
        }
        normalizedSpot.setId(existing.getId());
        parkingSpotsRepository.updateSpot(normalizedSpot);
        return GetParkingSpotById(spots.getId());
    }

    /**
     * 验证停车位信息
     */
    private void validateParkingSpot(parking_spots spots) {
        if (spots == null) {
            throw new IllegalArgumentException("停车位信息不能为空");
        }
        if (spots.getLng() == null || spots.getLat() == null) {
            throw new IllegalArgumentException("经纬度不能为空");
        }
        if (spots.getStatus() == null) {
            spots.setStatus((short) 0);
        }
    }

    /**
     * 标准化停车位坐标（保留6位小数）
     */
    private parking_spots normalizeParkingSpot(parking_spots spots) {
        parking_spots normalized = new parking_spots();
        normalized.setLng(spots.getLng().setScale(GEO_COORD_SCALE, RoundingMode.HALF_UP));
        normalized.setLat(spots.getLat().setScale(GEO_COORD_SCALE, RoundingMode.HALF_UP));
        normalized.setStatus(spots.getStatus());
        normalized.setNumber(spots.getNumber());
        return normalized;
    }

    /**
     * 查找重复的停车位（基于地理距离）
     */
    private parking_spots findDuplicateParkingSpot(parking_spots candidate) {
        parking_spots exactMatch = parkingSpotsRepository.findByLngAndLat(candidate.getLng(), candidate.getLat());
        if (exactMatch != null) {
            return exactMatch;
        }

        double lngDouble = candidate.getLng().doubleValue();
        double latDouble = candidate.getLat().doubleValue();
        
        double metersPerDegreeLat = 111194.9;
        double avgLat = Math.toRadians(latDouble);//纬度转弧度
        double metersPerDegreeLng = metersPerDegreeLat * Math.cos(avgLat);//此纬度的纬线周长
        
        double lngDelta = GEO_DUPLICATE_DISTANCE_METERS / metersPerDegreeLng;
        double latDelta = GEO_DUPLICATE_DISTANCE_METERS / metersPerDegreeLat;
        
        BigDecimal lngMin = BigDecimal.valueOf(lngDouble - lngDelta);
        BigDecimal lngMax = BigDecimal.valueOf(lngDouble + lngDelta);
        BigDecimal latMin = BigDecimal.valueOf(latDouble - latDelta);
        BigDecimal latMax = BigDecimal.valueOf(latDouble + latDelta);

        List<parking_spots> nearbySpots = parkingSpotsRepository.findNearbySpots(
            candidate.getLng(), candidate.getLat(),
            lngMin, lngMax, latMin, latMax
        );
        
        if (nearbySpots == null || nearbySpots.isEmpty()) {
            return null;
        }
        //遍历
        for (parking_spots existing : nearbySpots) {
            if (existing == null || existing.getLng() == null || existing.getLat() == null) {
                continue;
            }
            if (distanceMeters(existing, candidate) <= GEO_DUPLICATE_DISTANCE_METERS) {
                return existing;
            }
        }
        return null;
    }

    /**
     * 计算两个停车位之间的距离（米）
     * 使用平面欧氏距离近似计算，适用于近距离场景
     */
    private double distanceMeters(parking_spots first, parking_spots second) {
        double lat1 = first.getLat().doubleValue();
        double lng1 = first.getLng().doubleValue();
        double lat2 = second.getLat().doubleValue();
        double lng2 = second.getLng().doubleValue();

        double metersPerDegreeLat = 111194.9;//纬度转米，1纬度对应的实际距离
        double avgLat = Math.toRadians((lat1 + lat2) / 2.0);
        double metersPerDegreeLng = metersPerDegreeLat * Math.cos(avgLat);

        double deltaXMeters = (lng2 - lng1) * metersPerDegreeLng;
        double deltaYMeters = (lat2 - lat1) * metersPerDegreeLat;

        return Math.sqrt(deltaXMeters * deltaXMeters + deltaYMeters * deltaYMeters);
    }

    /**
     * 计算比率（保留1位小数）
     */
    private double rate(long value, long total) {
        if (total == 0) {
            return 0;
        }
        return Math.round(value * 1000.0 / total) / 10.0;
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
