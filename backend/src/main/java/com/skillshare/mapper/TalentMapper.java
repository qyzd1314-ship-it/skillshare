package com.skillshare.mapper;

import com.skillshare.entity.Talent;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 技能达人/导师 Mapper 接口
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface TalentMapper extends BaseMapper<Talent> {

    /**
     * Query talents with aggregated stats for recommendation & sorting.
     * Keeps the incoming order by FIELD(t.id, ...).
     */
    @Select({
            "<script>",
            "SELECT t.*,",
            "       IFNULL(r.avg_rating, 0) AS avg_rating,",
            "       IFNULL(r.good_rate, 0) AS good_rate,",
            "       IFNULL(o.order_count, 0) AS order_count",
            "FROM tb_talent t",
            "LEFT JOIN (",
            "    SELECT talent_id,",
            "           AVG(rating) AS avg_rating,",
            "           SUM(CASE WHEN rating &gt;= 4 THEN 1 ELSE 0 END) / COUNT(*) AS good_rate",
            "    FROM tb_course_review",
            "    GROUP BY talent_id",
            ") r ON r.talent_id = t.id",
            "LEFT JOIN (",
            "    SELECT c.talent_id AS talent_id, COUNT(*) AS order_count",
            "    FROM tb_course_order co",
            "    JOIN tb_course c ON co.course_id = c.id",
            "    WHERE co.status IN (2, 3, 5)",
            "    GROUP BY c.talent_id",
            ") o ON o.talent_id = t.id",
            "WHERE t.id IN",
            "  <foreach collection='ids' item='id' open='(' separator=',' close=')'>",
            "    #{id}",
            "  </foreach>",
            "ORDER BY FIELD(t.id,",
            "  <foreach collection='ids' item='id' separator=','>",
            "    #{id}",
            "  </foreach>",
            ")",
            "</script>"
    })
    List<Talent> selectTalentsWithStatsByIds(@Param("ids") List<Long> ids);

}
