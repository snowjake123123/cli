package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsRuAssignee;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsRuAssigneeMapper extends BaseMapper<PcsRuAssignee> {

    /**
     * 根据表单id列表查询已完成的任务
     *
     * @param formIdList 表单id列表
     * @param userId     用户id
     * @return 已完成的任务列表
     */
    List<PcsRuAssignee> selectEnabledListByFormIdList(@Param("formIdList") List<Long> formIdList, @Param("userId") Long userId);
}

