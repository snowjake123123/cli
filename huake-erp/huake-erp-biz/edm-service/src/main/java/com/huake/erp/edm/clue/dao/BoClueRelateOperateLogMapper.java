package com.huake.erp.edm.clue.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bo.entity.BoClueRelateOperateLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: rex
 * @Description: 线索日志表 Dao
 * @Date: 2025-03-05
 */
@Mapper
public interface BoClueRelateOperateLogMapper extends BaseMapper<BoClueRelateOperateLog> {

    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("records") List<BoClueRelateOperateLog> records);

}
