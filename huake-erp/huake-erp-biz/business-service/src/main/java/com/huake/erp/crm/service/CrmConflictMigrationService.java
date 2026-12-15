package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.business.api.dto.CrmMergeDto;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderBaseVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderBaseVersion;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.crm.dao.CrmConflictMigrationMapper;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.entity.CrmGuidingSuggestion;
import com.huake.erp.crm.entity.CrmMailRelation;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.model.edm.entity.BomEnquiryBase;
import com.huake.erp.model.edm.entity.EdmEmailSending;
import com.huake.erp.model.edm.entity.EdmInnerCustomer;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.wms.entity.WmsBoxingOrderBase;
import com.huake.erp.wms.entity.WmsDeclarationContractBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsDeclarationElementsBase;
import com.huake.erp.wms.entity.WmsDeclarationEntrustBase;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 客户查询服务
 *
 * @author heyangyang
 * @since 2022-12-30
 */
@Service
public class CrmConflictMigrationService {

    @Resource
    private CrmConflictMigrationMapper crmConflictMigrationMapper;
    @Resource
    private CrmConflictMigrationService crmConflictMigrationService;
    @Resource
    private BizSaleOrderService bizSaleOrderService;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;

    /**
     * 历史单据的处理(销售询价、报价、出口、内销、跨境、在线订单)
     *
     * @param crmMergeDto 客户合并信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void handlerMigrationOrder(CrmMergeDto crmMergeDto) {
        // 以下单据包含了客户的处理
        // 询价单处理
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, InqSaleInquiry.class);
        // 采购询价单处理
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, InqPurInquirySheet.class);
        // 生产订单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizProductionOrderBase.class);
        // 聊天群
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizChatGroup.class);
        // 供货计划单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizSupplyPlanBase.class);
        // 邮件营销活动发送记录
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, EdmEmailSending.class);
        // 内部客户表
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, EdmInnerCustomer.class);
        // 收款认领统计表
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, FmsCollectionClaimRelate.class);
        // 开票申请单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, FmsInvoicingApplication.class);
        // 销项发票
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, FmsOutputInvoice.class);
        // 装箱单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, WmsBoxingOrderBase.class);
        // 报关合同
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, WmsDeclarationContractBase.class);
        // 报关单证
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, WmsDeclarationDocumentsBase.class);
        // 报关委托书
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, WmsDeclarationEntrustBase.class);
        // 出运计划单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, WmsInvoiceBase.class);
        // 销售出库单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, WmsOutboundDeliveryBase.class);
        // 销售变更单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizSaleOrderChange.class);

        // 以下单据包含客户以及客户联系人的处理
        // 内销订单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizDomesticOrderBase.class);
        // 内销b变更单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizDomesticOrderBaseVersion.class);
        // 出口订单的处理
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizExportOrderBase.class);
        // 出口变更单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizExportOrderBaseVersion.class);
        // 电商处理
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizEcommerceOrderBase.class);
        // 电商出库单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizEcommerceOutboundBase.class);
        // 售后服务单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizAfterSalesOrder.class);
        // 销售报价单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizSaleQuotationSheetBase.class);
        // 销售退货单
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BizSaleReturnOrder.class);
        // 商机线索
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BoClueBase.class);
        // 询盘管理
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BomEnquiryBase.class);
        // 申报要素
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, WmsDeclarationElementsBase.class);
        // 客户指导建议
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, CrmGuidingSuggestion.class);
        // 客户合并邮件处理
        handlerMigrationMergeMailInfo(crmMergeDto);
        // 客户商机线索
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, BoClueBase.class);
        // 客户联系记录
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, CrmContactRecord.class);

        // 实时收款信息表
        crmConflictMigrationService.handlerMigrationCustomerDesignatedClient(crmMergeDto, StatTimeOrderCollection.class, StatTimeOrderCollection::getSaleOrderCustomerId);
        // 付款/退款申请单关联订单信息表
        crmConflictMigrationService.handlerMigrationCustomerDesignatedClient(crmMergeDto, FmsApplyBillRelationOrder.class, FmsApplyBillRelationOrder::getRelationCustomerId);

        // 联系人信息表
        handlerContactInfo(crmMergeDto);

        // 保留客户状态更新
        handlerRetainCustomerStatus(crmMergeDto.getRetainCustomerId());
    }

    /**
     * 指定客户id进行数据更新
     *
     * @param crmMergeDto       合并的数据
     * @param entityClass       实体类
     * @param customerColumnFun 客户id信息
     */
    @Transactional(rollbackFor = Exception.class)
    public <T, R> void handlerMigrationCustomerDesignatedClient(CrmMergeDto crmMergeDto, Class<?> entityClass, SFunction<T, ? extends R> customerColumnFun) {
        String customerIdColumn = ColumnUtil.getFieldNameToUnderlineCase(customerColumnFun);
        if (Objects.isNull(crmMergeDto) || Objects.isNull(entityClass) || Objects.isNull(crmMergeDto.getMergeCustomerId())
                || Objects.isNull(crmMergeDto.getRetainCustomerId()) || Objects.isNull(crmMergeDto.getOrgId()) || StringUtils.isBlank(customerIdColumn)) {
            return;
        }
        TableName tableNameAnnotation = entityClass.getAnnotation(TableName.class);
        String tableName = tableNameAnnotation == null ? null : tableNameAnnotation.value();
        String idColumn = getTableIdColumn(entityClass);
        if (tableName == null || tableName.isBlank() || idColumn == null || idColumn.isBlank()) {
            throw new IllegalArgumentException("实体 " + entityClass.getSimpleName() + " 未配置@TableName或@TableId");
        }
        boolean hasOrgId = hasField(entityClass, "orgId");
        // 使用表名进行后续操作（如调用通用的Mapper方法）
        crmConflictMigrationMapper.handlerMigrationCustomerDesignatedClient(tableName, crmMergeDto, hasOrgId, customerIdColumn);
    }

