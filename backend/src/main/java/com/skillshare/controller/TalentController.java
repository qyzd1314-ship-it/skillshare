package com.skillshare.controller;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillshare.dto.Result;
import com.skillshare.entity.Talent;
import com.skillshare.service.ITalentService;
import com.skillshare.utils.SystemConstants;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * <p>
 * 技能达人/导师 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/talent")
public class TalentController {

    @Resource
    public ITalentService talentService;

    /**
     * 根据id查询导师信息
     * @param id 导师id
     * @return 导师详情数据
     */
    @GetMapping("/{id}")
    public Result queryTalentById(@PathVariable("id") Long id) {
        return talentService.queryById(id);
    }

    /**
     * 新增导师信息
     * @param talent 导师数据
     * @return 导师id
     */
    @PostMapping
    public Result saveTalent(@RequestBody Talent talent) {
        return talentService.create(talent);
    }

    /**
     * 更新导师信息
     * @param talent 导师数据
     * @return 无
     */
    @PutMapping
    public Result updateTalent(@RequestBody Talent talent) {
        return talentService.update(talent);
    }

    /**
     * 根据技能分类分页查询导师信息
     * @param typeId 技能分类
     * @param current 页码
     * @param x 经度
     * @param y 纬度
     * @return 导师列表
     */
    @GetMapping("/of/type")
    public Result queryTalentByType(
            @RequestParam("typeId") Integer typeId,
            @RequestParam(value = "current", defaultValue = "1") Integer current,
            @RequestParam(value = "x", required = false) Double x,
            @RequestParam(value = "y", required = false) Double y
    ) {
        return talentService.queryTalentByType(typeId, current, x, y);
    }

    /**
     * 智能推荐导师（综合评分排序；有坐标时融合距离）
     */
    @GetMapping("/recommend")
    public Result recommend(
            @RequestParam("typeId") Integer typeId,
            @RequestParam(value = "current", defaultValue = "1") Integer current,
            @RequestParam(value = "x", required = false) Double x,
            @RequestParam(value = "y", required = false) Double y
    ) {
        return talentService.recommendTalents(typeId, current, x, y);
    }

    /**
     * 根据导师名称关键字分页查询导师信息
     * @param name 导师名称关键字
     * @param current 页码
     * @return 导师列表
     */
    @GetMapping("/of/name")
    public Result queryTalentByName(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "current", defaultValue = "1") Integer current
    ) {
        // 根据类型分页查询
        Page<Talent> page = talentService.query()
                .like(StrUtil.isNotBlank(name), "name", name)
                .page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        // 返回数据
        return Result.ok(page.getRecords());
    }
}
