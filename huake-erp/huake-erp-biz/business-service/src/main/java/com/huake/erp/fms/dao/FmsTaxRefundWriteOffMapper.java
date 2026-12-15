package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundWriteOff;
import com.huake.erp.fms.declaration.vo.req.ArrivalDetailReqVo;
import com.huake.erp.fms.declaration.vo.resp.ArrivalDetailRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 财务退税申报批次核销流水表数据访问层。
 */
@Mapper
public interface FmsTaxRefundWriteOffMapper extends BaseMapper<FmsTaxRefundWriteOff> {

    Page<ArrivalDetailRespVo> findArrivalPage(@Param("page") Page<ArrivalDetailRespVo> page,
                                              @Param("req") ArrivalDetailReqVo req);
}
