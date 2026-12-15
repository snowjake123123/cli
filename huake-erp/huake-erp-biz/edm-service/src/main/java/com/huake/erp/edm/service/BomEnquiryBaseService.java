package com.huake.erp.edm.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.vo.resp.CrmCustomerInfoForEnquiryVo;
import com.huake.erp.crm.vo.resp.CrmCustomerInsertRespVo;
import com.huake.erp.edm.dao.BomEnquiryBaseMapper;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.edm.entity.BomEnquiryBase;
import com.huake.erp.model.edm.entity.BomEnquiryContactInfo;
import com.huake.erp.model.edm.entity.BomEnquiryHandoverRecord;
import com.huake.erp.model.edm.vo.BomEnquiryArchivesReqVo;
import com.huake.erp.model.edm.vo.BomEnquiryCheckVo;
import com.huake.erp.model.edm.vo.BomEnquiryFilingReqVo;
import com.huake.erp.model.edm.vo.BomEnquiryHandOverVo;
import com.huake.erp.model.edm.vo.BomEnquiryHandoverRecordsPageReqVo;
import com.huake.erp.model.edm.vo.BomEnquiryPageReqVo;
import com.huake.erp.model.edm.vo.BomEnquiryUpsertVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryCheckRespVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryDetailRespVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryHandoverRecordsPageRespVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryPageRespVo;
import com.huake.erp.model.edm.vo.resp.BomKeyValueRespVo;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Slf4j
@Service
public class BomEnquiryBaseService extends ServiceImpl<BomEnquiryBaseMapper, BomEnquiryBase> implements IService<BomEnquiryBase> {

    @Resource
    private BomEnquiryContactInfoService enquiryContactInfoService;

    @Resource
    private BomEnquiryHandoverRecordService enquiryHandoverRecordService;

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Resource
    private SysContactService contactService;

    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;

    @Resource
    private SysContactService sysContactService;

    @Resource
    private SysFileService sysFileService;

    /**
     * 客户信息及联系人信息校验
     *
     * @param checkVo
     * @return
     */
    public BaseResult<BomEnquiryCheckRespVo> checkBeforeUpsert(BomEnquiryCheckVo checkVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BomEnquiryCheckRespVo respVo = new BomEnquiryCheckRespVo();

        Long customerId = checkVo.getCustomerId();
        //查询客户信息
        if (ObjectUtil.isNull(checkVo.getCustomerId())) {
            //通过名称查询本组织下是否存在
            String customerName = checkVo.getCustomerName();
            List<CrmCustomerInfoForEnquiryVo> customerInfos = crmCustomerBaseService.getCustomerInfoByCustomerName(customerName, user.getOrgId());

            if (CollUtil.isEmpty(customerInfos)) {
                //客户名称不存在，则无需回填客户信息及联系人信息；
                return BaseResult.ofSuccess(respVo);
            } else {
                Optional<CrmCustomerInfoForEnquiryVo> customerInfoOpt = customerInfos.stream()
                        .findFirst();
                if (customerInfoOpt.isPresent()) {
                    //客户名称存在，则回填客户信息
                    CrmCustomerInfoForEnquiryVo customerInfo = buildCustomerInfo(customerInfoOpt, respVo);
                    customerId = customerInfo.getCustomerId();
                }
            }
        } else {
            CrmCustomerBase customerBase = crmCustomerBaseService.getById(customerId);
            if (ObjectUtil.isNull(customerBase)) {
                respVo.setCustomerId(null);
                respVo.setCustomerCode(null);
            } else {
                if (!ObjectUtil.equals(customerBase.getCustomerName(), checkVo.getCustomerName())) {
                    //通过名称查询本组织下是否存在
                    List<CrmCustomerInfoForEnquiryVo> customerInfos = crmCustomerBaseService
                            .getCustomerInfoByCustomerName(checkVo.getCustomerName(), user.getOrgId());
                    if (CollUtil.isEmpty(customerInfos)) {
                        //客户名称不存在，则无需回填客户信息及联系人信息；
                        return BaseResult.ofSuccess(respVo);
                    } else {
                        Optional<CrmCustomerInfoForEnquiryVo> customerInfoOpt = customerInfos.stream()
                                .findFirst();
                        if (customerInfoOpt.isPresent()) {
                            //客户名称存在，则回填客户信息
                            CrmCustomerInfoForEnquiryVo customerInfo = buildCustomerInfo(customerInfoOpt, respVo);
                            customerId = customerInfo.getCustomerId();
                        }
                    }
                }
            }
        }

        //客户信息已确定，只需校验客户的联系人信息是否存在
        //获取该客户下联系人信息
        if (ObjectUtil.isNotNull(customerId)) {
            List<SysContactVo> contacts = contactService.getBaseMapper().getContactListByModuleIds(Collections.singletonList(customerId));
            if (CollUtil.isEmpty(contacts)) {
                //联系人信息不存在，则无需回填联系人信息
                return BaseResult.ofSuccess(respVo);
            }

            //邮箱存在
            if (CharSequenceUtil.isNotBlank(checkVo.getCommonMail())) {
                Optional<SysContactVo> hittingContactWithCommonMailOpt = contacts.stream()
                        .filter(item -> ObjectUtil.equals(item.getCommonMail(), checkVo.getCommonMail())
                                || ObjectUtil.equals(item.getAlternativeMail(), checkVo.getCommonMail()))
                        .findFirst();
                if (hittingContactWithCommonMailOpt.isPresent()) {
                    //寻找到对应的常用邮箱，回填联系人信息
                    buildContactInfo(hittingContactWithCommonMailOpt, respVo);
                    return BaseResult.ofSuccess(respVo);
                }
                if (CollUtil.isNotEmpty(checkVo.getContactTypeList())) {
                    List<Long> contactIds = contacts.stream().map(SysContactVo::getContactId).toList();
                    //需要判断其余联系方式
                    List<ContactTypeFiledValue> contactTypeFiledValues = contactTypeFiledValueService.getBaseMapper().selectListByContactIds(contactIds);
                    if (CollUtil.isEmpty(contactTypeFiledValues)) {
                        //联系人无其余联系方式，则无需回填联系人信息
                        respVo.setContactNeedReplace(Boolean.FALSE);
                        return BaseResult.ofSuccess(respVo);
                    }

                    //根据类型判断
                    Map<Long, List<ContactTypeFiledValue>> groupedContactTypeValues = contactTypeFiledValues.stream()
                            .collect(Collectors.groupingBy(ContactTypeFiledValue::getAuxId));

                    for (BomEnquiryContactInfo contactInfo : checkVo.getContactTypeList()) {
                        Optional<SysContactVo> matchingContact = findMatchingContact(groupedContactTypeValues, contactInfo, contacts);
                        if (matchingContact.isPresent()) {
                            buildContactInfo(matchingContact, respVo);
                            return BaseResult.ofSuccess(respVo);
                        }
                    }
                }
            } else {
                //邮箱不存在则校验其余信息
                checkOtherInfos(checkVo, user, contacts, respVo);
            }
        }
        return BaseResult.ofSuccess(respVo);
    }

