package com.skillshare.controller;


import com.skillshare.dto.Result;
import com.skillshare.entity.SkillCategory;
import com.skillshare.service.ISkillCategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 技能分类 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/skill-category")
public class SkillCategoryController {

    @Resource
    private ISkillCategoryService skillCategoryService;

    /**
     * 查询技能分类列表
     * @return 技能分类列表
     */
    @GetMapping("/list")
    public Result querySkillCategoryList() {
        List<SkillCategory> list = skillCategoryService
                .query().orderByAsc("sort").list();
        return Result.ok(list);
    }
}