    /**
     * 更改客户信息表调整
     *
     * @param crmMergeDto 合并数据
     * @param entityClass 实体类类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void handlerMigrationCustomer(CrmMergeDto crmMergeDto, Class<?> entityClass) {
        // 通过反射获取 @TableName 注解
        TableName tableNameAnnotation = entityClass.getAnnotation(TableName.class);
        if (tableNameAnnotation != null) {
            // 获取注解中指定的表名
            String tableName = tableNameAnnotation.value();
            // 判断表是否有 org_id 字段（可以通过反射检查实体类是否有 orgId 属性）
            boolean hasOrgId = hasField(entityClass, "orgId");
            // 使用表名进行后续操作（如调用通用的Mapper方法）
            crmConflictMigrationMapper.handlerMigrationCustomerInfo(tableName, crmMergeDto, hasOrgId);
        }
    }

    /**
     * 获取主键id信息
     *
     * @param entityClass 实体类
     * @return 主键Id
     */
    private String getTableIdColumn(Class<?> entityClass) {
        for (Field field : entityClass.getDeclaredFields()) {
            TableId tableId = field.getAnnotation(TableId.class);
            if (tableId == null) {
                continue;
            }
            if (tableId.value() != null && !tableId.value().isBlank()) {
                return tableId.value();
            }
            return CharSequenceUtil.toUnderlineCase(field.getName());
        }
        return null;
    }

    /**
     * 检查类是否包含指定字段
     *
     * @param clazz     类类型
     * @param fieldName 字段名
     * @return 是否包含指定字段
     */
    private boolean hasField(Class<?> clazz, String fieldName) {
        try {
            clazz.getDeclaredField(fieldName);
            return true;
        } catch (NoSuchFieldException e) {
            // 检查父类
            Class<?> superClass = clazz.getSuperclass();
            if (superClass != null) {
                return hasField(superClass, fieldName);
            }
            return false;
        }
    }

    /**
     * 保留客户状态调整
     *
     * @param retainCustomerId 保留客户id
     */
    private void handlerRetainCustomerStatus(Long retainCustomerId) {
        // 跨境订单已经在线订单数量的获取
        int dealStatus = bizSaleOrderService.countSaleOrder(retainCustomerId);
        // 存在客户信息 更改订单状态
        if (dealStatus > 0) {
            dealStatus = 1;
        }
        crmConflictMigrationMapper.updateDealStatus(retainCustomerId, dealStatus);
        crmCustomerEsService.buildAndSaveCustomerListToEs(Collections.singletonList(retainCustomerId));
    }

