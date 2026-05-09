package com.skillshare.mapper;

import com.skillshare.entity.Course;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import com.skillshare.dto.CourseSearchItemDTO;
import com.skillshare.dto.FlashCourseListItemDTO;

/**
 * <p>
 * 课程/服务 Mapper 接口
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface CourseMapper extends BaseMapper<Course> {

    /**
     * 查询导师的课程列表
     *
     * @param talentId 导师ID
     * @return 课程列表
     */
    @Select("SELECT * FROM tb_course WHERE talent_id = #{talentId} AND status = 1")
    List<Course> queryCourseOfTalent(@Param("talentId") Long talentId);

    @Select("SELECT c.* FROM tb_course c JOIN tb_user_course uc ON uc.course_id = c.id WHERE uc.user_id = #{userId} ORDER BY uc.create_time DESC LIMIT #{offset}, #{size}")
    List<Course> queryMyPurchasedCourses(@Param("userId") Long userId, @Param("offset") int offset, @Param("size") int size);

    @Select({
            "<script>",
            "SELECT",
            "  c.id AS course_id,",
            "  c.talent_id AS talent_id,",
            "  t.name AS talent_name,",
            "  c.title AS title,",
            "  c.sub_title AS sub_title,",
            "  c.course_type AS course_type,",
            "  c.price AS price,",
            "  c.original_price AS original_price",
            "FROM tb_course c",
            "JOIN tb_talent t ON t.id = c.talent_id",
            "WHERE c.status = 1",
            "  <if test='keyword != null and keyword != \"\"'>",
            "    AND (c.title LIKE CONCAT('%', #{keyword}, '%') OR c.sub_title LIKE CONCAT('%', #{keyword}, '%'))",
            "  </if>",
            "  <if test='typeId != null'>",
            "    AND t.type_id = #{typeId}",
            "  </if>",
            "  <if test='courseType != null'>",
            "    AND c.course_type = #{courseType}",
            "  </if>",
            "ORDER BY c.update_time DESC, c.id DESC",
            "LIMIT #{offset}, #{size}",
            "</script>"
    })
    List<CourseSearchItemDTO> searchCourses(@Param("keyword") String keyword,
                                            @Param("typeId") Long typeId,
                                            @Param("courseType") Integer courseType,
                                            @Param("offset") int offset,
                                            @Param("size") int size);

    @Select({
            "<script>",
            "SELECT COUNT(1)",
            "FROM tb_course c",
            "JOIN tb_talent t ON t.id = c.talent_id",
            "WHERE c.status = 1",
            "  <if test='keyword != null and keyword != \"\"'>",
            "    AND (c.title LIKE CONCAT('%', #{keyword}, '%') OR c.sub_title LIKE CONCAT('%', #{keyword}, '%'))",
            "  </if>",
            "  <if test='typeId != null'>",
            "    AND t.type_id = #{typeId}",
            "  </if>",
            "  <if test='courseType != null'>",
            "    AND c.course_type = #{courseType}",
            "  </if>",
            "</script>"
    })
    Long countSearchCourses(@Param("keyword") String keyword,
                            @Param("typeId") Long typeId,
                            @Param("courseType") Integer courseType);

    @Select({
            "<script>",
            "SELECT",
            "  c.id AS course_id,",
            "  c.talent_id AS talent_id,",
            "  t.name AS talent_name,",
            "  c.title AS title,",
            "  c.sub_title AS sub_title,",
            "  c.course_type AS course_type,",
            "  c.price AS price,",
            "  c.original_price AS original_price,",
            "  fc.stock AS db_stock,",
            "  fc.begin_time AS begin_time,",
            "  fc.end_time AS end_time",
            "FROM tb_flash_course fc",
            "JOIN tb_course c ON c.id = fc.course_id",
            "JOIN tb_talent t ON t.id = c.talent_id",
            "WHERE c.status = 1",
            "  <if test='status != null and status != \"\" and status != \"all\"'>",
            "    <choose>",
            "      <when test='status == \"upcoming\"'>",
            "        AND fc.begin_time &gt; #{now}",
            "      </when>",
            "      <when test='status == \"ongoing\"'>",
            "        AND fc.begin_time &lt;= #{now} AND fc.end_time &gt;= #{now}",
            "      </when>",
            "      <when test='status == \"ended\"'>",
            "        AND fc.end_time &lt; #{now}",
            "      </when>",
            "    </choose>",
            "  </if>",
            "ORDER BY fc.begin_time ASC, fc.course_id DESC",
            "LIMIT #{offset}, #{size}",
            "</script>"
    })
    List<FlashCourseListItemDTO> listFlashCourses(@Param("status") String status,
                                                  @Param("now") java.time.LocalDateTime now,
                                                  @Param("offset") int offset,
                                                  @Param("size") int size);

    @Select({
            "<script>",
            "SELECT COUNT(1)",
            "FROM tb_flash_course fc",
            "JOIN tb_course c ON c.id = fc.course_id",
            "JOIN tb_talent t ON t.id = c.talent_id",
            "WHERE c.status = 1",
            "  <if test='status != null and status != \"\" and status != \"all\"'>",
            "    <choose>",
            "      <when test='status == \"upcoming\"'>",
            "        AND fc.begin_time &gt; #{now}",
            "      </when>",
            "      <when test='status == \"ongoing\"'>",
            "        AND fc.begin_time &lt;= #{now} AND fc.end_time &gt;= #{now}",
            "      </when>",
            "      <when test='status == \"ended\"'>",
            "        AND fc.end_time &lt; #{now}",
            "      </when>",
            "    </choose>",
            "  </if>",
            "</script>"
    })
    Long countFlashCourses(@Param("status") String status,
                           @Param("now") java.time.LocalDateTime now);
}
