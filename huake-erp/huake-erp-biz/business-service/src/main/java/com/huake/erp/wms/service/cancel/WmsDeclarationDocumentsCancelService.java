package com.huake.erp.wms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.MessageBillResp;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.system.util.NumberCompareUtil;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 报关合同作废服务类
 *
 * @author mcf
 * @since 2024-11-13
 */
@Service
@Slf4j
public class WmsDeclarationDocumentsCancelService extends ServiceImpl<WmsDeclarationDocumentsMapper, WmsDeclarationDocumentsBase> {

    @Resource
    private WmsDeclarationDocumentsService wmsDeclarationDocumentsService;


    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> parentOrderIds) {
        log.info("WmsDeclarationContractCancelService::getOrderCreatorList: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }

        List<WmsDeclarationDocumentsBase> contractBaseList = list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, parentOrderIds)
                .ne(WmsDeclarationDocumentsBase::getCreateBy, CommonConstants.SYSTEM_BY));
        if (CollUtil.isEmpty(contractBaseList)) {
            return CollUtil.newArrayList();
        }

        return contractBaseList.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getDocumentId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
            bizOrderCreatorVo.setOrderCode(e.getDocumentCode());
            bizOrderCreatorVo.setCreateBy(e.getCreateBy());
            bizOrderCreatorVo.setCreateName(e.getCreateName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
    }

    public List<BizOrderCreatorVO> getOrderCreatorByClose(Set<Long> parentOrderIds) {
        log.info("WmsDeclarationContractCancelService::getOrderCreatorByClose: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }

        List<WmsDeclarationDocumentsBase> contractBaseList = list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, parentOrderIds)
                .ne(WmsDeclarationDocumentsBase::getCreateBy, CommonConstants.SYSTEM_BY)
                .ne(WmsDeclarationDocumentsBase::getDocumentStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(contractBaseList)) {
            return CollUtil.newArrayList();
        }
        return contractBaseList.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getDocumentId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
            bizOrderCreatorVo.setOrderCode(e.getDocumentCode());
            bizOrderCreatorVo.setCreateBy(e.getCreateBy());
            bizOrderCreatorVo.setCreateName(e.getCreateName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> parentOrderIds) {
        log.info("WmsDeclarationContractCancelService::freezeOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        update(new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                .set(WmsDeclarationDocumentsBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, parentOrderIds));

        // 查询待冻结的单据信息
        List<WmsDeclarationDocumentsBase> documentsBases = list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, parentOrderIds));
        if (CollUtil.isNotEmpty(documentsBases)) {
            // 提取所有母单ID
            List<Long> parentIds = documentsBases.stream()
                    .filter(doc -> Boolean.TRUE.equals(doc.getIsMerged()))
                    .map(WmsDeclarationDocumentsBase::getParentId)
                    .collect(Collectors.toList());
            if (CollUtil.isNotEmpty(parentIds)) {
                // 修改所有的母单冻结状态
                update(new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                        .set(WmsDeclarationDocumentsBase::getOrderFreezeStatus, Boolean.TRUE)
                        .in(WmsDeclarationDocumentsBase::getDocumentId, parentIds)
                        .eq(WmsDeclarationDocumentsBase::getOrderFreezeStatus, Boolean.FALSE));
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Set<Long> parentOrderIds) {
        log.info("WmsDeclarationContractCancelService::unFreezeOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        update(new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                .set(WmsDeclarationDocumentsBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, parentOrderIds));

        // 查询需要解冻的单据信息
        List<WmsDeclarationDocumentsBase> documentsBases = list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, parentOrderIds));
        if (CollUtil.isNotEmpty(documentsBases)) {
            // 提取所有母单ID
            List<Long> parentIds = documentsBases.stream()
                    .filter(doc -> Boolean.TRUE.equals(doc.getIsMerged()))
                    .map(WmsDeclarationDocumentsBase::getParentId)
                    .collect(Collectors.toList());
            if (CollUtil.isNotEmpty(parentIds)) {
                // 修改所有的母单冻结状态
                update(new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                        .set(WmsDeclarationDocumentsBase::getOrderFreezeStatus, Boolean.FALSE)
                        .in(WmsDeclarationDocumentsBase::getDocumentId, parentIds)
                        .eq(WmsDeclarationDocumentsBase::getOrderFreezeStatus, Boolean.TRUE));
            }
        }
    }


    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Set<Long> parentOrderIds) {
        log.info("WmsDeclarationContractCancelService::cancelOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        LambdaUpdateWrapper<WmsDeclarationDocumentsBase> wrapper = new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                .set(WmsDeclarationDocumentsBase::getDocumentStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, parentOrderIds);
        update(wrapper);

        // 查询待作废的单据信息
        List<WmsDeclarationDocumentsBase> documentsBases = list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, parentOrderIds));
        if (CollUtil.isNotEmpty(documentsBases)) {
            // 提取所有母单ID
            List<Long> parentIds = documentsBases.stream()
                    .filter(doc -> Boolean.TRUE.equals(doc.getIsMerged()))
                    .map(WmsDeclarationDocumentsBase::getParentId)
                    .collect(Collectors.toList());
            if (CollUtil.isNotEmpty(parentIds)) {
                // 作废所有的母单
                update(new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                        .set(WmsDeclarationDocumentsBase::getDocumentStatus, BizOrderStatusEnum.CANCELLED.getValue())
                        .in(WmsDeclarationDocumentsBase::getDocumentId, parentIds));
            }
        }
    }

    /**
     * 撤销报关单证
     *
     * @param invoiceIdList               报关单证ID列表
     * @param messageBillRespList 消息响应列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void doRevokeByInvoiceIds(List<Long> invoiceIdList, List<MessageBillResp> messageBillRespList) {
        if (CollUtil.isEmpty(invoiceIdList)) {
            return;
        }

        // 根据出运计划来源身份查询报关单证，不能把出运计划 ID 当作报关单主键。
        List<WmsDeclarationDocumentsBase> bases = list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, invoiceIdList)
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType,
                        BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()));
        if (CollUtil.isEmpty(bases)) {
            return;
        }
        // 删除数据
        List<Long> documentIdList = bases.stream().map(document -> NumberCompareUtil.isGreaterThanZero(document.getParentId()) ? document.getParentId() : document.getDocumentId())
                .distinct().toList();
        wmsDeclarationDocumentsService.doDelete(documentIdList);
        bases.forEach(document ->
                messageBillRespList.add(new MessageBillResp(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue(), document.getCreateBy(), document.getDocumentCode()))
        );

    }

    public void deleteDeclarationDocumentsBySourceInfo(Long sourceOrderId, Integer sourceOrderType) {
        List<WmsDeclarationDocumentsBase> bases = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .eq(WmsDeclarationDocumentsBase::getSourceOrderId, sourceOrderId)
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType, sourceOrderType));
        // 如果当前单据已经被合并，则不需要处理当前单据，也无需处理合并的母单
        List<WmsDeclarationDocumentsBase> needDeleteBases = bases.stream().filter(document -> !Boolean.TRUE.equals(document.getIsMerged())).toList();
        if (CollUtil.isNotEmpty(needDeleteBases)) {
            List<Long> documentIdList = needDeleteBases.stream()
                    .map(WmsDeclarationDocumentsBase::getDocumentId)
                    .distinct().
                    toList();
            wmsDeclarationDocumentsService.doDelete(documentIdList);
        }
    }
}
