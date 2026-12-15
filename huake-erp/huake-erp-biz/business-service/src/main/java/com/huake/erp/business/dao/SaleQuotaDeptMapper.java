package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.SaleQuotaDept;
import com.huake.erp.business.vo.req.SaleQuotaDeptReqVo;
import com.huake.erp.report.vo.req.quota.SaleQuotaStatisticsReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SaleQuotaDeptMapper extends BaseMapper<SaleQuotaDept> {
    List<SaleQuotaDept> queryList(@Param("companyQuotaId") Long companyQuotaId,
                                  @Param("year") Integer year,
                                  @Param("isNewVs") boolean isNewVs);

    Page<SaleQuotaDept> queryLeafs(Page<SaleQuotaDept> saleQuotaDeptPage,
                                   @Param("reqVo") SaleQuotaStatisticsReqVo pageVO,
                                   @Param("versionId") Long versionId);

    List<SaleQuotaDept> queryLatestPerYearDeptQuotaList(@Param("deptIds") List<Long> deptIds,
                                                        @Param("versionId") Long versionId);

    SaleQuotaDept getLastSaleQuotaDeptByDeptId(@Param("reqVo") SaleQuotaDeptReqVo reqVo);

    List<SaleQuotaDept> queryFirstDeptQuota(@Param("companyId") Long companyId);

    List<SaleQuotaDept> querySubDepts(@Param("deptIds") List<Long> deptIds,
                                      @Param("companyId") Long companyId);

    List<Long> querySubDeptIds(@Param("deptId") Long deptId,
                               @Param("companyId") Long companyId);

    List<SaleQuotaDept> querySubList(@Param("deptId") Long deptId,
                                     @Param("companyId") Long companyId);

    List<SaleQuotaDept> getParentDepts(@Param("deptIds") List<Long> deptIds,
                                       @Param("year") Integer year,
                                       @Param("versionId") Long versionId);

    /** 查询历史修正涉及的当前版本部门目标。 */
    @InterceptorIgnore(tenantLine = "true")
    List<SaleQuotaDept> selectMigrationDeptRows(@Param("orgId") Long orgId,
                                                @Param("year") Integer year,
                                                @Param("companyQuotaId") Long companyQuotaId,
                                                @Param("deptIds") List<Long> deptIds);

    /** 批量更新历史修正后的部门派生字段。 */
    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateMigrationDerived(@Param("rows") List<SaleQuotaDept> rows);
}
