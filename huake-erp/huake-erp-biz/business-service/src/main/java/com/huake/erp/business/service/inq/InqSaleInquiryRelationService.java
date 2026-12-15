package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.huake.erp.business.dao.inq.InqSaleInquiryRelationMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqSaleInquiryRelation;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.service.SysParamSettingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 销售询价单关联下游单据表(InqSaleInquiryRelation)表实体类(InqSaleInquiryRelation)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Service
@Slf4j
public class InqSaleInquiryRelationService extends ServiceImpl<InqSaleInquiryRelationMapper, InqSaleInquiryRelation> {

    @Resource
    private InqSaleInquiryService inqSaleInquiryService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private InqSaleInquiryPartialService inqSaleInquiryPartialService;
    @Resource
    private InqLegacyWriteTransactionService legacyWriteTransactionService;
    @Resource
    private InqInquiryWriteMapper inquiryWriteMapper;

    /**
     * 销售询价单关联下游单据信息查询
     *
     * @param productQuotationIdList 询价结果信息列表
     * @return 询价结果信息列表
     */
    public Map<Long, Boolean> countInqSaleInquiryRelationByProductQuotationIdList(List<Long> productQuotationIdList) {
        HashMap<Long, Boolean> result = Maps.newHashMap();
        if (CollUtil.isEmpty(productQuotationIdList)) {
            return result;
        }

        LambdaQueryWrapper<InqSaleInquiryRelation> queryWrapper = new LambdaQueryWrapper<InqSaleInquiryRelation>()
                .in(InqSaleInquiryRelation::getInquiryProductQuotationId, productQuotationIdList);
        List<InqSaleInquiryRelation> list = list(queryWrapper);

        return list.stream().map(InqSaleInquiryRelation::getInquiryProductQuotationId).distinct()
                .collect(Collectors.toMap(productQuotationId -> productQuotationId, productQuotationId -> true));
    }

    /**
     * 在下游最外层已持询价锁的事务中，核验并一次写入全部真实采纳关系。
     *
     * @param selections 已确认的报价与销售来源
     * @param billType 服务端固定下游类型
     * @param billId 新下游单主键
     */
    public void addFromQuotations(List<BizGenerateInquiryQuotationVo> selections, BizSourceBillTypeEnum billType, Long billId) {
        if (CollUtil.isEmpty(selections)) {
            return;
        }
        // 1. 不允许“找不到则跳过”，所有选中报价必须仍有效且属于已经锁定的销售/采购。
        InqInquiryWriteContext write = legacyWriteTransactionService.current();
        if (write == null) {
            throw new IllegalStateException("Inquiry adoption requires the outer aggregate write boundary");
        }
        Set<Long> ids = selections.stream().map(BizGenerateInquiryQuotationVo::getId).collect(Collectors.toSet());
        Map<Long, InqPurInquiryProductQuotation> quotes = inqPurInquiryProductQuotationService.listByIds(ids).stream()
                .collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, Function.identity()));
        if (ids.size() != selections.size() || !quotes.keySet().containsAll(ids)) {
            throw new ServiceException(InqErrorCode.E92095);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<InqSaleInquiryRelation> rows = new ArrayList<>();
        Set<Long> saleIds = new HashSet<>();
        Set<Long> purchaseIds = new HashSet<>();
        for (BizGenerateInquiryQuotationVo selection : selections) {
            InqPurInquiryProductQuotation quote = quotes.get(selection.getId());
            InqPurInquirySheet head = write.getPurchaseHeads().get(quote.getInquiryId());
            if (head == null || !Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())
                    || !Objects.equals(head.getSourceOrderId(), selection.getInquiryId())
                    || !Objects.equals(selection.getBillType(), billType.getValue())
                    || !write.getSaleHeads().containsKey(selection.getInquiryId())
                    || !Objects.equals(quote.getOrgId(), simpleUser.getOrgId())) {
                throw new ServiceException(InqErrorCode.E92098);
            }
            InqSaleInquiryRelation row = new InqSaleInquiryRelation();
            row.setInquiryId(selection.getInquiryId());
            row.setBillType(billType.getValue());
            row.setBillId(billId);
            row.setInquiryProductQuotationId(quote.getId());
            row.setOrgId(simpleUser.getOrgId());
            row.setTenantId(simpleUser.getTenantId());
            rows.add(row);
            saleIds.add(selection.getInquiryId());
            purchaseIds.add(quote.getInquiryId());
        }
        // 2. 关系与自动完成在同一事务提交。
        baseMapper.insertBatchSomeColumn(rows);
        SysParamSetting setting = sysParamSettingService.getParamValueByKeyAndOrg(
                SysParamKeyEnum.SALE_RFQ_COMPLETED_METHOD.getParamKey(), simpleUser.getOrgId());
        if (setting != null && Objects.equals(setting.getParamValue(), "1")) {
            inquiryWriteMapper.completeSaleHeads(saleIds);
            inquiryWriteMapper.completePurchaseHeads(purchaseIds);
        }
        log.info("询价真实采纳关系保存，billId={}，billType={}，quotes={}", billId, billType.getValue(), rows.size());
    }

    /**
     * 根据下游单据删除销售询价单关联信息
     *
     * @param billIdList   下游单据id集合
     * @param billTypeEnum 下游单据类型
     */
    public void deleteByBillIdAndBillType(List<Long> billIdList, BizSourceBillTypeEnum billTypeEnum) {
        List<InqSaleInquiryRelation> existing = inquiryWriteMapper.relationsByBills(billIdList, billTypeEnum.getValue());
        if (!existing.isEmpty()) {
            InqInquiryWriteContext write = legacyWriteTransactionService.current();
            if (write == null || !write.getSaleHeads().keySet().containsAll(existing.stream()
                    .map(InqSaleInquiryRelation::getInquiryId).toList())) {
                throw new IllegalStateException("Inquiry relation removal requires the outer aggregate write boundary");
            }
        }
        LambdaQueryWrapper<InqSaleInquiryRelation> queryWrapper = new LambdaQueryWrapper<InqSaleInquiryRelation>()
                .in(InqSaleInquiryRelation::getBillId, billIdList)
                .eq(InqSaleInquiryRelation::getBillType, billTypeEnum.getValue());
        remove(queryWrapper);
    }

    /**
     * 在已持询价头锁的同库事务内清理报价关联；采纳事实由外层最终态保护。
     *
     * @param quotationIdList 报价行主键
     */
    public void deleteByQuotationIdList(List<Long> quotationIdList) {
        if (CollUtil.isEmpty(quotationIdList)) {
            return;
        }
        List<InqSaleInquiryRelation> existing = list(new LambdaQueryWrapper<InqSaleInquiryRelation>()
                .in(InqSaleInquiryRelation::getInquiryProductQuotationId, quotationIdList));
        InqInquiryWriteContext write = legacyWriteTransactionService.current();
        if (!existing.isEmpty() && (write == null || !write.getSaleHeads().keySet().containsAll(existing.stream()
                .map(InqSaleInquiryRelation::getInquiryId).toList()))) {
            throw new IllegalStateException("Inquiry relation removal requires the outer aggregate write boundary");
        }
        LambdaQueryWrapper<InqSaleInquiryRelation> queryWrapper = new LambdaQueryWrapper<InqSaleInquiryRelation>()
                .in(InqSaleInquiryRelation::getInquiryProductQuotationId, quotationIdList);
        remove(queryWrapper);
    }
}
