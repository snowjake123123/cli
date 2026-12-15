package com.huake.erp.edm.clue.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bo.dto.BoClueOperateRecordDto;
import com.huake.erp.bo.entity.BoClueOperateRecord;
import com.huake.erp.bo.vo.BoClueOperateRecordVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: rex
 * @Description: 线索分配表 Dao
 * @Date: 2025-03-05
 */
@Mapper
public interface BoClueOperateRecordMapper extends BaseMapper<BoClueOperateRecord> {

    @DataScope(tableAlias = {"bcar", "bcar"}, tableColumn = {"create_by", "operate_by"})
    Page<BoClueOperateRecordVo> selectPageList(Page<BoClueOperateRecord> page, @Param("reqDto") BoClueOperateRecordDto reqDto);

    List<BoClueOperateRecordVo> getLatestOperateRecords(@Param("reqDto") BoClueOperateRecordDto reqDto);

    void insertBatch(@Param("records") List<BoClueOperateRecord> records);

    List<BoClueOperateRecordVo> selectClueIdLatestList(@Param("reqDto") BoClueOperateRecordDto reqDto);

    void batchCancelAllocation(@Param("info") BoClueOperateRecordDto info);

    @DataScope(tableAlias = {"bcar", "bcar"}, tableColumn = {"create_by", "operate_by"})
    List<DownListVo> getAllotByList(@Param("reqDto") BoClueOperateRecordDto reqDto);

    @DataScope(tableAlias = {"bcar", "bcar"}, tableColumn = {"create_by", "operate_by"})
    List<DownListVo> getOwnerNameList(@Param("reqDto") BoClueOperateRecordDto reqDto);

    @DataScope(tableAlias = {"bcar", "bcar"}, tableColumn = {"create_by", "operate_by"})
    List<DownListVo> getFinalOwnerNameList(@Param("reqDto") BoClueOperateRecordDto reqDto);

}
