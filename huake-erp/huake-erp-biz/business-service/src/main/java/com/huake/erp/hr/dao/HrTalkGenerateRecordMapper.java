package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrTalkGenerateRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 面谈自动生成记录 Mapper
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Mapper
public interface HrTalkGenerateRecordMapper extends BaseMapper<HrTalkGenerateRecord> {

    /**
     * 批量插入尝试标记；唯一键冲突保留原行，调用方按预生成ID确认实际领取结果。
     *
     * @param records 尝试记录，租户与组织由生成上下文提供
     * @return 数据库影响行数，不用于判断领取归属
     */
    int insertAttempts(@Param("list") List<HrTalkGenerateRecord> records);
}