    /**
     * 客户合并邮件处理
     *
     * @param crmMergeDto 合并数据
     */
    public void handlerMigrationMergeMailInfo(CrmMergeDto crmMergeDto) {
        List<CrmMailRelation> relationList = crmConflictMigrationMapper.selectMergeMailInfo(Arrays.asList(crmMergeDto.getMergeCustomerId(), crmMergeDto.getRetainCustomerId()));
        if (CollUtil.isEmpty(relationList)) {
            return;
        }
        Map<Long, List<CrmMailRelation>> mailRelationMap = relationList.stream().collect(Collectors.groupingBy(CrmMailRelation::getCustomerId));
        // 删除数据
        List<Long> deleteCustomerIdList = Lists.newArrayList();

        Set<String> relationIdList = mailRelationMap.getOrDefault(crmMergeDto.getRetainCustomerId(), Collections.emptyList())
                .stream()
                .map(mailRelation -> crmMergeDto.getMergeCustomerId() + "-" + mailRelation.getMailId() + "-" + mailRelation.getMail())
                .collect(Collectors.toSet());

        for (CrmMailRelation crmMailRelation : mailRelationMap.getOrDefault(crmMergeDto.getMergeCustomerId(), Lists.newArrayList())) {
            String key = crmMailRelation.getCustomerId() + "-" + crmMailRelation.getMailId() + "-" + crmMailRelation.getMail();
            if (relationIdList.contains(key)) {
                deleteCustomerIdList.add(crmMailRelation.getId());
            }
        }

        if (CollUtil.isNotEmpty(deleteCustomerIdList)) {
            crmConflictMigrationMapper.deleteMailRelationByIds(deleteCustomerIdList);
        }

        // 客户合并邮件处理
        crmConflictMigrationService.handlerMigrationCustomer(crmMergeDto, CrmMailRelation.class);
    }

    /**
     * 联系人信息表
     *
     * @param crmMergeDto 合并的客户信息
     */
    private void handlerContactInfo(CrmMergeDto crmMergeDto) {
        List<SysContact> contactList = crmConflictMigrationMapper.getContactByCustomerId(Arrays.asList(crmMergeDto.getMergeCustomerId(), crmMergeDto.getRetainCustomerId()));
        if (CollUtil.isEmpty(contactList)) {
            return;
        }

        Map<Long, List<SysContact>> contactMap = contactList.stream().collect(Collectors.groupingBy(SysContact::getModuleId));
        List<SysContact> mergeCustomerContactList = contactMap.get(crmMergeDto.getMergeCustomerId());
        if (CollUtil.isEmpty(mergeCustomerContactList)) {
            return;
        }

        List<SysContact> retainCustomerContactList = contactMap.getOrDefault(crmMergeDto.getRetainCustomerId(), Lists.newArrayList());
        List<String> mails = Lists.newArrayList();
        for (SysContact sysContact : retainCustomerContactList) {
            if (StringUtils.isNotBlank(sysContact.getCommonMail()) && StringUtils.isNotBlank(sysContact.getCommonMail().trim())) {
                mails.add(sysContact.getCommonMail().trim());
            }
            if (StringUtils.isNotBlank(sysContact.getAlternativeMail()) && StringUtils.isNotBlank(sysContact.getAlternativeMail().trim())) {
                mails.add(sysContact.getAlternativeMail().trim());
            }
        }

        for (SysContact sysContact : mergeCustomerContactList) {
            sysContact.setModuleId(crmMergeDto.getRetainCustomerId());
            if (StringUtils.isNotBlank(sysContact.getCommonMail()) && mails.contains(sysContact.getCommonMail().trim())) {
                sysContact.setCommonMail(StringUtils.EMPTY);
                sysContact.setCommonMailDomain(StringUtils.EMPTY);
            }
            if (StringUtils.isNotBlank(sysContact.getAlternativeMail()) && mails.contains(StringUtils.trim(sysContact.getAlternativeMail()))) {
                sysContact.setAlternativeMail(StringUtils.EMPTY);
                sysContact.setAlternativeMailDomain(StringUtils.EMPTY);
            }
        }
        crmConflictMigrationMapper.updateSysContactInfo(mergeCustomerContactList);
    }
}
