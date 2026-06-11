package com.example.car_park.service;

import com.example.car_park.entity.ParkingFeeRule;
import com.example.car_park.repository.ParkingFeeRuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 停车费规则管理服务
 * 负责收费规则的获取、保存、费用计算等功能
 */
@Service
public class ParkingFeeService {

    @Autowired
    private ParkingFeeRuleRepository parkingFeeRuleRepository;

    /**
     * 获取当前启用的收费规则（如无则创建默认规则）
     */
    public ParkingFeeRule GetActiveFeeRule() {
        ParkingFeeRule rule = parkingFeeRuleRepository.getActiveRule();
        if (rule == null) {
            rule = new ParkingFeeRule();
            rule.setRuleName("默认收费规则");
            rule.setFreeMinutes(15);
            rule.setBillingUnitMinutes(30);
            rule.setHourlyRate(new BigDecimal("4.00"));
            rule.setDailyCap(new BigDecimal("40.00"));
            rule.setEnabled(1);
            parkingFeeRuleRepository.insertRule(rule);
        }
        return rule;
    }

    /**
     * 保存收费规则（先禁用所有旧规则，再启用新规则）
     */
    public ParkingFeeRule SaveFeeRule(ParkingFeeRule rule) {
        validateFeeRule(rule);//
        parkingFeeRuleRepository.disableAll();//禁用所有规则
        rule.setEnabled(1);
        //新增或更新规则
        if (rule.getId() == null) {
            parkingFeeRuleRepository.insertRule(rule);
            return rule;
        }

        ParkingFeeRule existing = parkingFeeRuleRepository.findById(rule.getId());
        if (existing == null) {
            parkingFeeRuleRepository.insertRule(rule);
            return rule;
        }
        parkingFeeRuleRepository.updateRule(rule);
        return parkingFeeRuleRepository.findById(rule.getId());
    }

    /**
     * 计算停车费用（不创建订单）
     */
    public java.util.Map<String, Object> CalculateParkingFee(Long durationMinutes) {
        if (durationMinutes == null || durationMinutes < 0) {
            throw new IllegalArgumentException("停车时长必须大于 0");
        }
        ParkingFeeRule rule = GetActiveFeeRule();//获取当前启用的规则
        BigDecimal amount = calculateParkingAmount(durationMinutes, rule);

        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("durationMinutes", durationMinutes);
        result.put("freeMinutes", rule.getFreeMinutes());
        result.put("billableMinutes", Math.max(0, durationMinutes - rule.getFreeMinutes()));
        result.put("hourlyRate", rule.getHourlyRate());
        result.put("dailyCap", rule.getDailyCap());
        result.put("amount", amount);
        result.put("ruleName", rule.getRuleName());
        return result;
    }

    /**
     * 验证收费规则
     */
    private void validateFeeRule(ParkingFeeRule rule) {
        if (rule == null) {
            throw new IllegalArgumentException("收费规则不能为空");
        }
        if (rule.getRuleName() == null || rule.getRuleName().trim().isEmpty()) {
            throw new IllegalArgumentException("规则名称不能为空");
        }
        if (rule.getFreeMinutes() == null || rule.getFreeMinutes() < 0) {
            throw new IllegalArgumentException("免费时长不能小于0");
        }
        if (rule.getBillingUnitMinutes() == null || rule.getBillingUnitMinutes() <= 0) {
            throw new IllegalArgumentException("计费单位必须大于0");
        }
        if (rule.getHourlyRate() == null || rule.getHourlyRate().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("每小时单价不能小于0");
        }
        if (rule.getDailyCap() == null || rule.getDailyCap().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("每日封顶金额不能小于0");
        }
        rule.setRuleName(rule.getRuleName().trim());
        rule.setHourlyRate(rule.getHourlyRate().setScale(2, RoundingMode.HALF_UP));
        rule.setDailyCap(rule.getDailyCap().setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * 计算停车费用金额
     * 根据需求文档实现分段计费逻辑：
     * - 超过1天：完整天数按日封顶 + 剩余时间按计费单位计费（使用billingUnitMinutes）
     * - 未超1天：扣除免费时长后按计费单位计费
     * 最终费用与最高封顶比较取最小值
     */
    private BigDecimal calculateParkingAmount(long durationMinutes, ParkingFeeRule rule) {
        long totalHours = (long) Math.ceil(durationMinutes / 60.0);//总小时数
        
        if (rule.getDailyCap().compareTo(BigDecimal.ZERO) > 0 && totalHours >= 24) {//超过1天
            long fullDays = durationMinutes / 1440;//完整天数
            long remainingMinutes = durationMinutes % 1440;//剩余时间
            
            BigDecimal fullDaysFee = rule.getDailyCap().multiply(BigDecimal.valueOf(fullDays));//完整天数费用
            
            BigDecimal remainingFee = BigDecimal.ZERO;
            if (remainingMinutes > 0) {
                long remainingBillable = Math.max(0, remainingMinutes);
                if (remainingBillable > 0) {
                    long remainingUnits = (long) Math.ceil(remainingBillable / (double) rule.getBillingUnitMinutes());//计费单位数
                    BigDecimal unitPrice = rule.getHourlyRate()//计费小时单价*计费单位时间/60=单位时间金额
                            .multiply(BigDecimal.valueOf(rule.getBillingUnitMinutes()))
                            .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
                    remainingFee = unitPrice.multiply(BigDecimal.valueOf(remainingUnits));//单位时间金额*计费单位数
                }
            }
            
            BigDecimal totalFee = fullDaysFee.add(remainingFee);
            
            long capDays = Math.max(1, (long) Math.ceil(durationMinutes / 1440.0));//最大封顶天数
            BigDecimal maxCap = rule.getDailyCap().multiply(BigDecimal.valueOf(capDays));//最大封顶金额
            
            return totalFee.min(maxCap).setScale(2, RoundingMode.HALF_UP);
        } else {
            long billableMinutes = Math.max(0, durationMinutes - rule.getFreeMinutes());//扣除免费时长后的停车时长
            if (billableMinutes == 0) {
                return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }

            long units = (long) Math.ceil(billableMinutes / (double) rule.getBillingUnitMinutes());//计费单位数
            BigDecimal unitPrice = rule.getHourlyRate()//计费小时单价*计费单位时间/60=单位时间金额
                    .multiply(BigDecimal.valueOf(rule.getBillingUnitMinutes()))
                    .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
            BigDecimal amount = unitPrice.multiply(BigDecimal.valueOf(units));//单位时间金额*计费单位数

            if (rule.getDailyCap().compareTo(BigDecimal.ZERO) > 0) {
                amount = amount.min(rule.getDailyCap());
            }
            return amount.setScale(2, RoundingMode.HALF_UP);
        }
    }
}
