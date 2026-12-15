package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysLogisticsTrackRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-09-04
 */
@Mapper
public interface SysLogisticsTrackRecordMapper extends BaseMapper<SysLogisticsTrackRecord> {
    List<SysLogisticsTrackRecord> queryTrackRecord(@Param("numbers") List<String> numbers);
}
