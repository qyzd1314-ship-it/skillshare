package com.skillshare.service;

import com.skillshare.dto.Result;
import com.skillshare.entity.Showcase;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 学习心得/案例展示 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface IShowcaseService extends IService<Showcase> {

    Result queryHotShowcase(Integer current);

    Result queryShowcaseById(Long id);

    Result likeShowcase(Long id);

    Result queryShowcaseLikes(Long id);

    Result saveShowcase(Showcase showcase);

    Result queryShowcaseOfFollow(Long max, Integer offset);

    Result queryMyShowcase(Integer current);
}
