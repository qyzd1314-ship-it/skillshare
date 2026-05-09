package com.skillshare.controller;


import com.skillshare.dto.Result;
import com.skillshare.service.ICourseOrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * <p>
 * 课程订单 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/course-order")
public class CourseOrderController {

    @Resource
    private ICourseOrderService courseOrderService;

    /**
     * 限时特惠课程下单
     * @param courseId 课程id
     * @return 订单id
     */
    @PostMapping("flash/{courseId}")
    public Result flashCourse(@PathVariable("courseId") Long courseId) {
        return courseOrderService.flashCourse(courseId);
    }

    /**
     * 普通课程下单（同步落库）
     */
    @PostMapping("buy/{courseId}")
    public Result buy(@PathVariable("courseId") Long courseId) {
        return courseOrderService.buyCourse(courseId);
    }

    /**
     * 支付订单
     * @param orderId 订单id
     * @param payType 支付方式 1-余额支付
     */
    @PostMapping("pay/{orderId}")
    public Result pay(@PathVariable("orderId") Long orderId,
                      @RequestParam(value = "payType", defaultValue = "1") Integer payType) {
        return courseOrderService.payOrder(orderId, payType);
    }

    /**
     * 取消未支付订单（用户主动取消）
     */
    @PostMapping("cancel/{orderId}")
    public Result cancel(@PathVariable("orderId") Long orderId) {
        return courseOrderService.cancelUnpaidOrder(orderId);
    }

    /**
     * 退款已支付订单
     */
    @PostMapping("refund/{orderId}")
    public Result refund(@PathVariable("orderId") Long orderId) {
        return courseOrderService.refundPaidOrder(orderId);
    }

    /**
     * 我的订单（分页）
     */
    @GetMapping("my")
    public Result myOrders(@RequestParam(value = "current", defaultValue = "1") Integer current,
                           @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
                           @RequestParam(value = "status", required = false) Integer status) {
        return courseOrderService.queryMyOrders(current, pageSize, status);
    }

    /**
     * 订单详情
     */
    @GetMapping("{orderId}")
    public Result detail(@PathVariable("orderId") Long orderId) {
        return courseOrderService.queryOrderDetail(orderId);
    }

    /**
     * 学员端：我的订单概览（各状态数量）
     */
    @GetMapping("my/overview")
    public Result overview() {
        return courseOrderService.myOrderOverview();
    }
}
