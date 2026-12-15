package com.huake.erp.business.service.imports;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.dao.BizImportBatchMapper;
import com.huake.erp.common.entity.BizImportBatch;
import com.huake.erp.common.entity.BizImportBatchRecord;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizImportBatchSearchVo;
import com.huake.erp.common.vo.BizInitialDataVo;
import com.huake.erp.crm.service.CrmRebeeDataImportService;
import com.huake.erp.fms.service.customs.FmsTaxRefundCustomsImportBatchService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 导入批次管理
 *
 * @author xiaokang
 * @since 2024-01-10
 */
@Service
public class BizImportBatchService extends ServiceImpl<BizImportBatchMapper, BizImportBatch> {


    @Resource
    private PdInfoSpuService pdInfoSpuService;

    @Resource
    private CrmRebeeDataImportService crmRebeeDataImportService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private FmsTaxRefundCustomsImportBatchService customsImportBatchService;
    @Resource
    private com.huake.erp.fms.service.workbench.FmsTaxRefundOperationLogService taxRefundOperationLogService;

    /**
     * 保存导入批次
     *
     * @param billType 账单类型
     * @param billIds  账单ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveImportBatch(Integer billType, Collection<Long> billIds) {
        if (Objects.isNull(billType) || CollUtil.isEmpty(billIds)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        BizImportBatch importBatch = new BizImportBatch();
        importBatch.setCreateTime(new Date());
        importBatch.setCreateBy(user.getCreateBy());
        importBatch.setCreateByName(user.getRealName());
        importBatch.setTenantId(user.getTenantId());
        importBatch.setOrgId(user.getOrgId());
        importBatch.setBillType(billType);
        importBatch.setBillCount(CollUtil.size(billIds));
        importBatch.setDeleteFlag(false);
        // 生成导入批次  DRPC_2024101114201123_生产任务单
        BizSourceBillTypeEnum billSourceType = BizSourceBillTypeEnum.getByValue(billType);
        importBatch.setBatchNo("DRPC_" + DateUtil.format(new Date(), DatePattern.PURE_DATETIME_PATTERN)
                + "_" + billSourceType.getDesc());
        baseMapper.insert(importBatch);

        Long batchId = importBatch.getBatchId();
        List<BizImportBatchRecord> recordList = Lists.newArrayList();
        for (Long billId : billIds) {
            BizImportBatchRecord record = new BizImportBatchRecord();
            record.setRecordId(IdWorker.getId());
            record.setBatchId(batchId);
            record.setBillId(billId);
            recordList.add(record);
        }
        baseMapper.saveBatchRecord(recordList);
    }

    /**
     * 保存导入批次
     *
     * @param billType 账单类型
     * @param billIds  账单ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveImportBatch(Integer billType, Collection<Long> billIds, SecurityUserInfo user) {
        if (Objects.isNull(billType) || CollUtil.isEmpty(billIds)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        BizImportBatch importBatch = new BizImportBatch();
        long batchId = IdWorker.getId();
        importBatch.setBatchId(batchId);
        importBatch.setCreateTime(new Date());
        importBatch.setCreateBy(user.getCreateBy());
        importBatch.setCreateByName(user.getRealName());
        importBatch.setTenantId(user.getTenantId());
        importBatch.setOrgId(user.getOrgId());
        importBatch.setBillType(billType);
        importBatch.setBillCount(CollUtil.size(billIds));
        importBatch.setDeleteFlag(false);
        // 生成导入批次  DRPC_2024101114201123_生产任务单
        BizSourceBillTypeEnum billSourceType = BizSourceBillTypeEnum.getByValue(billType);
        importBatch.setBatchNo("DRPC_" + DateUtil.format(new Date(), DatePattern.PURE_DATETIME_PATTERN)
                + "_" + billSourceType.getDesc());
        baseMapper.savaOne(importBatch);

        List<BizImportBatchRecord> recordList = Lists.newArrayList();
        for (Long billId : billIds) {
            BizImportBatchRecord record = new BizImportBatchRecord();
            record.setRecordId(IdWorker.getId());
            record.setBatchId(batchId);
            record.setBillId(billId);
            recordList.add(record);
        }
        baseMapper.saveBatchRecord(recordList);
    }


    /**
     * 获取列表
     *
     * @param billType 账单类型
     * @param reqVo    分页参数
     * @return 列表结果
     */
    public BaseResult<Page<BizImportBatch>> getList(Integer billType, BizImportBatchSearchVo reqVo) {
        Page<BizImportBatch> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        reqVo.setBillType(billType);
        return BaseResult.ofSuccess(baseMapper.getPage(page, reqVo));
    }


