package com.skillshare.utils;

import com.skillshare.entity.Talent;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static com.skillshare.utils.SystemConstants.*;

/**
 * 导师推荐工具类
 * 基于多维度评分算法实现导师排序推荐
 */
@Component
public class TalentRecommendUtil {

    /**
     * 计算导师综合评分
     * 评分维度：
     * 1. 平均评分（40%）
     * 2. 订单数量（30%）
     * 3. 好评率（30%）
     *
     * @param talent 导师信息
     * @return 综合评分（0-100）
     */
    public double calculateScore(Talent talent) {
        if (talent == null) {
            return 0.0;
        }

        // 评分维度（0-5分映射到0-100）
        double ratingScore = (talent.getAvgRating() != null ? talent.getAvgRating() : 0) * 20;

        // 订单数量维度（使用对数函数平滑处理，假设100单为满分）
        double orderCount = talent.getOrderCount() != null ? talent.getOrderCount() : 0;
        double orderScore = Math.min(100, Math.log10(orderCount + 1) * 50);

        // 好评率维度（直接百分比）
        double goodRate = talent.getGoodRate() != null ? talent.getGoodRate() : 0;
        double goodRateScore = goodRate;

        // 加权计算综合评分
        double totalScore = ratingScore * TALENT_SCORE_WEIGHT_RATING
                + orderScore * TALENT_SCORE_WEIGHT_ORDERS
                + goodRateScore * TALENT_SCORE_WEIGHT_GOOD_RATE;

        return Math.round(totalScore * 100.0) / 100.0; // 保留两位小数
    }

    /**
     * 对导师列表进行排序推荐
     *
     * @param talents 导师列表
     * @return 排序后的导师列表
     */
    public List<Talent> sortTalents(List<Talent> talents) {
        if (talents == null || talents.isEmpty()) {
            return talents;
        }

        return talents.stream()
                .sorted(Comparator.comparingDouble(this::calculateScore).reversed())
                .collect(Collectors.toList());
    }

    /**
     * 获取指定数量的推荐导师
     *
     * @param talents 导师列表
     * @param limit   限制数量
     * @return 推荐导师列表
     */
    public List<Talent> getTopTalents(List<Talent> talents, int limit) {
        List<Talent> sortedTalents = sortTalents(talents);
        return sortedTalents.stream()
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * 根据距离和评分综合排序（附近推荐）
     *
     * @param talents 导师列表（已包含距离信息）
     * @return 排序后的导师列表
     */
    public List<Talent> sortTalentsByDistanceAndScore(List<Talent> talents) {
        if (talents == null || talents.isEmpty()) {
            return talents;
        }

        return talents.stream()
                .sorted((t1, t2) -> {
                    double score1 = calculateCombinedScore(t1);
                    double score2 = calculateCombinedScore(t2);
                    return Double.compare(score2, score1);
                })
                .collect(Collectors.toList());
    }

    /**
     * 计算距离和评分的综合得分
     * 距离越近得分越高，评分越高得分越高
     */
    private double calculateCombinedScore(Talent talent) {
        double score = calculateScore(talent);
        double distance = talent.getDistance() != null ? talent.getDistance() : Double.MAX_VALUE;

        // 距离得分（距离越近得分越高，5km内满分，超过50km得0分）
        double distanceScore;
        if (distance <= 0) {
            distanceScore = 100;
        } else if (distance >= 50000) {
            distanceScore = 0;
        } else {
            distanceScore = (1 - distance / 50000) * 100;
        }

        // 综合得分：评分占70%，距离占30%
        return score * 0.7 + distanceScore * 0.3;
    }

    /**
     * 获取导师等级标签
     *
     * @param score 综合评分
     * @return 等级标签
     */
    public String getTalentLevelTag(double score) {
        if (score >= 90) {
            return "金牌导师";
        } else if (score >= 80) {
            return "银牌导师";
        } else if (score >= 70) {
            return "铜牌导师";
        } else if (score >= 60) {
            return "认证导师";
        } else {
            return "新晋导师";
        }
    }

    /**
     * 获取导师等级颜色（用于前端展示）
     *
     * @param score 综合评分
     * @return 颜色代码
     */
    public String getTalentLevelColor(double score) {
        if (score >= 90) {
            return "#FFD700"; // 金色
        } else if (score >= 80) {
            return "#C0C0C0"; // 银色
        } else if (score >= 70) {
            return "#CD7F32"; // 铜色
        } else if (score >= 60) {
            return "#52c41a"; // 绿色
        } else {
            return "#1890ff"; // 蓝色
        }
    }
}
