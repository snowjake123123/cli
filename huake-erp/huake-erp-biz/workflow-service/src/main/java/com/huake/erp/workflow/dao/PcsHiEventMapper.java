package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsHiEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsHiEventMapper extends BaseMapper<PcsHiEvent> {

    void batchInsert(@Param("eventList") List<PcsHiEvent> eventList);

}

