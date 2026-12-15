package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationBatch;
import com.huake.erp.fms.declaration.vo.req.DeclarationBatchPageReqVo;
import com.huake.erp.fms.declaration.vo.resp.DeclarationBatchRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 财务退税申报批次主表数据访问层。
 */
@Mapper
public interface FmsTaxRefundDeclarationBatchMapper extends BaseMapper<FmsTaxRefundDeclarationBatch> {

    @AccessControl
    Page<DeclarationBatchRespVo> findPage(@Param("req") DeclarationBatchPageReqVo req, Page<DeclarationBatchRespVo> page);

    /**
     * 申报人动态漏斗，筛选条件与列表一致
     *
     * @param req  列表查询参数
     * @param page 分页数据
     * @return 申报人漏斗数据
     */
    @AccessControl
    Page<DownListVo> declarationNameFunnel(@Param("req") DeclarationBatchPageReqVo req, Page<DownListVo> page);

    FmsTaxRefundDeclarationBatch selectByIdAndOrg(@Param("orgId") Long orgId, @Param("id") Long id);

    FmsTaxRefundDeclarationBatch selectByPeriodAndSeq(@Param("orgId") Long orgId, @Param("taxPeriod") String taxPeriod,
                                                      @Param("batchSeq") String batchSeq);

    /**
     * 核销后累加批次实际到账总额，并按容差0.01口径重判到账状态（0未到账、1部分到账、2全部到账）
     *
     * @param orgId   组织ID
     * @param batchId 批次ID
     * @param total   本次核销合计金额
     * @return 影响行数
     */
    int increaseActualReceived(@Param("orgId") Long orgId, @Param("batchId") Long batchId,
                               @Param("total") BigDecimal total);

    /**
     * 核销流水删除后反向冲减批次实际到账总额，并按同一容差0.01口径重判到账状态
     *
     * @param orgId   组织ID
     * @param batchId 批次ID
     * @param total   本次冲减金额
     * @return 影响行数
     */
    int decreaseActualReceived(@Param("orgId") Long orgId, @Param("batchId") Long batchId,
                               @Param("total") BigDecimal total);

    /**
     * 批量物理删除批次，仅当批次当前到账状态为未到账（0）时生效，避免与核销并发时误删已到账批次。
     * 批次号受 uk_tenant_org_batch_no 唯一约束，逻辑删除的行仍占用批次号、会阻塞同批次号重新导入，
     * 故必须物理删除释放批次号（同 uk_declaration_batch 关联表的既有结论）。
     *
     * @param orgId 组织ID
     * @param ids   批次ID集合
     * @return 影响行数，不足入参数量说明存在批次不存在、已删除或到账状态已变化
     */
    int deleteUnarrivedByIds(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);
}
