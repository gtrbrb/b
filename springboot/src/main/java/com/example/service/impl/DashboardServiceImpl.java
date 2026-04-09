package com.example.service.impl;

import com.example.dto.DashboardStats;
import com.example.dto.StatusDistribution;
import com.example.dto.RepairStats;
import com.example.dto.InventoryTrend;
import com.example.entity.Assets;
import com.example.mapper.DashboardMapper;
import com.example.mapper.AssetsMapper;
import com.example.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

@Service
public class DashboardServiceImpl implements DashboardService {

    @Autowired
    private DashboardMapper dashboardMapper;

    @Autowired
    private AssetsMapper assetsMapper;

    @Override
    public DashboardStats getDashboardStats() {
        DashboardStats stats = dashboardMapper.getDashboardStats();

        List<Assets> assetsList = assetsMapper.selectAll(new Assets());
        BigDecimal realTotalValue = BigDecimal.ZERO;
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        System.out.println("========== 开始计算首页总资产价值 ==========");

        for (Assets asset : assetsList) {
            if (asset.getMoney() == null || asset.getNum() == null) {
                continue;
            }

            BigDecimal currentAssetValue = asset.getMoney();

            // 判断折旧方法：如果不为空，且包含"直线"或"折旧"，才进行扣减
            boolean isDepreciate = asset.getDepreciate() != null &&
                    (asset.getDepreciate().contains("直线") || asset.getDepreciate().contains("折旧"));

            if (isDepreciate && asset.getDate() != null && !asset.getDate().trim().isEmpty()) {
                try {
                    // 截取日期前10位 (yyyy-MM-dd)，防止带有时分秒导致解析报错
                    String dateStr = asset.getDate().trim();
                    if (dateStr.length() > 10) {
                        dateStr = dateStr.substring(0, 10);
                    }

                    LocalDate purchaseDate = LocalDate.parse(dateStr, formatter);
                    long months = ChronoUnit.MONTHS.between(purchaseDate, today);

                    if (months > 0) {
                        // 如果没有填写折旧率或填写为0，默认按年折旧率 5% (0.05) 计算
                        BigDecimal rate = (asset.getDepreciationRate() != null && asset.getDepreciationRate().compareTo(BigDecimal.ZERO) > 0)
                                ? asset.getDepreciationRate() : new BigDecimal("0.05");

                        // 月折旧率 = 年折旧率 / 12
                        BigDecimal monthlyRate = rate.divide(new BigDecimal("12"), 6, RoundingMode.HALF_UP);
                        // 累计扣减金额 = 初始单价 * 月折旧率 * 使用月数
                        BigDecimal depreciationAmount = asset.getMoney().multiply(monthlyRate).multiply(new BigDecimal(months));

                        currentAssetValue = asset.getMoney().subtract(depreciationAmount);
                        // 兜底：资产价值最低只能跌到0
                        if (currentAssetValue.compareTo(BigDecimal.ZERO) < 0) {
                            currentAssetValue = BigDecimal.ZERO;
                        }

                        System.out.println("资产 [" + asset.getName() + "] | 原价: " + asset.getMoney() + " | 使用月数: " + months + " | 折扣率: " + rate + " | 扣减: " + depreciationAmount + " | 当前单价: " + currentAssetValue);
                    } else {
                        System.out.println("资产 [" + asset.getName() + "] | 购买不足1个月，暂不折旧。");
                    }
                } catch (Exception e) {
                    System.err.println("资产 [" + asset.getName() + "] 计算报错，跳过折旧。错误原因: 日期格式无法解析 -> " + asset.getDate());
                }
            } else {
                System.out.println("资产 [" + asset.getName() + "] | 设置为不折旧或未设置日期，保持原价: " + currentAssetValue);
            }

            // 总价值 = 累加 (当前单价 * 物品件数)
            realTotalValue = realTotalValue.add(currentAssetValue.multiply(new BigDecimal(asset.getNum())));
        }

        System.out.println("========== 最终计算总价值: " + realTotalValue + " ==========");
        stats.setTotalValue(realTotalValue);

        return stats;
    }

    @Override
    public List<StatusDistribution> getStatusDistribution() {
        List<StatusDistribution> list = dashboardMapper.getStatusDistribution();
        if (list != null) {
            for (StatusDistribution status : list) {
                if (status.getName() != null) {
                    String cleanName = status.getName().replaceAll("^[\\d\\.\\s、]+", "");
                    status.setName(cleanName);
                }
            }
        }
        return list;
    }

    @Override
    public RepairStats getRepairStats() {
        List<Map<String, Object>> statsList = dashboardMapper.getRepairStats();
        RepairStats result = new RepairStats();
        if (statsList != null && !statsList.isEmpty()) {
            List<String> labels = new ArrayList<>();
            List<Integer> repairCounts = new ArrayList<>();
            List<Integer> completedCounts = new ArrayList<>();
            for (Map<String, Object> item : statsList) {
                labels.add((String) item.get("date"));
                repairCounts.add(((Number) item.get("repairCount")).intValue());
                completedCounts.add(((Number) item.get("completedCount")).intValue());
            }
            result.setLabels(labels);
            result.setRepairCounts(repairCounts);
            result.setCompletedCounts(completedCounts);
        } else {
            result.setLabels(new ArrayList<>());
            result.setRepairCounts(new ArrayList<>());
            result.setCompletedCounts(new ArrayList<>());
        }
        return result;
    }

    @Override
    public InventoryTrend getInventoryTrend() {
        List<Map<String, Object>> trendList = dashboardMapper.getInventoryTrend();
        InventoryTrend result = new InventoryTrend();
        if (trendList != null && !trendList.isEmpty()) {
            List<String> labels = new ArrayList<>();
            List<Integer> values = new ArrayList<>();
            for (Map<String, Object> item : trendList) {
                labels.add((String) item.get("month"));
                values.add(((Number) item.get("count")).intValue());
            }
            result.setLabels(labels);
            result.setValues(values);
        } else {
            result.setLabels(new ArrayList<>());
            result.setValues(new ArrayList<>());
        }
        return result;
    }

    @Override
    public List<StatusDistribution> getCategoryDistribution() {
        return dashboardMapper.getCategoryDistribution();
    }
}