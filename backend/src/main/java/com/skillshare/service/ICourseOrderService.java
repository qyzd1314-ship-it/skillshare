package com.skillshare.service;

import com.skillshare.dto.Result;
import com.skillshare.entity.CourseOrder;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 课程订单 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface ICourseOrderService extends IService<CourseOrder> {

    Result flashCourse(Long courseId);

    /**
     * 普通课程下单（同步落库，不走秒杀脚本/Stream）
     */
    Result buyCourse(Long courseId);

    void createCourseOrder(CourseOrder courseOrder);

    /**
     * 支付订单（当前实现：钱包余额支付）
     * @param orderId 订单id
     * @param payType 支付方式 1-余额支付
     */
    Result payOrder(Long orderId, Integer payType);

    /**
     * 取消未支付订单（用户主动取消）
     */
    Result cancelUnpaidOrder(Long orderId);

    /**
     * 退款已支付订单（当前实现：钱包原路退回）
     */
    Result refundPaidOrder(Long orderId);

    /**
     * 系统自动取消超时未支付订单（定时任务调用）
     */
    void cancelTimeoutUnpaidOrder(Long orderId);

    /**
     * 查询当前用户的订单列表（分页）
     */
    Result queryMyOrders(Integer current, Integer pageSize, Integer status);

    /**
     * 查询订单详情（仅允许本人查看）
     */
    Result queryOrderDetail(Long orderId);

    /**
     * 学员端：我的订单状态概览（各状态数量）
     */
    Result myOrderOverview();
}
