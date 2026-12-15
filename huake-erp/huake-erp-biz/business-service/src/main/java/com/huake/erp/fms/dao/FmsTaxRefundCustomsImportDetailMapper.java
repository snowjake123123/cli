package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsImportDetail;
import com.huake.erp.fms.customs.vo.req.CustomsImportDetailPageReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 电子报关单导入结果数据访问层。
 */
@Mapper
public interface FmsTaxRefundCustomsImportDetailMapper extends com.baomidou.mybatisplus.core.mapper.BaseMapper<FmsTaxRefundCustomsImportDetail> {
    Page<FmsTaxRefundCustomsImportDetail> findPage(@Param("req") CustomsImportDetailPageReqVo req, Page<FmsTaxRefundCustomsImportDetail> page);
}
