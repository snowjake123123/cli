package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizOrderChangeRecord;
import com.huake.erp.business.vo.BizOrderChangeBatchReqVo;
import com.huake.erp.business.vo.req.BizOrderChangeReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 业务单据状态变更记录
 *
 * @author xiaokang
 * @since 2024-12-04
 */
@Mapper
public interface BizOrderChangeRecordMapper extends BaseMapper<BizOrderChangeRecord> {

    Page<BizOrderChangeRecord> getChangeRecord(Page<BizOrderChangeRecord> page, @Param("condition") BizOrderChangeReqVo reqVo);

    List<BizOrderChangeRecord> getTraceRecord(@Param("dataId") Long dataId);

    Page<BizOrderChangeRecord> getChangeRecordNew(Page<BizOrderChangeRecord> page, @Param("condition") BizOrderChangeBatchReqVo reqVo);

    List<Long> getDeletedRecordDataIds(@Param("sourceType") Integer sourceType, @Param("orgId") Long orgId,
                                       @Param("dataIds") List<Long> dataIds);
}