    private void checkOtherInfos(BomEnquiryCheckVo checkVo, SecurityUserInfo user, List<SysContactVo> contacts, BomEnquiryCheckRespVo respVo) {
        if (CollUtil.isNotEmpty(checkVo.getContactTypeList())) {
            List<BomEnquiryContactInfo> contactTypeList = checkVo.getContactTypeList();
            List<ContactTypeFiledValue> contactTypeFiledValues = contactTypeList.stream()
                    .map(contactInfo -> {
                        ContactTypeFiledValue filedValue = new ContactTypeFiledValue();
                        BeanUtil.copyProperties(contactInfo, filedValue);
                        return filedValue;
                    })
                    .toList();
            // 检查是否有重复的联系方式
            List<ContactTypeFiledValue> duplicateValues = contactTypeFiledValueService.getDuplicateContactTypeFiledValue(contactTypeFiledValues,
                    null, user.getOrgId(), "Customer", null);
            handleDuplicateValues(duplicateValues, contacts, respVo);
        }
    }

    private static void handleDuplicateValues(List<ContactTypeFiledValue> duplicateValues,
                                              List<SysContactVo> contacts,
                                              BomEnquiryCheckRespVo respVo) {
        if (CollUtil.isNotEmpty(duplicateValues)) {
            //有重复数据，则回填联系人信息
            Long contactId = duplicateValues.get(0).getContactId();
            Optional<SysContactVo> hittingContactOpt = contacts.stream()
                    .filter(item -> item.getContactId().equals(contactId))
                    .findFirst();
            if (hittingContactOpt.isPresent()) {
                buildContactInfo(hittingContactOpt, respVo);
            }
        } else {
            //无重复数据，则无需回填联系人信息
            respVo.setContactNeedReplace(Boolean.FALSE);
        }
    }

    // 提取方法来查找符合条件的联系人
    private Optional<SysContactVo> findMatchingContact(
            Map<Long, List<ContactTypeFiledValue>> groupedContactTypeValues,
            BomEnquiryContactInfo contactInfo,
            List<SysContactVo> contacts) {

        // 获取指定类型的联系方式
        List<ContactTypeFiledValue> auxTypeValues = groupedContactTypeValues.getOrDefault(contactInfo.getAuxId(), Collections.emptyList());

        // 查找匹配的联系人ID
        Optional<Long> hittingContactId = auxTypeValues.stream()
                .filter(item -> item.getValue().equals(contactInfo.getValue()))
                .map(ContactTypeFiledValue::getContactId)
                .findFirst();

        // 查找对应的联系人信息
        if (hittingContactId.isPresent()) {
            return contacts.stream()
                    .filter(item -> item.getContactId().equals(hittingContactId.get()))
                    .findFirst();
        }

        return Optional.empty();
    }

    private static void buildContactInfo(Optional<SysContactVo> hittingContactWithCommonMailOpt, BomEnquiryCheckRespVo respVo) {
        SysContactVo sysContactVo = hittingContactWithCommonMailOpt.get();
        respVo.setContactNeedReplace(Boolean.TRUE);
        respVo.setContactId(sysContactVo.getContactId());
        respVo.setContactName(sysContactVo.getContactName());
        respVo.setContactSex(sysContactVo.getSex());
        respVo.setContactPost(sysContactVo.getDuty());
    }

    @NotNull
    private static CrmCustomerInfoForEnquiryVo buildCustomerInfo(Optional<CrmCustomerInfoForEnquiryVo> customerInfoOpt, BomEnquiryCheckRespVo respVo) {
        CrmCustomerInfoForEnquiryVo customerInfo = customerInfoOpt.get();
        respVo.setCustomerNeedReplace(Boolean.TRUE);
        respVo.setCustomerId(customerInfo.getCustomerId());
        respVo.setCustomerCode(customerInfo.getCustomerCode());
        respVo.setCustomerName(customerInfo.getCustomerName());
        respVo.setCountryId(customerInfo.getCountryId());
        respVo.setCountryName(customerInfo.getCountryName());
        respVo.setCustomerSource(customerInfo.getCustomerSource());
        respVo.setCustomerSourceType(customerInfo.getCustomerSourceType());
        respVo.setCustomerSourceName(customerInfo.getCustomerSourceName());
        return customerInfo;
    }

