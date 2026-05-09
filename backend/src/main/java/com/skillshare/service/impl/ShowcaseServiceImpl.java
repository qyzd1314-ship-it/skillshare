package com.skillshare.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.skillshare.dto.Result;
import com.skillshare.dto.ScrollResult;
import com.skillshare.dto.UserDTO;
import com.skillshare.entity.CourseOrder;
import com.skillshare.entity.Course;
import com.skillshare.entity.Follow;
import com.skillshare.entity.Showcase;
import com.skillshare.entity.User;
import com.skillshare.mapper.CourseOrderMapper;
import com.skillshare.service.ICourseService;
import com.skillshare.mapper.ShowcaseMapper;
import com.skillshare.service.IFollowService;
import com.skillshare.service.IShowcaseService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.skillshare.service.IUserService;
import com.skillshare.utils.SystemConstants;
import com.skillshare.utils.UserHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.skillshare.utils.RedisConstants.FEED_KEY;
import static com.skillshare.utils.RedisConstants.SHOWCASE_LIKED_KEY;

/**
 * <p>
 * 学习心得/案例展示 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ShowcaseServiceImpl extends ServiceImpl<ShowcaseMapper, Showcase> implements IShowcaseService {

    @Resource
    private IUserService userService;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private IFollowService followService;
    @Resource
    private CourseOrderMapper courseOrderMapper;
    @Resource
    private ICourseService courseService;

    @Override
    public Result queryHotShowcase(Integer current) {
        // 根据用户查询
        Page<Showcase> page = query()
                .orderByDesc("liked")
                .page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        // 获取当前页数据
        List<Showcase> records = page.getRecords();
        // 查询用户
        records.forEach(showcase -> {
            this.queryShowcaseUser(showcase);
            this.isShowcaseLiked(showcase);
        });

        return Result.ok(records);
    }

    @Override
    public Result queryShowcaseById(Long id) {
        // 查询showcase
        Showcase showcase = getById(id);
        if (showcase == null) {
            return Result.fail("学习心得不存在");
        }
        // 查询showcase有关用户
        queryShowcaseUser(showcase);
        // 查询showcase是否被点赞
        isShowcaseLiked(showcase);
        return Result.ok(showcase);
    }

    private void isShowcaseLiked(Showcase showcase) {
        UserDTO user = UserHolder.getUser();
        if (user == null) {
            return;
        }
        // 1.获取登录用户
        Long userId = UserHolder.getUser().getId();
        // 2.判断当前登录用户是否已经点赞
        String key = SHOWCASE_LIKED_KEY + showcase.getId();
        Double score = stringRedisTemplate.opsForZSet().score(key, userId.toString());
        showcase.setIsLike(score != null);
    }

    @Override
    public Result likeShowcase(Long id) {
        // 1.获取登录用户
        Long userId = UserHolder.getUser().getId();
        // 2.判断当前登录用户是否已经点赞
        String key = SHOWCASE_LIKED_KEY + id;
        Double score = stringRedisTemplate.opsForZSet().score(key, userId.toString());
        if (score == null) {
            // 3.如果未点赞，可以点赞
            // 3.1 数据库点赞数+1
            boolean isSuccess = update().setSql("liked = liked + 1").eq("id", id).update();
            // 3.2 保存用户到Redis的set集合
            if (isSuccess) {
                stringRedisTemplate.opsForZSet().add(key, userId.toString(), System.currentTimeMillis());
            }
        } else {
            // 4.如果已点赞，取消点赞
            // 4.1 数据库点赞数-1
            boolean isSuccess = update().setSql("liked = liked - 1").eq("id", id).update();
            // 4.2 把用户从Redis的set集合移除
            if (isSuccess) {
                stringRedisTemplate.opsForZSet().remove(key, userId.toString());
            }
        }
        return Result.ok();
    }

    @Override
    public Result queryShowcaseLikes(Long id) {
        String key = SHOWCASE_LIKED_KEY + id;
        // 1.查询top5的点赞用户 zrange key 0 4
        Set<String> top5 = stringRedisTemplate.opsForZSet().range(key, 0, 4);
        if (top5 == null || top5.isEmpty()) {
            return Result.ok(Collections.emptyList());
        }
        // 2.解析出其中的用户id
        List<Long> ids = top5.stream().map(Long::valueOf).collect(Collectors.toList());
        String idStr = StrUtil.join(",", ids);
        // 3.根据用户id查询用户
        List<UserDTO> userDTOS = userService.query()
                .in("id", ids).last("ORDER BY FIELD(id," + idStr + ")").list()
                .stream()
                .map(user -> BeanUtil.copyProperties(user, UserDTO.class))
                .collect(Collectors.toList());
        // 4.返回
        return Result.ok(userDTOS);
    }

    @Override
    public Result saveShowcase(Showcase showcase) {
        // 1.获取登录用户
        UserDTO user = UserHolder.getUser();
        if (user == null) {
            return Result.fail("未登录");
        }
        if (showcase == null) {
            return Result.fail("请求体不能为空");
        }
        if (showcase.getCourseId() == null) {
            return Result.fail("缺少 courseId（仅允许对已购买课程发布心得）");
        }
        if (StrUtil.isBlank(showcase.getTitle()) || StrUtil.isBlank(showcase.getContent())) {
            return Result.fail("标题和内容不能为空");
        }

        Long courseId = showcase.getCourseId();
        // 购买校验：必须存在已支付/已预约/已完成订单
        Integer paidCount = courseOrderMapper.selectCount(
                Wrappers.<CourseOrder>query()
                        .eq("user_id", user.getId())
                        .eq("course_id", courseId)
                        .in("status",
                                SystemConstants.ORDER_STATUS_PAID,
                                SystemConstants.ORDER_STATUS_BOOKED,
                                SystemConstants.ORDER_STATUS_COMPLETED)
        );
        if (paidCount == null || paidCount <= 0) {
            return Result.fail("购买后才能发布学习心得");
        }

        // 补全导师id，避免前端传错/不传
        Course course = courseService.getById(courseId);
        if (course != null) {
            showcase.setTalentId(course.getTalentId());
        }
        showcase.setUserId(user.getId());
        if (showcase.getLiked() == null) {
            showcase.setLiked(0);
        }
        if (showcase.getComments() == null) {
            showcase.setComments(0);
        }
        if (showcase.getIsAnonymous() == null) {
            showcase.setIsAnonymous(0);
        }
        if (showcase.getCreateTime() == null) {
            showcase.setCreateTime(LocalDateTime.now());
        }
        showcase.setUpdateTime(LocalDateTime.now());
        // 2.保存学习心得
        boolean isSuccess = save(showcase);
        if (!isSuccess) {
            return Result.fail("新增学习心得失败!");
        }
        // 3.查询心得作者的所有粉丝
        List<Follow> follows = followService.query().eq("follow_user_id", user.getId()).list();
        // 4.推送心得id给所有粉丝
        for (Follow follow : follows) {
            // 4.1.获取粉丝id
            Long userId = follow.getUserId();
            // 4.2.推送
            String key = FEED_KEY + userId;
            stringRedisTemplate.opsForZSet().add(key, showcase.getId().toString(), System.currentTimeMillis());
        }
        // 5.返回id
        return Result.ok(showcase.getId());
    }

    @Override
    public Result queryMyShowcase(Integer current) {
        UserDTO user = UserHolder.getUser();
        if (user == null) {
            return Result.fail("未登录");
        }
        if (current == null || current < 1) {
            current = 1;
        }

        Page<Showcase> page = query()
                .eq("user_id", user.getId())
                .orderByDesc("create_time")
                .page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));

        List<Showcase> records = page.getRecords();
        records.forEach(showcase -> {
            this.queryShowcaseUser(showcase);
            this.isShowcaseLiked(showcase);
        });
        return Result.ok(records, page.getTotal());
    }

    @Override
    public Result queryShowcaseOfFollow(Long max, Integer offset) {
        // 1.获取当前用户
        Long userId = UserHolder.getUser().getId();
        // 2.查询收件箱 ZREVRANGEBYSCORE key Max Min LIMIT offset count
        String key = FEED_KEY + userId;
        Set<ZSetOperations.TypedTuple<String>> typedTuples = stringRedisTemplate.opsForZSet()
                .reverseRangeByScoreWithScores(key, 0, max, offset, 2);
        // 3.非空判断
        if (typedTuples == null || typedTuples.isEmpty()) {
            return Result.ok();
        }
        // 4.解析数据：showcaseId、minTime（时间戳）、offset
        List<Long> ids = new ArrayList<>(typedTuples.size());
        long minTime = 0;
        int os = 1;
        for (ZSetOperations.TypedTuple<String> tuple : typedTuples) {
            // 4.1.获取id
            ids.add(Long.valueOf(tuple.getValue()));
            // 4.2.获取分数(时间戳）
            long time = tuple.getScore().longValue();
            if (time == minTime) {
                os++;
            } else {
                minTime = time;
                os = 1;
            }
        }
        os = minTime == max ? os : os + offset;
        // 5.根据id查询showcase
        String idStr = StrUtil.join(",", ids);
        List<Showcase> showcases = query().in("id", ids).last("ORDER BY FIELD(id," + idStr + ")").list();

        for (Showcase showcase : showcases) {
            // 5.1.查询showcase有关的用户
            queryShowcaseUser(showcase);
            // 5.2.查询showcase是否被点赞
            isShowcaseLiked(showcase);
        }

        // 6.封装并返回
        ScrollResult r = new ScrollResult();
        r.setList(showcases);
        r.setOffset(os);
        r.setMinTime(minTime);

        return Result.ok(r);
    }

    private void queryShowcaseUser(Showcase showcase) {
        Long userId = showcase.getUserId();
        User user = userService.getById(userId);
        showcase.setName(user.getNickName());
        showcase.setIcon(user.getIcon());
    }
}
