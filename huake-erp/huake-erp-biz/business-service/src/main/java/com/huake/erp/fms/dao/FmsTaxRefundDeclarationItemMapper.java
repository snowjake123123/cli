package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationItem;
import com.huake.erp.fms.declaration.vo.req.DeclarationItemPageReqVo;
import com.huake.erp.fms.declaration.vo.resp.DeclarationItemRespVo;
import com.huake.erp.fms.declaration.vo.resp.DeclarationRecalcRowVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 财务退税申报批次明细表数据访问层。
 */
@Mapper
public interface FmsTaxRefundDeclarationItemMapper extends BaseMapper<FmsTaxRefundDeclarationItem> {

    List<FmsTaxRefundDeclarationItem> selectByBatchId(@Param("orgId") Long orgId, @Param("batchId") Long batchId);

    /**
     * 批量插入申报明细（多值 insert，审计字段由调用方填充）
     *
     * @param items 明细集合
     * @return 影响行数
     */
    int insertBatch(@Param("list") List<FmsTaxRefundDeclarationItem> items);

    /**
     * 按批次物理删除申报明细（覆盖导入整批替换用）
     *
     * @param orgId   组织ID
     * @param batchId 批次ID
     * @return 影响行数
     */
    int deleteByBatchId(@Param("orgId") Long orgId, @Param("batchId") Long batchId);

    /**
     * 按批次集合批量物理删除申报明细（批次删除用）
     *
     * @param orgId    组织ID
     * @param batchIds 批次ID集合
     * @return 影响行数
     */
    int deleteByBatchIds(@Param("orgId") Long orgId, @Param("batchIds") List<Long> batchIds);

    @AccessControl
    Page<DeclarationItemRespVo> findItemPage(@Param("req") DeclarationItemPageReqVo req, Page<DeclarationItemRespVo> page);

    /**
     * 申报状态重算行查询：按报关单号批量查申报明细并带出所属申报批次。
     * <p>一次批量查出后在内存按 报关单号 × HS 聚合，避免按报关单循环查询产生 N+1；
     * 是否暂不办理的行由调用方过滤，批次行缺失（已删除）时不影响数量口径。</p>
     *
     * @param orgId      组织ID
     * @param customsNos 报关单号（去商品项号）集合
     * @return 重算行投影集合
     */
    List<DeclarationRecalcRowVo> selectRecalcRows(@Param("orgId") Long orgId,
                                                  @Param("customsNos") List<String> customsNos);
}
