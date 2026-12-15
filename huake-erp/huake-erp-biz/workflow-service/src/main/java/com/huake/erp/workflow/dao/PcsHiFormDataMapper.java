package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsHiFormData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-03-06
 */
@Mapper
public interface PcsHiFormDataMapper extends BaseMapper<PcsHiFormData> {

    void batchInsert(@Param("list") List<PcsHiFormData> list);

}
