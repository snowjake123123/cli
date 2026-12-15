package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.SaleQuotaEditRecord;
import com.huake.erp.report.vo.req.quota.SaleQuotaReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SaleQuotaEditRecordMapper extends BaseMapper<SaleQuotaEditRecord> {
    Page<SaleQuotaEditRecord> queryPage(@Param("query") SaleQuotaReqVo reqVo, Page<SaleQuotaEditRecord> page);
}