    /**
     * 删除导入批次
     *
     * @param billType 账单类型
     * @param batchId  批次ID
     * @return 返回删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteImportBatch(Integer billType, Long batchId) throws Exception {
        BizImportBatch importBatch = baseMapper.selectById(batchId);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(importBatch) || !Objects.equals(importBatch.getOrgId(), user.getOrgId())
                || !Objects.equals(importBatch.getTenantId(), user.getTenantId())
                || !Objects.equals(importBatch.getBillType(), billType)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (Boolean.TRUE.equals(importBatch.getDeleteFlag())) {
            return BaseResult.ofFail(CommonErrorCode.IMPORTED_DATA_HAS_BEEN_DELETED);
        }
        List<BizImportBatchRecord> recordList = baseMapper.getImportRecord(billType, batchId,
                user.getOrgId(), user.getTenantId());
        if (Objects.equals(BizSourceBillTypeEnum.CUSTOMS_DECLARATION.getValue(), billType)) {
            customsImportBatchService.deleteBatch(importBatch, recordList, user);
            // 操作记录埋点（R-27 类型 2：电子报关单XML文件删除，数量=删除票数）
            taxRefundOperationLogService.record(
                    com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum.ELECTRONIC_XML_DELETE, recordList.size());
            return BaseResult.ofSuccess();
        }
        if (CollUtil.isNotEmpty(recordList)) {
            List<Long> billIds = recordList.stream().map(BizImportBatchRecord::getBillId).toList();
            doDeleteImportData(billType, billIds);
            importBatch.setDeleteFlag(true);
            baseMapper.updateById(importBatch);
            // 操作记录埋点（R-27 类型 4：退税申报单导入记录删除，一批次对应一份申报文件，数量=1）
            if (Objects.equals(BizSourceBillTypeEnum.TAX_REFUND_DECLARATION.getValue(), billType)) {
                taxRefundOperationLogService.record(
                        com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum.DECLARATION_IMPORT_RECORD_DELETE, 1);
            }
        } else {
            importBatch.setDeleteFlag(true);
            baseMapper.updateById(importBatch);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 清空所有导入批次
     *
     * @param billType 导入类型
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> emptyImportBatch(Integer billType) throws Exception {
        if (Objects.equals(BizSourceBillTypeEnum.CUSTOMS_DECLARATION.getValue(), billType)) {
            return BaseResult.ofFail(FmsErrorCode.E70831);
        }
        List<BizImportBatch> unDeleted = this.list(new LambdaQueryWrapper<BizImportBatch>()
                .eq(BizImportBatch::getBillType, billType)
                .eq(BizImportBatch::getDeleteFlag, false)
                .eq(BizImportBatch::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(BizImportBatch::getTenantId, SecurityUtil.getUser().getTenantId()));
        if (CollUtil.isEmpty(unDeleted)) {
            return BaseResult.ofFail(CommonErrorCode.IMPORTED_DATA_HAS_BEEN_DELETED);
        }
        unDeleted.forEach(importBatch -> importBatch.setDeleteFlag(true));
        super.updateBatchById(unDeleted);
        List<Long> batchIds = unDeleted.stream().map(BizImportBatch::getBatchId).toList();
        List<BizImportBatchRecord> recordList = baseMapper.selectRecordListByBatchIds(batchIds);
        if (CollUtil.isNotEmpty(recordList)) {
            List<Long> billIds = recordList.stream().map(BizImportBatchRecord::getBillId).toList();
            doDeleteImportData(billType, billIds);
        }
        return BaseResult.ofSuccess();
    }

    private void doDeleteImportData(Integer billType, List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return;
        }
        BizSourceBillTypeEnum typeEnum = BizSourceBillTypeEnum.getByValue(billType);

        billIds = billIds.stream().distinct().collect(Collectors.toList());
        List<List<Long>> billIdList = Lists.partition(billIds, NumberConstants.TWO_THOUSAND);
        switch (typeEnum) {
            case PRODUCT_ARCHIVES -> {
                for (List<Long> billIdListTmp : billIdList) {
                    pdInfoSpuService.physicalDeleteImportPdInfos(billIdListTmp);
                    baseMapper.deleteRecordsByBillIds(billIdListTmp);
                }
            }
            case SUPPLIER -> {
                for (List<Long> billIdListTmp : billIdList) {
                    supplierArchivesService.emptyImportBatch(billIdListTmp);
                    baseMapper.deleteRecordsByBillIds(billIdListTmp);
                }
            }
            case CUSTOMER -> {
                for (List<Long> billIdListTmp : billIdList) {
                    crmRebeeDataImportService.deleteImportBatch(billIdListTmp);
                    baseMapper.deleteRecordsByBillIds(billIdListTmp);
                }
            }
            default -> {
            }
        }
    }


    /**
     * 获取导入数据列表
     *
     * @param billType 订单类型
     * @param reqVo    请求参数
     * @return 返回导入数据的分页结果
     */
    public BaseResult<Object> getImportDataList(Integer billType, BizImportBatchSearchVo reqVo) {
        Page<BizImportBatch> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Long orgId = SecurityUtil.getUser().getOrgId();
        reqVo.setOrgId(orgId);
        reqVo.setBillType(billType);
        BizSourceBillTypeEnum typeEnum = BizSourceBillTypeEnum.getByValue(billType);
        Page<BizInitialDataVo> dataVoPage;
        switch (typeEnum) {
            case PRODUCT_ARCHIVES -> dataVoPage = baseMapper.getImportPdData(page, reqVo);
            case SUPPLIER -> dataVoPage = baseMapper.getImportSupData(page, reqVo);
            case CUSTOMER -> dataVoPage = baseMapper.getImportCrmData(page, reqVo);
            case INVENTORY -> dataVoPage = baseMapper.getImportInvData(page, reqVo);
            default -> dataVoPage = new Page<>();
        }
        return BaseResult.ofSuccess(dataVoPage);
    }


    /**
     * 获取导入批次号列表
     *
     * @param billType 订单类型
     * @return 批次号列表
     */
    public BaseResult<List<String>> getImportBatchNoList(Integer billType) {
        LambdaQueryWrapper<BizImportBatch> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BizImportBatch::getBillType, billType);
        queryWrapper.eq(BizImportBatch::getDeleteFlag, false);
        // 租户条件由拦截器补充，组织条件需显式过滤，避免同租户跨组织的批次号泄露
        queryWrapper.eq(BizImportBatch::getOrgId, SecurityUtil.getUser().getOrgId());
        List<BizImportBatch> importBatches = baseMapper.selectList(queryWrapper);
        if (CollUtil.isNotEmpty(importBatches)) {
            return BaseResult.ofSuccess(importBatches.stream().map(BizImportBatch::getBatchNo).toList());
        }
        return BaseResult.ofSuccess(Lists.newArrayList());
    }


    /**
     * 删除导入数据
     *
     * @param billType 业务类型
     * @param billIds  业务数据ids
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<String>> deleteImportData(Integer billType, List<Long> billIds) throws Exception {
        doDeleteImportData(billType, billIds);
        return BaseResult.ofSuccess();
    }
}

