package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.entity.BizImportBatch;
import com.huake.erp.common.entity.BizImportBatchRecord;
import com.huake.erp.common.vo.BizImportBatchSearchVo;
import com.huake.erp.common.vo.BizInitialDataVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 导入批次管理
 *
 * @author xiaokang
 * @since 2024-01-10
 */
@Mapper
public interface BizImportBatchMapper extends BaseMapper<BizImportBatch> {


    /**
     * 保存导入批次记录
     *
     * @param recordList 导入批次记录
     * @return int
     */
    int saveBatchRecord(@Param("records") List<BizImportBatchRecord> recordList);

    /**
     * 获取导入批次列表
     *
     * @param reqVo 查询参数
     * @return #{@link BizImportBatch}
     */
    Page<BizImportBatch> getPage(Page<BizImportBatch> page, @Param("condition") BizImportBatchSearchVo reqVo);

    /**
     * 获取导入记录
     *
     * @param billType 订单类型
     * @param batchId  批次ID
     * @return 导入记录列表
     */
    List<BizImportBatchRecord> getImportRecord(@Param("billType") Integer billType,
                                               @Param("batchId") Long batchId,
                                               @Param("orgId") Long orgId,
                                               @Param("tenantId") Long tenantId);

    int deleteRecordsByBatchId(@Param("batchId") Long batchId);

    /**
     * 校验报关单是否被当前组织的其他有效导入批次引用。
     */
    int countBillReferencesOutsideBatch(@Param("batchId") Long batchId,
                                        @Param("billType") Integer billType,
                                        @Param("billIds") List<Long> billIds,
                                        @Param("orgId") Long orgId,
                                        @Param("tenantId") Long tenantId);

    /**
     * 逻辑删除导入批次主记录，与其它单据类型的删除口径保持一致，保留批次留痕。
     */
    int logicalDeleteBatch(@Param("batchId") Long batchId,
                           @Param("billType") Integer billType,
                           @Param("orgId") Long orgId,
                           @Param("tenantId") Long tenantId);

    /**
     * 获取导入产品数据列表
     *
     * @param page  分页对象
     * @param reqVo 查询条件
     * @return 分页对象，包含数据列表
     */
    Page<BizInitialDataVo> getImportPdData(Page<BizImportBatch> page, @Param("condition") BizImportBatchSearchVo reqVo);

    /**
     * 获取导入供应商数据列表
     *
     * @param page  分页对象
     * @param reqVo 查询条件
     * @return 分页对象，包含数据列表
     */
    Page<BizInitialDataVo> getImportSupData(Page<BizImportBatch> page, @Param("condition") BizImportBatchSearchVo reqVo);

    /**
     * 获取导入客户数据列表
     *
     * @param page  分页对象
     * @param reqVo 查询条件
     * @return 分页对象，包含数据列表
     */
    Page<BizInitialDataVo> getImportCrmData(Page<BizImportBatch> page, @Param("condition") BizImportBatchSearchVo reqVo);

    /**
     * 获取导入库存数据列表
     *
     * @param page  分页对象
     * @param reqVo 查询条件
     * @return 分页对象，包含数据列表
     */
    Page<BizInitialDataVo> getImportInvData(Page<BizImportBatch> page, @Param("condition") BizImportBatchSearchVo reqVo);

    /**
     * 获取导入资产档案数据列表
     *
     * @param page  分页对象
     * @param reqVo 查询条件
     * @return 分页对象，包含数据列表
     */
    Page<BizInitialDataVo> getImportAssetData(Page<BizImportBatch> page, @Param("condition") BizImportBatchSearchVo reqVo);

    int deleteRecordsByBillIds(@Param("billIds") List<Long> billIds);

    List<BizImportBatchRecord> selectRecordListByBatchIds(@Param("batchIds") List<Long> batchIds);

    @InterceptorIgnore(tenantLine = "true")
    int savaOne(@Param("i") BizImportBatch importBatch);

    /**
     * 货物报关单导入记录分页（billTypes=613 批量/614 单一/615 原件三类），
     * 按导入人（create_by）锚定角色数据权限（PRD 数据权限表「货物报关单-导入记录」，支持例外权限）。
     */
    @DataScope(tableAlias = "b", tableColumn = "create_by")
    Page<BizImportBatch> selectTaxRefundCustomsGoodsBatchPage(Page<BizImportBatch> page,
                                                     @Param("billTypes") List<Integer> billTypes,
                                                              @Param("orgId") Long orgId,
                                                              @Param("paramVo") PermissionParamVo permissionParamVo);
}

