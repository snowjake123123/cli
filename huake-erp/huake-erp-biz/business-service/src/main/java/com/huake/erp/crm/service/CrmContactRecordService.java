package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.ArchiveContactUpsertVo;
import com.huake.erp.crm.dao.CrmContactRecordMapper;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmContactRecordRedFlagUpsertVo;
import com.huake.erp.crm.vo.req.CrmContactRecordUpsertVo;
import com.huake.erp.crm.vo.req.CrmOperationStatisticReqVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordDetailVo;
import com.huake.erp.crm.vo.resp.CrmContactRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmUserContactRecordVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmFollowupLedgerService;
import com.huake.erp.system.service.SysContactService;
import org.apache.commons.compress.utils.Lists;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 客户联系记录信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-04-10
 */
@Service
public class CrmContactRecordService extends ServiceImpl<CrmContactRecordMapper, CrmContactRecord> {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private CrmFollowupLedgerService crmFollowupLedgerService;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * 客户联系记录新增
     *
     * @param upsertVo 参数
     * @return 返回结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(CrmContactRecordUpsertVo upsertVo) {
        // 数据校验 客户是否存在及正确
        upsertVo.setCurrentCustomerId(upsertVo.getCustomerId());
        BaseResult<Object> result = checkBaseData(upsertVo);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 联系记录新增
        CrmContactRecord recordUpsertVo = new CrmContactRecordUpsertVo();
        BeanUtil.copyProperties(upsertVo, recordUpsertVo);
        SecurityUserInfo user = SecurityUtil.getUser();
        recordUpsertVo.setCreateName(user.getOriginalUser().getRealName());
        recordUpsertVo.setCreateBy(user.getOriginalUser().getUserId());
        recordUpsertVo.setCreateTime(new Date());
        recordUpsertVo.setRecordId(IdWorker.getId());

        // 附件处理
        upsertVo.setRecordId(recordUpsertVo.getRecordId());
        handleFile(upsertVo);

        // 新增联系记录
        setAttachment(recordUpsertVo);
        save(recordUpsertVo);
        crmFollowedUpCommonService.recordContactSuccess(recordUpsertVo, user.getOrgId(), user.getTenantId());

        // 更新覆盖联系人信息
        updateContactType(upsertVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 客户联系记录修改
     *
     * @param upsertVo 参数
     * @return 返回结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(CrmContactRecordUpsertVo upsertVo) {
        // 数据校验 客户是否存在及正确
        BaseResult<Object> result = checkBaseData(upsertVo);
        if (Objects.nonNull(result)) {
            return result;
        }

        result = checkAffiliation(upsertVo.getRecordId());
        if (Objects.nonNull(result)) {
            return result;
        }
        // 附件处理
        handleFile(upsertVo);

        // 联系记录新增
        CrmContactRecord recordUpsertVo = new CrmContactRecordUpsertVo();
        BeanUtil.copyProperties(upsertVo, recordUpsertVo);
        setAttachment(recordUpsertVo);
        recordUpsertVo.setCreateTime(null);
        recordUpsertVo.setCreateBy(null);
        updateById(recordUpsertVo);


        // 更新覆盖联系人信息
        updateContactType(upsertVo);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> redFlag(CrmContactRecordRedFlagUpsertVo flagUpsertVo) {
        Long recordId = flagUpsertVo.getRecordId();
        baseMapper.update(new LambdaUpdateWrapper<CrmContactRecord>()
                .set(CrmContactRecord::getRedFlag, flagUpsertVo.getRedFlag())
                .eq(CrmContactRecord::getRecordId, recordId));
        return BaseResult.ofSuccess();
    }

    /**
     * 根據记录id获取记录信息
     *
     * @param recordId 记录id
     * @return 返回结果
     */
    public BaseResult<CrmContactRecordDetailVo> detail(Long recordId) {
        CrmContactRecordRespVo crmContactRecord = baseMapper.getDetailByRecordId(recordId);
        if (Objects.isNull(crmContactRecord)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CONTACT_RECORD_NOT_EXISTS);
        }

        CrmContactRecordDetailVo result = new CrmContactRecordDetailVo();
        result.setContactRecord(crmContactRecord);
        result.setFiles(fileRelatedSearchService.getFullFileByObjIdAndObjType(recordId, FileObjTypeEnum.CRM_CONTACT_RECORD.getObjType()));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 跟进联系人id 获取联系记录引用的次数
     *
     * @param contactIds 联系人id集合
     * @return 被引用的数量
     */
    public Long countContactNumber(List<Long> contactIds) {
        if (CollUtil.isEmpty(contactIds)) {
            return NumberConstants.LONG_ZERO;
        }
        LambdaQueryWrapper<CrmContactRecord> lambdaQueryWrapper = new LambdaQueryWrapper<CrmContactRecord>()
                .in(CrmContactRecord::getContactId, contactIds);
        return count(lambdaQueryWrapper);
    }

    /**
     * 校验客户联系记录
     *
     * @param customerId 客户id
     * @param removeIds  要删除的数据主键集合
     * @return 是否有错
     */
    public BaseResult<Object> checkData(Long customerId, List<Long> removeIds) {
        if (CollUtil.isEmpty(removeIds) || Objects.isNull(customerId)) {
            return null;
        }

        LambdaQueryWrapper<CrmContactRecord> lambdaQueryWrapper = new LambdaQueryWrapper<CrmContactRecord>()
                .select(CrmContactRecord::getCreateBy)
                .eq(CrmContactRecord::getCustomerId, customerId)
                .in(CrmContactRecord::getRecordId, removeIds);

        List<CrmContactRecord> list = list(lambdaQueryWrapper);
        // 判断联系记录是否属于当前客户
        if (!Objects.equals(list.size(), removeIds.size())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CONTACT_RECORD_NOT_ONESELF);
        }
        return null;
    }

    /**
     * 删除联系记录
     *
     * @param contactRecordIds 联系记录主键id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> contactRecordIds) {
        if (CollUtil.isEmpty(contactRecordIds)) {
            return;
        }
        List<CrmContactRecord> records = listByIds(contactRecordIds);
        if (records.isEmpty()) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        crmFollowupLedgerService.prepareContactDeletion(records, user.getOrgId(), user.getTenantId());
        // 删除附件
        sysFileService.deleteFileByObjIds(contactRecordIds);

        //删除联系记录
        this.removeByIds(contactRecordIds);
        crmFollowedUpCommonService.contactDeleted(records, user.getOrgId(), user.getTenantId());
    }

    /**
     * 基础数据校验
     *
     * @param upsertVo 参数
     * @return 是否有误
     */
    private BaseResult<Object> checkBaseData(CrmContactRecordUpsertVo upsertVo) {
        CrmCustomerBase customerBase = crmCustomerBaseService.getById(upsertVo.getCustomerId());
        if (Objects.isNull(customerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        if (!Objects.equals(upsertVo.getCurrentCustomerId(), customerBase.getCustomerId())) {
            return BaseResult.ofFail(CustomerErrorCode.E26303);
        }
        return null;
    }

    /**
     * 校验是否可以编辑
     *
     * @param recordId 联系记录id
     * @return 是否有误
     */
    private BaseResult<Object> checkAffiliation(Long recordId) {
        CrmContactRecord crmContactRecord = getById(recordId);

        if (Objects.isNull(crmContactRecord)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CONTACT_RECORD_NOT_EXISTS);
        }
        return null;
    }

    /**
     * 联系记录附件处理
     *
     * @param upsertVo 参数
     */
    private void handleFile(CrmContactRecordUpsertVo upsertVo) {
        // 数据库无附件数据 且 没有上传附件信息 则不需要处理
        List<BizFileReq> files = upsertVo.getFileReqs();
        if (CollUtil.isEmpty(files)) {
            return;
        }
        // 设置关联主键id
        for (BizFileReq file : files) {
            file.setObjId(upsertVo.getRecordId());
        }
        // 附件处理
        sysFileService.updateFileRelated(files, upsertVo.getRecordId());
    }

    /**
     * 更新联系人信息
     *
     * @param upsertVo 更新操作
     */
    private void updateContactType(CrmContactRecordUpsertVo upsertVo) {
        if (ObjectUtil.isNotNull(upsertVo.getContactTypeFiledValue())
                && ObjectUtil.isNotNull(upsertVo.getContactTypeFiledValue().getValue())) {
            sysContactService.updateContactType(upsertVo.getContactTypeFiledValue());
            if (StringUtils.equals(ContactTypeCodeConstants.WHATSAPP, upsertVo.getContactTypeFiledValue().getContactTypeCode())) {
                applicationEventPublisher.publishEvent(new ArchiveContactUpsertVo(upsertVo.getContactId(),
                        upsertVo.getCustomerId(), BizSourceBillTypeEnum.CUSTOMER, OperateTypeEnum.EDIT));
            }
        }
    }

    /**
     * 是否含有附件
     *
     * @param recordUpsertVo 联系记录
     */
    private void setAttachment(CrmContactRecord recordUpsertVo) {
        recordUpsertVo.setHasAttachment(Boolean.FALSE);
        List<BizFileResp> files = fileRelatedSearchService
                .getFullFileByObjIdAndObjType(recordUpsertVo.getRecordId(), FileObjTypeEnum.CRM_CONTACT_RECORD.getObjType());
        if (CollUtil.isNotEmpty(files)) {
            recordUpsertVo.setHasAttachment(Boolean.TRUE);
        }
    }

    /**
     * 根据用户id获取联系记录统计信息
     *
     * @param userIds 用户id
     * @param request 请求参数
     * @return 联系记录统计信息
     */
    public List<CrmUserContactRecordVo> getRecordByUserIds(List<Long> userIds, CrmOperationStatisticReqVo request) {
        if (CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getRecordByUserIds(userIds, request);
    }

    /**
     * 根据客户id删除联系记录
     *
     * @param customerIds 客户id集合
     */
    public void deleteByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }

        // 根据客户id获取联系记录id集合
        LambdaQueryWrapper<CrmContactRecord> queryWrapper = new LambdaQueryWrapper<CrmContactRecord>()
                .select(CrmContactRecord::getRecordId)
                .in(CrmContactRecord::getCustomerId, customerIds);
        List<CrmContactRecord> records = list(queryWrapper);

        // 删除联系记录
        List<Long> deleteRecordIds = records.stream().map(CrmContactRecord::getRecordId).toList();
        this.removeByIds(deleteRecordIds);

        // 删除附件
        sysFileService.deleteFileByObjIds(deleteRecordIds);

    }

    /**
     * 批量更新合并的联系记录
     *
     * @param newContactForOldMap 新的联系人id对应旧的联系人id
     * @param removeContactIds    需要删除的联系人id
     * @param mergeCustomerId     需要合并的客户id
     * @param retainCustomerId    保留的客户id
     */
    public void updateBatchByContactIds(Map<Long, Long> newContactForOldMap, List<Long> removeContactIds, Long mergeCustomerId, Long retainCustomerId) {
        if (CollUtil.isNotEmpty(newContactForOldMap)) {
            // 获取新增联系人id对应的联系记录
            Set<Long> oldContactIds = newContactForOldMap.keySet();
            List<CrmContactRecord> addRecords = this.baseMapper.getRecordByContactIds(mergeCustomerId, new ArrayList<>(oldContactIds));
            Map<Long, Long> newRecordForOldMap = new HashMap<>();
            for (CrmContactRecord addRecord : addRecords) {
                long id = IdWorker.getId();
                if (addRecord.getHasAttachment()) {
                    newRecordForOldMap.put(addRecord.getRecordId(), id);
                }
                addRecord.setContactId(newContactForOldMap.get(addRecord.getContactId()));
                addRecord.setRecordId(id);
                addRecord.setCustomerId(retainCustomerId);
            }
            // 保存新增联系人id对应的联系记录（复制一份）
            saveBatch(addRecords);
            // 附件处理
            if (CollUtil.isNotEmpty(newRecordForOldMap)) {
                SecurityUserInfo user = SecurityUtil.getUser();
                // 获取新增的联系记录附件
                Set<Long> hasAttachmentRecordIds = newRecordForOldMap.keySet();
                List<BizFileResp> files = fileRelatedSearchService.queryFileRespByObj(new ArrayList<>(hasAttachmentRecordIds), FileObjTypeEnum.CRM_CONTACT_RECORD.getObjType());
                if (CollUtil.isNotEmpty(files)) {
                    List<BizFileReq> addBizFileReqs = new ArrayList<>();
                    // 按照ObjId（联系记录id）分组
                    Map<Long, List<BizFileResp>> filesMap = files.stream().collect(Collectors.groupingBy(BizFileResp::getObjId));
                    for (Map.Entry<Long, List<BizFileResp>> filesEntry : filesMap.entrySet()) {
                        if (newRecordForOldMap.containsKey(filesEntry.getKey())) {
                            Long newRecordId = newRecordForOldMap.get(filesEntry.getKey());
                            List<BizFileResp> bizFileResps = filesEntry.getValue();
                            BizFileReq bizFileReq = new BizFileReq();
                            bizFileReq.setObjId(newRecordId);
                            bizFileReq.setObjType(FileObjTypeEnum.CRM_CONTACT_RECORD.getObjType());
                            bizFileReq.copyFileRelated(bizFileResps, FileObjTypeEnum.CRM_CONTACT_RECORD.getObjType(), newRecordId, user.getUserId());
                            addBizFileReqs.add(bizFileReq);
                        }
                    }
                    // 保存新增的联系记录附件
                    sysFileService.updateFileRelated(addBizFileReqs);
                }
            }
        }
        // 删除联系记录
        if (CollUtil.isNotEmpty(removeContactIds)) {
            List<CrmContactRecord> removeRecords = this.baseMapper.getRecordByContactIds(mergeCustomerId, removeContactIds);
            List<Long> removeRecordIds = removeRecords.stream().map(CrmContactRecord::getRecordId).toList();
            delete(removeRecordIds);
        }
    }

    /**
     * 客户联系记录-校验是否属于当前客户
     *
     * @param recordId   联系记录ID
     * @param customerId 客户ID
     * @return
     */
    public BaseResult<Boolean> validationContactRecord(Long recordId, Long customerId) {
        CrmContactRecord contactRecord = getById(recordId);
        if (Objects.isNull(contactRecord)) {
            throw new ServiceException(CustomerErrorCode.CUSTOMER_CONTACT_RECORD_NOT_EXISTS);
        }
        if (!customerId.equals(contactRecord.getCustomerId())) {
            return BaseResult.ofSuccess(false);
        }
        return BaseResult.ofSuccess(true);
    }

}
