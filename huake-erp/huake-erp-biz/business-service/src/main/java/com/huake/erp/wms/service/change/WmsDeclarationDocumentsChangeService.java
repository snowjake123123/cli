package com.huake.erp.wms.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.service.WmsDeclarationDocumentsElementsService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsParcelGroupService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsProductService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsTradeService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2026-03-18
 */
@Service
@Slf4j
public class WmsDeclarationDocumentsChangeService extends ServiceImpl<WmsDeclarationDocumentsMapper, WmsDeclarationDocumentsBase> {

    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private BizCostService costService;
    @Resource
    private WmsDeclarationDocumentsProductService documentsProductService;
    @Resource
    private WmsDeclarationDocumentsTradeService documentsTradeService;
    @Resource
    private WmsDeclarationDocumentsElementsService documentsElementsService;
    @Resource
    private WmsDeclarationDocumentsParcelGroupService documentsParcelGroupService;

    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService orderRemarkService;


    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(List<Long> preOrderIds, Integer orderType) {
        log.info("WmsDeclarationDocumentsChangeService::freezeOrder: {}, preOrderType:{}", preOrderIds, orderType);
        if (CollUtil.isEmpty(preOrderIds)) {
            return;
        }
        update(new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                .set(WmsDeclarationDocumentsBase::getOrderFreezeStatus, Boolean.TRUE)
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType, orderType)
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, preOrderIds));
        // 查询待冻结的单据信息
        List<WmsDeclarationDocumentsBase> documentsBases = list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, preOrderIds));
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
    public void unFreezeOrder(List<Long> preOrderIds, Integer orderType) {
        log.info("WmsDeclarationDocumentsChangeService::unFreezeOrder: {}, preOrderType:{}", preOrderIds, orderType);
        if (CollUtil.isEmpty(preOrderIds)) {
            return;
        }
        update(new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                .set(WmsDeclarationDocumentsBase::getOrderFreezeStatus, Boolean.FALSE)
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType, orderType)
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, preOrderIds));

        // 查询需要解冻的单据信息
        List<WmsDeclarationDocumentsBase> documentsBases = list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, preOrderIds));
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

    /**
     * 上有订单删除导致本单删除逻辑
     *
     * @param preOrderIds
     * @param orderType
     */
    public void removeOrderForSaleChange(List<Long> preOrderIds,
                                         Integer orderType,
                                         List<MessagePushParamVo> pushList,
                                         BizOrderChangeParamVo param) {
        // 根据当前单据类型和源单id获取所有报关单证信息
        List<WmsDeclarationDocumentsBase> documentsBases = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType, orderType)
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, preOrderIds));

        // 过滤出存在母单的信息
        // 提取所有母单ID
        List<Long> parentIds = documentsBases.stream()
                .filter(doc -> Boolean.TRUE.equals(doc.getIsMerged()))
                .map(WmsDeclarationDocumentsBase::getParentId)
                .distinct()
                .collect(Collectors.toList());

        if (CollUtil.isNotEmpty(parentIds)) {
            List<Long> removeParentDocumentIds = new ArrayList<>();
            List<WmsDeclarationDocumentsBase> updateSubDocuments = new ArrayList<>();

            // 查询所有母单对应的子单
            List<WmsDeclarationDocumentsBase> childDocumentsBases = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                    .in(WmsDeclarationDocumentsBase::getParentId, parentIds)
                    .eq(WmsDeclarationDocumentsBase::getIsMerged, Boolean.TRUE));
            if (CollUtil.isNotEmpty(childDocumentsBases)) {
                List<WmsDeclarationDocumentsBase> otherSourceDocument = childDocumentsBases.stream().filter(doc -> !preOrderIds.contains(doc.getSourceOrderId())).collect(Collectors.toList());
                if (CollUtil.isNotEmpty(otherSourceDocument)) {
                    Map<Long, List<WmsDeclarationDocumentsBase>> parentMap = otherSourceDocument.stream().collect(Collectors.groupingBy(WmsDeclarationDocumentsBase::getParentId));
                    for (Map.Entry<Long, List<WmsDeclarationDocumentsBase>> entry : parentMap.entrySet()) {
                        List<WmsDeclarationDocumentsBase> value = entry.getValue();
                        if (CollUtil.isNotEmpty(value) && value.size() == 1) {
                            // 母单删除
                            removeParentDocumentIds.add(entry.getKey());
                            // 对应子单恢复原来数据
                            updateSubDocuments.addAll(value);
                        }
                    }
                } else {
                    // 全部是同一源单生成的报关单证，本次所有子单都会删除，母单需要全部删除
                    removeParentDocumentIds.addAll(parentIds);
                }
            }

            // 删除母单信息
            // 执行删除（MP 的 removeByIds 是单条 SQL，安全）
            if (CollUtil.isNotEmpty(removeParentDocumentIds)) {
                // 通过母单Id查询母单信息
                List<WmsDeclarationDocumentsBase> parentDocumentsBases = baseMapper.selectByIds(removeParentDocumentIds);
                // 删除消息推送
                if (CollUtil.isNotEmpty(parentDocumentsBases)) {
                    Set<WmsDeclarationDocumentsBase> deletedDocuments = param.getDeletedDocuments();
                    deletedDocuments.addAll(parentDocumentsBases);
                    // 删除基本信息
                    baseMapper.deleteBatchIds(removeParentDocumentIds);

                    // 删除产品信息、费用信息、交易信息、报关要素、包装信息
                    documentsProductService.delAllProductsWithOrderIds(removeParentDocumentIds);
                    costService.deleteByBillIds(removeParentDocumentIds);
                    documentsTradeService.deleteWithDocumentIds(removeParentDocumentIds);
                    documentsElementsService.deleteWithDocumentIds(removeParentDocumentIds);
                    documentsParcelGroupService.deleteWithDocumentIds(removeParentDocumentIds);
                    // 删除溯源记录
                    orderTraceService.delete(removeParentDocumentIds);
                    // 删除内部备注信息
                    orderRemarkService.batchDeleteRemarkAfterOrderRemove(removeParentDocumentIds, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
                }
            }

            // 修改子单信息
            if (CollUtil.isNotEmpty(updateSubDocuments)) {
                List<Long> updateSubDocumentIds = updateSubDocuments.stream().map(WmsDeclarationDocumentsBase::getDocumentId).toList();
                baseMapper.update(new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                        .set(WmsDeclarationDocumentsBase::getIsMerged, Boolean.FALSE)
                        .set(WmsDeclarationDocumentsBase::getDocumentId, 0)
                        .in(WmsDeclarationDocumentsBase::getDocumentId, updateSubDocumentIds));
                // 修改消息推送
                Set<WmsDeclarationDocumentsBase> changedDocuments = param.getChangedDocuments();
                changedDocuments.addAll(updateSubDocuments);
            }
        }

        // 删除本单信息
        List<Long> removeDocumentIds = documentsBases.stream().map(WmsDeclarationDocumentsBase::getDocumentId).toList();
        if (CollUtil.isNotEmpty(removeDocumentIds)) {
            // 删除消息推送
            Set<WmsDeclarationDocumentsBase> deletedDocuments = param.getDeletedDocuments();
            deletedDocuments.addAll(documentsBases);

            // 删除基本信息
            baseMapper.deleteBatchIds(removeDocumentIds);

            // 删除产品信息、费用信息、交易信息、报关要素、包装信息
            documentsProductService.delAllProductsWithOrderIds(removeDocumentIds);
            costService.deleteByBillIds(removeDocumentIds);
            documentsTradeService.deleteWithDocumentIds(removeDocumentIds);
            documentsElementsService.deleteWithDocumentIds(removeDocumentIds);
            documentsParcelGroupService.deleteWithDocumentIds(removeDocumentIds);

            // 删除溯源记录
            orderTraceService.delete(removeDocumentIds);
            // 删除内部备注信息
            orderRemarkService.batchDeleteRemarkAfterOrderRemove(removeDocumentIds, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeOrderForSaleChange(List<Long> preOrderIds,
                                         Integer sourceOrderType,
                                         BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(preOrderIds)) {
            return;
        }
        // 发送修改消息
        List<WmsDeclarationDocumentsBase> bases = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, preOrderIds)
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType, sourceOrderType));
        // 组装消息
        Set<WmsDeclarationDocumentsBase> changedDocuments = param.getChangedDocuments();
        changedDocuments.addAll(bases);
    }
}
