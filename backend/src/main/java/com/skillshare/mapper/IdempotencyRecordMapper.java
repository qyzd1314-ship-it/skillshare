package com.skillshare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.skillshare.entity.IdempotencyRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

public interface IdempotencyRecordMapper extends BaseMapper<IdempotencyRecord> {

    @Insert("INSERT IGNORE INTO tb_idempotency_record (idem_key, biz_type) VALUES (#{idemKey}, #{bizType})")
    int insertIgnore(@Param("idemKey") String idemKey, @Param("bizType") String bizType);
}
