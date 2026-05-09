package com.skillshare.service;

import com.skillshare.dto.Result;
import com.skillshare.entity.Talent;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 技能达人/导师 服务类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface ITalentService extends IService<Talent> {

    Result queryById(Long id);

    /**
     * 新增导师（包含写入 Redis GEO）
     */
    Result create(Talent talent);

    Result update(Talent talent);

    Result queryTalentByType(Integer typeId, Integer current, Double x, Double y);

    /**
     * 智能推荐导师：在分类内按（评分+订单+好评率）综合得分排序；有坐标时会融合距离。
     */
    Result recommendTalents(Integer typeId, Integer current, Double x, Double y);
}
