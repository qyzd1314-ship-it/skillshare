package com.skillshare.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.skillshare.dto.Result;
import com.skillshare.dto.UserDTO;
import com.skillshare.entity.CourseOrder;
import com.skillshare.entity.Showcase;
import com.skillshare.entity.ShowcaseComment;
import com.skillshare.entity.User;
import com.skillshare.mapper.CourseOrderMapper;
import com.skillshare.mapper.ShowcaseCommentMapper;
import com.skillshare.service.IShowcaseCommentService;
import com.skillshare.service.IShowcaseService;
import com.skillshare.service.IUserService;
import com.skillshare.utils.SystemConstants;
import com.skillshare.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ShowcaseCommentServiceImpl extends ServiceImpl<ShowcaseCommentMapper, ShowcaseComment> implements IShowcaseCommentService {

    @Resource
    private IUserService userService;

    @Resource
    private IShowcaseService showcaseService;

    @Resource
    private CourseOrderMapper courseOrderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result addComment(ShowcaseComment comment) {
        UserDTO user = UserHolder.getUser();
        if (user == null) {
            return Result.fail("未登录");
        }
        if (comment == null || comment.getShowcaseId() == null) {
            return Result.fail("缺少 showcaseId");
        }
        if (comment.getContent() == null || comment.getContent().trim().isEmpty()) {
            return Result.fail("评论内容不能为空");
        }

        // 评价风控：仅允许已购买该心得关联课程的用户评论
        Showcase showcase = showcaseService.getById(comment.getShowcaseId());
        if (showcase == null) {
            return Result.fail("心得不存在");
        }
        if (showcase.getCourseId() != null) {
            Integer paidCount = courseOrderMapper.selectCount(
                    Wrappers.<CourseOrder>query()
                            .eq("user_id", user.getId())
                            .eq("course_id", showcase.getCourseId())
                            .in("status",
                                    SystemConstants.ORDER_STATUS_PAID,
                                    SystemConstants.ORDER_STATUS_BOOKED,
                                    SystemConstants.ORDER_STATUS_COMPLETED)
            );
            if (paidCount == null || paidCount <= 0) {
                return Result.fail("购买后才能评价");
            }
        }

        comment.setUserId(user.getId());
        if (comment.getParentId() == null) {
            comment.setParentId(0L);
        }
        if (comment.getAnswerId() == null) {
            comment.setAnswerId(0L);
        }
        if (comment.getLiked() == null) {
            comment.setLiked(0);
        }
        if (comment.getStatus() == null) {
            comment.setStatus(0);
        }
        if (comment.getCreateTime() == null) {
            comment.setCreateTime(LocalDateTime.now());
        }
        comment.setUpdateTime(LocalDateTime.now());

        boolean saved = save(comment);
        if (!saved) {
            return Result.fail("评论失败");
        }

        // 更新心得评论数
        showcaseService.update()
                .setSql("comments = comments + 1")
                .eq("id", comment.getShowcaseId())
                .update();

        return Result.ok(comment.getId());
    }

    @Override
    public Result queryByShowcaseId(Long showcaseId, Integer current) {
        if (showcaseId == null) {
            return Result.fail("缺少 showcaseId");
        }
        int pageNo = (current == null || current < 1) ? 1 : current;
        Page<ShowcaseComment> page = query()
                .eq("showcase_id", showcaseId)
                .orderByAsc("create_time")
                .page(new Page<>(pageNo, SystemConstants.MAX_PAGE_SIZE));
        List<ShowcaseComment> records = page.getRecords();
        for (ShowcaseComment record : records) {
            User user = userService.getById(record.getUserId());
            if (user != null) {
                record.setName(user.getNickName());
                record.setIcon(user.getIcon());
            }
        }
        return Result.ok(records);
    }
}
