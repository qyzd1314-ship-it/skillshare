package com.skillshare.controller;


import com.skillshare.dto.Result;
import com.skillshare.entity.Showcase;
import com.skillshare.service.IShowcaseService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * <p>
 * 学习心得/案例展示 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/showcase")
public class ShowcaseController {

    @Resource
    private IShowcaseService showcaseService;

    /**
     * 首页热门学习心得
     * @param current 页码
     * @return 学习心得列表
     */
    @GetMapping("/hot")
    public Result queryHotShowcase(@RequestParam(value = "current", defaultValue = "1") Integer current) {
        return showcaseService.queryHotShowcase(current);
    }

    /**
     * 学习心得详情
     * @param id 学习心得id
     * @return 学习心得详情
     */
    @GetMapping("/{id}")
    public Result queryShowcaseById(@PathVariable("id") Long id) {
        return showcaseService.queryShowcaseById(id);
    }

    /**
     * 点赞学习心得
     * @param id 学习心得id
     * @return 无
     */
    @PutMapping("/like/{id}")
    public Result likeShowcase(@PathVariable("id") Long id) {
        return showcaseService.likeShowcase(id);
    }

    /**
     * 查询学习心得的点赞用户列表
     * @param id 学习心得id
     * @return 点赞用户列表
     */
    @GetMapping("/likes/{id}")
    public Result queryShowcaseLikes(@PathVariable("id") Long id) {
        return showcaseService.queryShowcaseLikes(id);
    }

    /**
     * 保存学习心得
     * @param showcase 学习心得信息
     * @return 学习心得id
     */
    @PostMapping
    public Result saveShowcase(@RequestBody Showcase showcase) {
        return showcaseService.saveShowcase(showcase);
    }

    @GetMapping("/my")
    public Result queryMyShowcase(@RequestParam(value = "current", defaultValue = "1") Integer current) {
        return showcaseService.queryMyShowcase(current);
    }

    /**
     * 查询关注的人发布的学习心得
     * @param max 时间戳
     * @param offset 偏移量
     * @return 学习心得列表
     */
    @GetMapping("/of/follow")
    public Result queryShowcaseOfFollow(
            @RequestParam("lastId") Long max,
            @RequestParam(value = "offset", defaultValue = "0") Integer offset) {
        return showcaseService.queryShowcaseOfFollow(max, offset);
    }
}
