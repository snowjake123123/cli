package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.EdmMailTrace;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author xiaokang
 * @since 2024-07-19
 */
@Mapper
public interface EdmMailTraceMapper extends BaseMapper<EdmMailTrace> {


    @InterceptorIgnore(tenantLine = "true")
    void saveRecord(@Param("record") EdmMailTrace edmMailTrace);

    @InterceptorIgnore(tenantLine = "true")
    List<EdmMailTrace> getRecordBySendId(@Param("sendId") Long sendId);
}

