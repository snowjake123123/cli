package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrOperationRecord;
import com.huake.erp.hr.vo.req.HrLevelRecordReqVo;
import com.huake.erp.hr.vo.req.HrOperationRecordReqVo;
import com.huake.erp.hr.vo.req.HrPostRecordReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * HR操作记录 Mapper
 *
 * @author lwk
 * @since 2026-05-29
 */
@Mapper
public interface HrOperationRecordMapper extends BaseMapper<HrOperationRecord> {

    /**
     * 批量新增
     *
     * @param batch 需要新增的数据
     */
    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("batch") List<HrOperationRecord> batch);

    Page<HrOperationRecord> getPage(Page<HrOperationRecord> page, @Param("reqVo") HrOperationRecordReqVo reqVo);

    Page<HrOperationRecord> getPostPage(Page<HrOperationRecord> page, @Param("reqVo") HrPostRecordReqVo reqVo);

    Page<HrOperationRecord> getLevelPage(Page<HrOperationRecord> page, @Param("reqVo") HrLevelRecordReqVo reqVo);
}
