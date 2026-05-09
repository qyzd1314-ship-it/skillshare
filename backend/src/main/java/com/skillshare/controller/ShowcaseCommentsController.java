package com.skillshare.controller;


import com.skillshare.dto.Result;
import com.skillshare.entity.ShowcaseComment;
import com.skillshare.service.IShowcaseCommentService;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 学习心得评论 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/showcase-comments")
public class ShowcaseCommentsController {

    private final IShowcaseCommentService showcaseCommentService;

    public ShowcaseCommentsController(IShowcaseCommentService showcaseCommentService) {
        this.showcaseCommentService = showcaseCommentService;
    }

    @PostMapping
    public Result add(@RequestBody ShowcaseComment comment) {
        return showcaseCommentService.addComment(comment);
    }

    @GetMapping("/of/showcase/{showcaseId}")
    public Result ofShowcase(
            @PathVariable("showcaseId") Long showcaseId,
            @RequestParam(value = "current", defaultValue = "1") Integer current
    ) {
        return showcaseCommentService.queryByShowcaseId(showcaseId, current);
    }
}
