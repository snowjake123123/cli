package com.huake.erp.edm.clue.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bo.dto.BoClueOperateLogReqDto;
import com.huake.erp.bo.entity.BoClueOperateLog;
import com.huake.erp.bo.entity.BoClueOperateRecord;
import com.huake.erp.bo.vo.BoClueOperateLogVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: rex
 * @Description: 线索日志表 Dao
 * @Date: 2025-03-05
 */
@Mapper
public interface BoClueOperateLogMapper extends BaseMapper<BoClueOperateLog> {

    Page<BoClueOperateLogVo> selectPageList(Page<BoClueOperateRecord> page, @Param("reqDto") BoClueOperateLogReqDto reqDto);

    void insertBatch(@Param("records") List<BoClueOperateLog> records);

    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    List<DownListVo> getClueFunnelOperateType(@Param("reqDto") BoClueOperateLogReqDto reqDto);

    @DataScope(tableAlias = {"base", "base"}, tableColumn = {"create_by", "owner_by"})
    List<DownListVo> getClueoFunnelPerateBy(@Param("reqDto") BoClueOperateLogReqDto reqDto);
}
