package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import com.huake.erp.model.workflow.vo.dto.PcsDeProcInstVo;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsDeProcInstMapper extends BaseMapper<PcsDeProcInst> {

    /**
     * 查询流程实例（含BPMN）
     *
     * @param id 实例ID
     * @return 实例对象
     */
    PcsDeProcInstVo getWithBpmn(Long id);
}