    public BaseResult<Page<BomEnquiryPageRespVo>> pageQuery(BomEnquiryPageReqVo pageVo) {
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotNull(pageVo.getCreateTimeEnd())) {
            pageVo.setCreateTimeEnd(DateUtil.endOfDay(pageVo.getCreateTimeEnd()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (ObjectUtil.isNotNull(pageVo.getOrgId())) {
            pageVo.setOrgId(user.getOrgId());
        }
        pageVo.setLoginUserId(user.getUserId());
        if (CollUtil.isNotEmpty(pageVo.getEnquiryStatusList()) && pageVo.getEnquiryStatusList().size() == 1) {
            Integer status = pageVo.getEnquiryStatusList().get(0);
            if (status.equals(0)) {
                pageVo.setIsHandover(Boolean.FALSE);
            } else if (status.equals(1)) {
                pageVo.setIsHandover(Boolean.TRUE);
            }
        }
        Page<BomEnquiryPageReqVo> reqPage = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        Page<BomEnquiryPageRespVo> respPage = baseMapper.findList(pageVo, reqPage);
        if (CollUtil.isEmpty(respPage.getRecords())) {
            return BaseResult.ofSuccess(respPage);
        }
        //处理 处理进展查询结果(排除掉客户id为空 及没有被分配人的询盘信息)
        List<BomEnquiryPageRespVo> otherEnquiryRecords = respPage.getRecords().stream()
                .filter(item -> ObjectUtil.isNotNull(item.getCustomerId()) && ObjectUtil.isNotNull(item.getRecipientId())).toList();
        Map<Long, Integer> totalCountForOrders = new HashMap<>();
        Map<Long, Integer> totalCountFromSaleQuotation = new HashMap<>();
        Map<Long, Integer> totalCountFromRelation = new HashMap<>();
        if (CollUtil.isNotEmpty(otherEnquiryRecords)) {
            //查询所有客户的销售状态
            List<BomKeyValueRespVo> countForOrdersResult = baseMapper.getTotalCountForOrders(otherEnquiryRecords);
            Map<Long, Integer> totalCountForOrders1 = countForOrdersResult.stream()
                    .collect(Collectors.toMap(BomKeyValueRespVo::getId, BomKeyValueRespVo::getTotalCount));

            if (CollUtil.isNotEmpty(totalCountForOrders1)) {
                totalCountForOrders.putAll(totalCountForOrders1);
            }

            //筛选出剩余的询盘计划，查询对应的所有客户的报价状态
            List<BomEnquiryPageRespVo> filteredEnquiryList = otherEnquiryRecords.stream()
                    .filter(item -> !totalCountForOrders.containsKey(item.getId())).toList();
            if (CollUtil.isNotEmpty(filteredEnquiryList)) {
                List<BomKeyValueRespVo> countFromSaleQuotationResult = baseMapper.getTotalCountFromSaleQuotation(filteredEnquiryList);
                Map<Long, Integer> totalCountFromSaleQuotation1 = countFromSaleQuotationResult.stream()
                        .collect(Collectors.toMap(BomKeyValueRespVo::getId, BomKeyValueRespVo::getTotalCount));
                if (CollUtil.isNotEmpty(totalCountFromSaleQuotation1)) {
                    totalCountFromSaleQuotation.putAll(totalCountFromSaleQuotation1);
                }
            }

            //筛选出剩余的询盘计划，查询对应客户的联系人信息
            List<BomEnquiryPageRespVo> unclaimedEnquiryList = otherEnquiryRecords.stream()
                    .filter(item -> !totalCountForOrders.containsKey(item.getId())
                            && !totalCountFromSaleQuotation.containsKey(item.getId())).toList();

            // 获取所有的客户列表，根据客户查询对应的邮箱列表
            if (CollUtil.isNotEmpty(unclaimedEnquiryList)) {
                List<Long> customerIds = unclaimedEnquiryList.stream().map(BomEnquiryPageRespVo::getCustomerId).distinct().toList();
                List<CrmCustomerBase> crmCustomerBases = crmCustomerBaseService.getBaseMapper()
                        .selectList(new LambdaQueryWrapper<CrmCustomerBase>()
                                .in(CrmCustomerBase::getCustomerId, customerIds).eq(CrmCustomerBase::getOrgId, user.getOrgId()));
                Map<Long, Date> customerContactMap = crmCustomerBases.stream()
                        .filter(item -> ObjectUtil.isNotNull(item.getContactTime()))
                        .collect(Collectors.toMap(CrmCustomerBase::getCustomerId, CrmCustomerBase::getContactTime));

                for (BomEnquiryPageRespVo bomEnquiryPageRespVo : unclaimedEnquiryList) {
                    if (ObjectUtil.isNotNull(bomEnquiryPageRespVo.getHandoverTime())
                            && customerContactMap.containsKey(bomEnquiryPageRespVo.getCustomerId())) {
                        Date contactTime = customerContactMap.get(bomEnquiryPageRespVo.getCustomerId());
                        if (DateUtil.compare(bomEnquiryPageRespVo.getHandoverTime(), contactTime) < 0) {
                            totalCountFromRelation.put(bomEnquiryPageRespVo.getId(), 1);
                        }
                    }
                }
            }
        }

        //查询联系方式
        List<Long> enquiryIds = respPage.getRecords().stream().map(BomEnquiryPageRespVo::getId).toList();
        List<BomEnquiryContactInfo> bomEnquiryContactInfos = enquiryContactInfoService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BomEnquiryContactInfo>()
                        .in(BomEnquiryContactInfo::getEnquiryId, enquiryIds));
        Map<Long, List<BomEnquiryContactInfo>> contactListMap = new HashMap<>(enquiryIds.size());
        if (CollUtil.isNotEmpty(bomEnquiryContactInfos)) {
            Map<Long, List<BomEnquiryContactInfo>> collect = bomEnquiryContactInfos.stream()
                    .collect(Collectors.groupingBy(BomEnquiryContactInfo::getEnquiryId));
            if (CollUtil.isNotEmpty(collect)) {
                contactListMap.putAll(collect);
            }
        }

        fillOtherInfos(respPage, contactListMap, totalCountForOrders, totalCountFromSaleQuotation, totalCountFromRelation);

        return BaseResult.ofSuccess(respPage);
    }

    private static void fillOtherInfos(Page<BomEnquiryPageRespVo> respPage,
                                       Map<Long, List<BomEnquiryContactInfo>> contactListMap,
                                       Map<Long, Integer> totalCountForOrders,
                                       Map<Long, Integer> totalCountFromSaleQuotation,
                                       Map<Long, Integer> totalCountFromRelation) {
        for (BomEnquiryPageRespVo enquiryPageRespVo : respPage.getRecords()) {

            // 设置分发记录标识
            if (ObjectUtil.isNotNull(enquiryPageRespVo.getHandoverTime())) {
                enquiryPageRespVo.setHasRecodes(Boolean.TRUE);
            } else {
                enquiryPageRespVo.setHasRecodes(Boolean.FALSE);
            }

            // 设置相关联系人的联系方式
            if (contactListMap.containsKey(enquiryPageRespVo.getId())) {
                enquiryPageRespVo.setContactTypeList(contactListMap.get(enquiryPageRespVo.getId()));
            }

            //设置处理进展
            if (ObjectUtil.isNull(enquiryPageRespVo.getCustomerId())) {
                enquiryPageRespVo.setTreatmentProgress(0L);
                continue;
            }
            //1.客户已建档，但是未分发，则没有分发时间，则状态为已建档 2.客户有分发时间，但是没有被分管人，则为取消分发操作，则状态为已建档
            if (ObjectUtil.isNull(enquiryPageRespVo.getRecipientId()) || ObjectUtil.isNull(enquiryPageRespVo.getHandoverTime())) {
                enquiryPageRespVo.setTreatmentProgress(1L);
                continue;
            }

            //查询是否有销售记录
            if (totalCountForOrders.containsKey(enquiryPageRespVo.getId())) {
                Integer i = totalCountForOrders.get(enquiryPageRespVo.getId());
                if (i > 0) {
                    enquiryPageRespVo.setTreatmentProgress(4L);
                    continue;
                }
            }

            //查询是否有报价记录
            if (totalCountFromSaleQuotation.containsKey(enquiryPageRespVo.getId())) {
                Integer i = totalCountFromSaleQuotation.get(enquiryPageRespVo.getId());
                if (i > 0) {
                    enquiryPageRespVo.setTreatmentProgress(3L);
                    continue;
                }
            }

            //查询是否有跟进记录
            if (totalCountFromRelation.containsKey(enquiryPageRespVo.getId())) {
                Integer i = totalCountFromRelation.get(enquiryPageRespVo.getId());
                if (i > 0) {
                    enquiryPageRespVo.setTreatmentProgress(2L);
                    continue;
                }
            }
            enquiryPageRespVo.setTreatmentProgress(1L);
        }
    }

    public BaseResult<BomEnquiryDetailRespVo> detail(Long id) {
        BomEnquiryBase enquiryBase = baseMapper.selectById(id);
        // 询价单属于其它组织时按无数据处理，避免用其它组织的单号查看询价单
        if (ObjectUtil.isNull(enquiryBase) || !ObjectUtil.equals(enquiryBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(EdmErrorCode.CHOOSE_ENQUIRY_NOT_EXIST);
        }
        BomEnquiryDetailRespVo detail = new BomEnquiryDetailRespVo();
        BeanUtil.copyProperties(enquiryBase, detail);
        SecurityUserInfo user = SecurityUtil.getUser();
        detail.setEnquiryStatus(1);
        if (ObjectUtil.isNotNull(detail.getRecipientId())
                && !ObjectUtil.equals(detail.getRecipientId(), detail.getDispenserId())
                && ObjectUtil.equals(detail.getRecipientId(), user.getUserId())) {
            detail.setEnquiryStatus(0);
        }
        if (ObjectUtil.isNull(detail.getRecipientId())) {
            detail.setEnquiryStatus(0);
        }
        List<BomEnquiryContactInfo> bomEnquiryContactInfos = enquiryContactInfoService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BomEnquiryContactInfo>()
                        .eq(BomEnquiryContactInfo::getEnquiryId, id));
        detail.setContactTypeList(bomEnquiryContactInfos);
        return BaseResult.ofSuccess(detail);
    }

    public BaseResult<List<DownListVo>> countries(BomEnquiryPageReqVo pageVo) {
        if (ObjectUtil.isNotNull(pageVo.getCreateTimeEnd())) {
            pageVo.setCreateTimeEnd(DateUtil.endOfDay(pageVo.getCreateTimeEnd()));
        }
        return BaseResult.ofSuccess(baseMapper.countries(pageVo));
    }

    public BaseResult<List<DownListVo>> sources(BomEnquiryPageReqVo pageVo) {
        if (ObjectUtil.isNotNull(pageVo.getCreateTimeEnd())) {
            pageVo.setCreateTimeEnd(DateUtil.endOfDay(pageVo.getCreateTimeEnd()));
        }
        return BaseResult.ofSuccess(baseMapper.sources(pageVo));
    }

    public BaseResult<Page<BomEnquiryHandoverRecordsPageRespVo>> handoverRecords(BomEnquiryHandoverRecordsPageReqVo reqVo) {

        Page<BomEnquiryHandoverRecordsPageRespVo> result = enquiryHandoverRecordService.handoverRecords(reqVo);
        if (CollUtil.isEmpty(result.getRecords())) {
            return BaseResult.ofSuccess(result);
        }

        // 提取所有不同的recipientId
        List<BomEnquiryHandoverRecordsPageRespVo> records = result.getRecords();
        List<Long> recipientIds = records.stream().filter(Objects::nonNull)
                .map(BomEnquiryHandoverRecordsPageRespVo::getRecipientId).distinct().toList();

        // 根据recipientId查询本月的分发记录
        Date now = new Date();
        Date beginOfMonth = DateUtil.beginOfMonth(now);
        Date endOfMonth = DateUtil.endOfMonth(now);

        List<BomEnquiryHandoverRecord> bomEnquiryHandoverRecords = enquiryHandoverRecordService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BomEnquiryHandoverRecord>()
                        .in(BomEnquiryHandoverRecord::getRecipientId, recipientIds)
                        .ge(BomEnquiryHandoverRecord::getDispenserTime, beginOfMonth)
                        .lt(BomEnquiryHandoverRecord::getDispenserTime, endOfMonth));
        Map<Long, Long> recipientCountMap = bomEnquiryHandoverRecords.stream()
                .collect(Collectors.groupingBy(BomEnquiryHandoverRecord::getRecipientId, Collectors.counting()));
        //回填月分发次数
        records.forEach(item -> item.setRecordsMonthCount(recipientCountMap.getOrDefault(item.getRecipientId(), 0L)));

        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Object> handover(BomEnquiryHandOverVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long createBy = user.getCreateBy();
        //保存 | 修改询盘内容及联系人信息
        if (ObjectUtil.isNotNull(upsertVo.getId())) {
            BomEnquiryBase enquiryBase = baseMapper.selectById(upsertVo.getId());
            //当前操作人是创建人,则允许修改
            //权限校验
            Long recipientId = enquiryBase.getRecipientId();
            Long dispenserId = enquiryBase.getDispenserId();
            createBy = enquiryBase.getCreateBy();
            if (ObjectUtil.isNull(recipientId) &&
                    ((ObjectUtil.isNotNull(dispenserId) &&
                            !Objects.equals(enquiryBase.getDispenserId(), user.getUserId()))
                            || (ObjectUtil.isNull(dispenserId) && !Objects.equals(enquiryBase.getCreateBy(), user.getUserId())))) {
                return BaseResult.ofFail(EdmErrorCode.ONLY_HANDOVER_PERSON_CAN_EDIT);
            }
            if (ObjectUtil.isNotNull(recipientId) && (!Objects.equals(recipientId, user.getUserId()))) {
                return BaseResult.ofFail(EdmErrorCode.ONLY_HANDOVER_PERSON_CAN_EDIT);
            }
            if (ObjectUtil.isNotNull(recipientId) && Objects.equals(recipientId, enquiryBase.getDispenserId())) {
                return BaseResult.ofFail(EdmErrorCode.E69832);
            }
            if (Boolean.FALSE.equals(upsertVo.getFromLine())) {
                //修改
                if (Objects.equals(enquiryBase.getCreateBy(), user.getUserId())) {
                    BomEnquiryUpsertVo bomEnquiryUpsertVo = new BomEnquiryUpsertVo();
                    BeanUtil.copyProperties(upsertVo, bomEnquiryUpsertVo);
                    bomEnquiryUpsertVo.setId(upsertVo.getId());
                    edit(bomEnquiryUpsertVo);
                }
            }
            upsertVo.setEnquiryCode(enquiryBase.getEnquiryCode());
        } else {
            //新增
            BaseResult<BomEnquiryBase> add = add(upsertVo);
            if (add.isSuccess()) {
                upsertVo.setId(add.getData().getId());
                upsertVo.setEnquiryCode(add.getData().getEnquiryCode());
            }
        }

        //修改被分发人及分发人信息
        update(new LambdaUpdateWrapper<BomEnquiryBase>()
                .set(BomEnquiryBase::getRecipientId, upsertVo.getRecipientId())
                .set(BomEnquiryBase::getRecipientName, upsertVo.getRecipientName())
                .set(BomEnquiryBase::getRecipientDeptName, upsertVo.getRecipientDeptName())
                .set(BomEnquiryBase::getDispenserId, user.getUserId())
                .set(BomEnquiryBase::getDispenserName, user.getRealName())
                .eq(BomEnquiryBase::getId, upsertVo.getId()));

        //新增分发记录
        BomEnquiryHandoverRecord handoverRecord = new BomEnquiryHandoverRecord();
        handoverRecord.setEnquiryId(upsertVo.getId());
        handoverRecord.setRecipientId(upsertVo.getRecipientId());
        handoverRecord.setRecipientName(upsertVo.getRecipientName());
        handoverRecord.setRecipientDeptName(upsertVo.getRecipientDeptName());
        handoverRecord.setDispenserId(user.getUserId());
        handoverRecord.setDispenserName(user.getRealName());
        handoverRecord.setDispenserTime(new Date());
        handoverRecord.setOrgId(user.getOrgId());
        enquiryHandoverRecordService.save(handoverRecord);

        //发送推送消息至被分发人
        MessagePushParam pushParam = new MessagePushParam(Lists.newArrayList(upsertVo.getRecipientId()));
        MessageBodyParam messageBodyParam = new MessageBodyParam();
        messageBodyParam.setContentParams(new Object[]{upsertVo.getEnquiryCode()});
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(upsertVo.getId(), BizSourceBillTypeEnum.ENQUIRY, upsertVo.getEnquiryCode(), createBy));
        pushParam.setBodyParam(messageBodyParam);
        MessagePushUtil.syncPushMessage(MessageKeyEnum.ENQUIRY_RECIPIENT_MSG, pushParam);

        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> handoverCheck(Long id) {
        BomEnquiryBase enquiryBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(enquiryBase)) {
            return BaseResult.ofFail(EdmErrorCode.CHOOSE_ENQUIRY_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long recipientId = enquiryBase.getRecipientId();
        Long dispenserId = enquiryBase.getDispenserId();
        if (ObjectUtil.isNull(recipientId) &&
                ((ObjectUtil.isNotNull(dispenserId) &&
                        !Objects.equals(enquiryBase.getDispenserId(), user.getUserId()))
                        || (ObjectUtil.isNull(dispenserId) && !Objects.equals(enquiryBase.getCreateBy(), user.getUserId())))) {
            return BaseResult.ofFail(EdmErrorCode.ONLY_HANDOVER_PERSON_CAN_EDIT);
        }
        if (ObjectUtil.isNotNull(recipientId) && (!Objects.equals(recipientId, user.getUserId()))) {
            return BaseResult.ofFail(EdmErrorCode.ONLY_HANDOVER_PERSON_CAN_EDIT);
        }
        if (ObjectUtil.isNotNull(recipientId) && Objects.equals(recipientId, enquiryBase.getDispenserId())) {
            return BaseResult.ofFail(EdmErrorCode.E69832);
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> handoverCancel(Long id) {
        //权限校验
        SecurityUserInfo user = SecurityUtil.getUser();

        BomEnquiryBase enquiryBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(enquiryBase)) {
            return BaseResult.ofFail(EdmErrorCode.CHOOSE_ENQUIRY_NOT_EXIST);
        }
        if (ObjectUtil.isNull(enquiryBase.getRecipientId())) {
            return BaseResult.ofFail(EdmErrorCode.E69833);
        }
        //获取分发记录
        List<BomEnquiryHandoverRecord> records = enquiryHandoverRecordService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BomEnquiryHandoverRecord>()
                        .eq(BomEnquiryHandoverRecord::getEnquiryId, id)
                        .orderByDesc(BomEnquiryHandoverRecord::getDispenserTime));
        if (!ObjectUtil.equals(enquiryBase.getDispenserId(), user.getUserId())) {
            if (ObjectUtil.equals(enquiryBase.getRecipientId(), user.getUserId())) {
                return BaseResult.ofFail(EdmErrorCode.E69833);
            }
            if (records.size() == 1) {
                return BaseResult.ofFail(EdmErrorCode.ENQUIRY_ALREADY_HANDOVER);
            } else {
                List<Long> dispenserIds = records.stream().map(BomEnquiryHandoverRecord::getDispenserId).toList();
                if (dispenserIds.contains(user.getUserId())) {
                    return BaseResult.ofFail(EdmErrorCode.ENQUIRY_ALREADY_HANDOVER_TWICE);
                }
                return BaseResult.ofFail(EdmErrorCode.ENQUIRY_ALREADY_HANDOVER);
            }
        }
        //获取分发记录
        if (records.size() == 1) {
            //删除所有的分发记录
            enquiryHandoverRecordService.deleteByEnquiryId(id);
            //修改基本信息中分发人信息
            baseMapper.updateRecipientInfo(id);
        } else {
            //删除掉第一条
            enquiryHandoverRecordService.removeById(records.get(0).getId());
            //获取第二条信息中的被分发人及分发人 回填基本信息
            BomEnquiryHandoverRecord bomEnquiryHandoverRecord = records.get(1);
            enquiryBase.setRecipientId(bomEnquiryHandoverRecord.getRecipientId());
            enquiryBase.setRecipientName(bomEnquiryHandoverRecord.getRecipientName());
            enquiryBase.setRecipientDeptName(bomEnquiryHandoverRecord.getRecipientDeptName());
            enquiryBase.setDispenserId(bomEnquiryHandoverRecord.getDispenserId());
            enquiryBase.setDispenserName(bomEnquiryHandoverRecord.getDispenserName());
            baseMapper.updateById(enquiryBase);
        }


        return BaseResult.ofSuccess();
    }

    public BaseResult<BomEnquiryBase> add(BomEnquiryUpsertVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        BomEnquiryBase enquiryBase = new BomEnquiryBase();
        BeanUtil.copyProperties(upsertVo, enquiryBase);
        long enquiryId = IdWorker.getId();
        enquiryBase.setId(enquiryId);
        enquiryBase.setCreateName(user.getRealName());
        enquiryBase.setOrgId(user.getOrgId());
        baseMapper.insert(enquiryBase);

        //处理联系人信息
        List<BomEnquiryContactInfo> contactTypeList = upsertVo.getContactTypeList();
        if (CollUtil.isNotEmpty(contactTypeList)) {
            List<BomEnquiryContactInfo> list = new ArrayList<>();
            if (CollUtil.isNotEmpty(contactTypeList)) {
                for (BomEnquiryContactInfo contactInfo : contactTypeList) {
                    BomEnquiryContactInfo enquiryContactInfo = buildContactInfo(contactInfo, enquiryId, user);
                    list.add(enquiryContactInfo);
                }
            }
            enquiryContactInfoService.saveBatch(list);
        }

        BizFileReq fileReq = upsertVo.getFileReq();
        if (Objects.nonNull(fileReq)) {
            fileReq.setObjId(upsertVo.getId());
            sysFileService.updateFileRelated(fileReq);
        }
        return BaseResult.ofSuccess(enquiryBase);
    }

    @NotNull
    private static BomEnquiryContactInfo buildContactInfo(BomEnquiryContactInfo contactInfo,
                                                          long enquiryId,
                                                          SecurityUserInfo user) {
        BomEnquiryContactInfo enquiryContactInfo = new BomEnquiryContactInfo();
        enquiryContactInfo.setEnquiryId(enquiryId);
        enquiryContactInfo.setAuxId(contactInfo.getAuxId());
        enquiryContactInfo.setAuxName(contactInfo.getAuxName());
        enquiryContactInfo.setContactTypeCode(contactInfo.getContactTypeCode());
        enquiryContactInfo.setValue(contactInfo.getValue());
        enquiryContactInfo.setOrgId(user.getOrgId());
        enquiryContactInfo.setTenantId(user.getTenantId());
        return enquiryContactInfo;
    }

    public BaseResult<BomEnquiryBase> edit(BomEnquiryUpsertVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BomEnquiryBase enquiryBase = baseMapper.selectById(upsertVo.getId());
        if (ObjectUtil.isNull(enquiryBase)) {
            return BaseResult.ofFail(EdmErrorCode.CHOOSE_ENQUIRY_NOT_EXIST);
        }
        if (ObjectUtil.isNotNull(enquiryBase.getRecipientId())) {
            return BaseResult.ofFail(EdmErrorCode.ALREADY_HANDOVER_CAN_NOT_EDIT);
        }
        if (!ObjectUtil.equals(user.getUserId(), enquiryBase.getCreateBy())) {
            return BaseResult.ofFail(EdmErrorCode.ONLY_CREATE_PERSON_CAN_EDIT);
        }

        //替换可修改参数
        buildEditBaseInfo(upsertVo, enquiryBase, user);
        baseMapper.updateById(enquiryBase);

        // 联系记录处理
        enquiryContactInfoService.deleteByEnquiryId(enquiryBase.getId());
        List<BomEnquiryContactInfo> contactTypeList = upsertVo.getContactTypeList();
        if (CollUtil.isNotEmpty(contactTypeList)) {
            List<BomEnquiryContactInfo> list = new ArrayList<>(contactTypeList.size());
            if (CollUtil.isNotEmpty(contactTypeList)) {
                for (BomEnquiryContactInfo contactInfo : contactTypeList) {
                    BomEnquiryContactInfo enquiryContactInfo = buildContactInfo(contactInfo, upsertVo.getId(), user);
                    list.add(enquiryContactInfo);
                }
            }
            enquiryContactInfoService.saveBatch(list);
        }

        // 更新文件附件
        BizFileReq fileReq = upsertVo.getFileReq();
        if (Objects.nonNull(fileReq)) {
            fileReq.setObjId(upsertVo.getId());
            sysFileService.updateFileRelated(fileReq);
        }
        return BaseResult.ofSuccess();
    }

    private static void buildEditBaseInfo(BomEnquiryUpsertVo upsertVo, BomEnquiryBase enquiryBase, SecurityUserInfo user) {
        enquiryBase.setCustomerId(upsertVo.getCustomerId());
        enquiryBase.setCustomerCode(upsertVo.getCustomerCode());
        enquiryBase.setCustomerName(upsertVo.getCustomerName());
        enquiryBase.setCountryId(upsertVo.getCountryId());
        enquiryBase.setCountryName(upsertVo.getCountryName());
        enquiryBase.setCustomerSource(upsertVo.getCustomerSource());
        enquiryBase.setCustomerSourceType(upsertVo.getCustomerSourceType());
        enquiryBase.setCustomerSourceName(upsertVo.getCustomerSourceName());
        enquiryBase.setContactId(upsertVo.getContactId());
        enquiryBase.setContactName(upsertVo.getContactName());
        enquiryBase.setContactSex(upsertVo.getContactSex());
        enquiryBase.setContactPost(upsertVo.getContactPost());
        enquiryBase.setCommonMail(upsertVo.getCommonMail());
        enquiryBase.setInquiryContent(upsertVo.getInquiryContent());
        enquiryBase.setUpdateBy(user.getUserId());
        enquiryBase.setUpdateTime(new Date());
    }

    public BaseResult<Integer> deleteById(List<Long> idList) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BomEnquiryBase> bomEnquiryBases = baseMapper.selectList(new LambdaQueryWrapper<BomEnquiryBase>()
                .in(BomEnquiryBase::getId, idList).eq(BomEnquiryBase::getDeleteFlag, 0)
                .eq(BomEnquiryBase::getOrgId, user.getOrgId()));
        if (!ObjectUtil.equals(idList.size(), bomEnquiryBases.size())) {
            return BaseResult.ofFail(EdmErrorCode.ERROR_INFO_EXIST);
        }
        for (BomEnquiryBase bomEnquiryBase : bomEnquiryBases) {
            if (bomEnquiryBase.getRecipientId() != null) {
                return BaseResult.ofFail(EdmErrorCode.ALREADY_HANDOVER_CAN_NOT_DELETE);
            }
            if (!ObjectUtil.equals(bomEnquiryBase.getCreateBy(), user.getUserId())) {
                return BaseResult.ofFail(EdmErrorCode.ALREADY_HANDOVER_CAN_NOT_DELETE);
            }
        }
        sysFileService.deleteFileByObjIds(idList);
        return BaseResult.ofSuccess(baseMapper.deleteByIds(idList));
    }

    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.ADD)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> customerFiling(BomEnquiryFilingReqVo filingReqVo) {
        BomEnquiryBase enquiryBase = baseMapper.selectById(filingReqVo.getEnquiryId());
        if (ObjectUtil.isNull(enquiryBase)) {
            return BaseResult.ofFail(EdmErrorCode.CHOOSE_ENQUIRY_NOT_EXIST);
        }
        if (ObjectUtil.isNotNull(enquiryBase.getCustomerId())) {
            return BaseResult.ofFail(EdmErrorCode.CUSTOMER_ALREADY_EXIST);
        }

        BaseResult<Object> insert = crmCustomerBaseService.insert(filingReqVo);
        if (!insert.isSuccess()) {
            return insert;
        }
        CrmCustomerInsertRespVo respVo = (CrmCustomerInsertRespVo) insert.getData();
        if (ObjectUtil.equals(enquiryBase.getCustomerName(), respVo.getCustomerName())) {
            enquiryBase.setCustomerId(respVo.getCustomerId());
            enquiryBase.setCustomerCode(respVo.getCustomerCode());

            List<SysContact> customerContact = sysContactService.getBaseMapper().selectList(new LambdaQueryWrapper<SysContact>()
                    .eq(SysContact::getModuleId, respVo.getCustomerId())
                    .eq(SysContact::getModuleName, "Customer")
                    .eq(SysContact::getContactStatus, 0));
            Optional.ofNullable(customerContact)
                    .filter(list -> !list.isEmpty())
                    .flatMap(list -> Optional.ofNullable(list.get(0)))
                    .ifPresent(contact -> {
                        enquiryBase.setContactId(contact.getContactId());
                        enquiryBase.setContactName(contact.getContactName());
                        enquiryBase.setContactSex(contact.getSex());
                        enquiryBase.setContactPost(contact.getDuty());
                    });
            baseMapper.updateById(enquiryBase);
        }

        CrmCustomerInsertRespVo result = new CrmCustomerInsertRespVo();
        result.setCustomerId(respVo.getCustomerId());
        return BaseResult.ofSuccess(result);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> contactArchives(BomEnquiryArchivesReqVo archivesReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BomEnquiryBase enquiryBase = baseMapper.selectById(archivesReqVo.getEnquiryId());
        if (ObjectUtil.isNull(enquiryBase)) {
            return BaseResult.ofFail(EdmErrorCode.CHOOSE_ENQUIRY_NOT_EXIST);
        }
        if (ObjectUtil.isNotNull(enquiryBase.getContactId())) {
            return BaseResult.ofFail(EdmErrorCode.CONTACT_ALREADY_EXIST);
        }
        archivesReqVo.setModuleId(enquiryBase.getCustomerId());
        archivesReqVo.setModuleName("Customer");
        archivesReqVo.setCreateBy(user.getUserId());
        archivesReqVo.setOrgId(user.getOrgId());
        archivesReqVo.setTenantId(user.getTenantId());
        BaseResult<Object> insert = sysContactService.insert(archivesReqVo);
        if (!insert.isSuccess()) {
            return BaseResult.ofFail(insert.errorCode());
        }
        SysContact contact = (SysContact) insert.getData();
        //回填数据到出运计划单
        //同步基础信息中联系人信息
        enquiryBase.setContactId(contact.getContactId());
        enquiryBase.setContactName(contact.getContactName());
        enquiryBase.setContactSex(contact.getSex());
        enquiryBase.setContactPost(contact.getDuty());
        enquiryBase.setCommonMail(contact.getCommonMail());
        baseMapper.updateById(enquiryBase);
        //同步联系人联系信息到询盘中
        enquiryContactInfoService.deleteByEnquiryId(enquiryBase.getId());
        List<ContactTypeFiledValue> contactTypeList = archivesReqVo.getContactTypeList();
        if (CollUtil.isNotEmpty(contactTypeList)) {
            List<BomEnquiryContactInfo> insertList = buildContactInfos(contactTypeList, enquiryBase, user);
            enquiryContactInfoService.saveBatch(insertList);
        }

        return BaseResult.ofSuccess();
    }

    @NotNull
    private static List<BomEnquiryContactInfo> buildContactInfos(List<ContactTypeFiledValue> contactTypeList,
                                                                 BomEnquiryBase enquiryBase, SecurityUserInfo user) {
        List<BomEnquiryContactInfo> insertList = new ArrayList<>();
        for (ContactTypeFiledValue contactTypeFiledValue : contactTypeList) {
            if (!ObjectUtil.equals("LANDLINE_PHONE", contactTypeFiledValue.getContactTypeCode())
                    && !ObjectUtil.equals("WORK_PHONE", contactTypeFiledValue.getContactTypeCode())) {
                BomEnquiryContactInfo contactInfo = new BomEnquiryContactInfo();
                contactInfo.setEnquiryId(enquiryBase.getId());
                contactInfo.setAuxId(contactTypeFiledValue.getAuxId());
                contactInfo.setAuxName(contactTypeFiledValue.getAuxName());
                contactInfo.setContactTypeCode(contactTypeFiledValue.getContactTypeCode());
                contactInfo.setValue(contactTypeFiledValue.getValue());
                contactInfo.setOrgId(user.getOrgId());
                contactInfo.setTenantId(user.getTenantId());
                insertList.add(contactInfo);
            }
        }
        return insertList;
    }

    public BaseResult<List<CrmCustomerInfoForEnquiryVo>> customerList(KeywordVo keyword) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(crmCustomerBaseService.getBaseMapper()
                .fuzzySearchCustomerInfoByCustomerName(keyword.getKeyword(), user.getOrgId()));
    }
}

