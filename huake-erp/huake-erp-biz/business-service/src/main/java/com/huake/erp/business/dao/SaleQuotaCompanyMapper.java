package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.SaleQuotaCompany;
import com.huake.erp.business.vo.resp.SaleQuotaVersionVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SaleQuotaCompanyMapper extends BaseMapper<SaleQuotaCompany> {
    Page<SaleQuotaVersionVo> queryVersion(@Param("year") Integer year,
                                          @Param("orgId") Long orgId,
                                          Page<SaleQuotaVersionVo> page);

    List<Integer> year(@Param("orgId") Long orgId);

    /**
     * 查询公司级目标列表,每个年度都取最新的版本
     */
    List<SaleQuotaCompany> queryLatestPerYearCompanyQuotaList(@Param("years") List<Integer> years,
                                                              @Param("orgId") Long orgId);

    Page<Integer> queryYears(Page<Integer> integerPage,
                             @Param("orgId") Long orgId);

    /** 查询组织年度的最新目标版本。 */
    @InterceptorIgnore(tenantLine = "true")
    SaleQuotaCompany selectMigrationLatest(@Param("orgId") Long orgId,
                                           @Param("year") Integer year);

}
