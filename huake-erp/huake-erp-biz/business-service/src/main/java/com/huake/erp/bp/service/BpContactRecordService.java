package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.dao.BpContactRecordMapper;
import com.huake.erp.bp.entity.BpContactRecord;
import com.huake.erp.bp.enums.BpRecordTypeEnum;
import com.huake.erp.bp.vo.req.BpContactRecordVo;
import com.huake.erp.bp.vo.req.BpFollowUpRdDelExtVo;
import com.huake.erp.bp.vo.req.BpFollowUpRdDelReqVo;
import com.huake.erp.bp.vo.req.BpFollowUpRecordReqVo;
import com.huake.erp.bp.vo.resp.BpContactRecordRespVo;
import com.huake.erp.bp.vo.resp.BpFollowUpRecordRespVo;
import com.huake.erp.bp.vo.resp.BpMailInfoExtRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.ArchiveContactUpsertVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.enums.MailMarkTypeEnum;
import com.huake.erp.mail.api.feign.RemoteMailReceiveRecordService;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.api.vo.receive.MailDetailDto;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DeleteTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 业务伙伴联系记录信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-04
 */
@Slf4j
@Service
public class BpContactRecordService extends ServiceImpl<BpContactRecordMapper, BpContactRecord> {

    @Resource
    private BpChargeUserService chargeUserService;
    @Resource
    private RemoteMailReceiveRecordService remoteMailReceiveRecordService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * 新增联系记录
     *
     * @param recordVo 联系记录信息实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> insert(BpContactRecordVo recordVo) {
        BpContactRecord contactRecord = new BpContactRecord();
        BeanUtils.copyProperties(recordVo, contactRecord);
        contactRecord.setEndTime(new Date());
        contactRecord.setOrgId(SecurityUtil.getUser().getOrgId());
        // 联系人回填
        if (ObjectUtil.isNotNull(recordVo.getContactTypeFiledValue()) && ObjectUtil.isNotNull(recordVo.getContactTypeFiledValue().getValue())) {
            sysContactService.updateContactType(recordVo.getContactTypeFiledValue());
            if (StringUtils.equals(ContactTypeCodeConstants.WHATSAPP, recordVo.getContactTypeFiledValue().getContactTypeCode())) {
                applicationEventPublisher.publishEvent(new ArchiveContactUpsertVo(recordVo.getContactId(),
                        recordVo.getObjId(), getBizSourceBillTypeEnum(recordVo.getObjType()), OperateTypeEnum.EDIT));
            }
        }
        baseMapper.insert(contactRecord);
        // 附件处理
        if (CollUtil.isNotEmpty(recordVo.getFileReqs())) {
            List<BizFileReq> fileReqs = recordVo.getFileReqs();
            fileReqs.forEach(i -> i.setObjId(contactRecord.getRecordId()));
        }
        sysFileService.updateFileRelated(recordVo.getFileReqs(), contactRecord.getRecordId());
        return BaseResult.ofSuccess();
    }

    /**
     * 删除联系记录
     *
     * @param reqVo 删除参数实体类
     * @return 是否成功
     */
    public BaseResult<String> delete(BpFollowUpRdDelReqVo reqVo) {
        // 参数校验
        if (ObjectUtil.isNull(reqVo)) {
            return BaseResult.ofFail(BpErrorCode.BP_DELETE_PARAMETER_ERROR);
        }
        // 校验联系记录是否属于当前业务伙伴
        checkData(reqVo);
        // 数据处理 联系记录
        List<Long> contactRd = reqVo.getRecords().stream().filter(e -> BpRecordTypeEnum.CONTACT.getVal().equals(e.getRecordType())).map(BpFollowUpRdDelExtVo::getRecordId).toList();
        if (CollUtil.isNotEmpty(contactRd)) {
            // 删除联系记录
            baseMapper.deleteByIds(contactRd);
            // 删除联系记录附件
            sysFileService.deleteFileByObjIds(contactRd);
        }
        // 邮箱记录
        List<MailVo> receiveMailRd = reqVo.getRecords().stream()
                .filter(e -> BpRecordTypeEnum.E_MAIL.getVal().equals(e.getRecordType()))
                .map(e -> MailVo.builder()
                        .mailId(e.getRecordId())
                        .dispenseType(e.getDispenseType())
                        .build())
                .toList();
        // 删除（逻辑删除）
        if (DeleteTypeEnum.LOGICALLY_DELETE.getKey().equals(reqVo.getDeleteType())) {
            logicallyDelete(receiveMailRd);
        }
        if (DeleteTypeEnum.PHYSICAL_DELETE.getKey().equals(reqVo.getDeleteType())) {
            physicalDelete(receiveMailRd);
        }

        return BaseResult.ofSuccess();
    }

    private void checkData(BpFollowUpRdDelReqVo reqVo) {
        List<Long> contactRecordIds = reqVo.getRecords().stream()
                .filter(o -> Objects.equals(o.getRecordType(), BpRecordTypeEnum.CONTACT.getVal()))
                .map(BpFollowUpRdDelExtVo::getRecordId)
                .toList();
        if (CollUtil.isEmpty(contactRecordIds)) {
            return;
        }
        LambdaQueryWrapper<BpContactRecord> lambdaQueryWrapper = new LambdaQueryWrapper<BpContactRecord>()
                .select(BpContactRecord::getCreateBy)
                .eq(BpContactRecord::getObjId, reqVo.getObjId())
                .in(BpContactRecord::getRecordId, contactRecordIds);

        List<BpContactRecord> list = list(lambdaQueryWrapper);
        // 判断联系记录是否属于当前业务伙伴
        if (!Objects.equals(list.size(), contactRecordIds.size())) {
            throw new ServiceException(BpErrorCode.BP_CONTACT_RECORD_NOT_ONESELF);
        }
    }

    private void physicalDelete(List<MailVo> receiveMailRd) {
        if (CollUtil.isNotEmpty(receiveMailRd)) {
            // 这里删除其实是标记为回收 删除后会进到回收站
            MailMarkVo mailMarkVo = MailMarkVo.builder()
                    .mailIds(receiveMailRd.stream().map(MailVo::getMailId).collect(Collectors.toList()))
                    .markType(MailMarkTypeEnum.DEPRECATED_AND_RECYCLE.getKey())
                    .markValue(true)
                    .mailVos(receiveMailRd)
                    .build();
            remoteMailReceiveRecordService.batchFlagMail(mailMarkVo);
        }
    }


    private void logicallyDelete(List<MailVo> receiveMailRd) {
        if (CollUtil.isNotEmpty(receiveMailRd)) {
            // 这里删除其实是标记为废弃 删除后会进到已删除文件夹
            MailMarkVo mailMarkVo = MailMarkVo.builder()
                    .mailIds(receiveMailRd.stream().map(MailVo::getMailId).collect(Collectors.toList()))
                    .markType(MailMarkTypeEnum.DEPRECATED.getKey())
                    .markValue(true)
                    .mailVos(receiveMailRd)
                    .build();
            remoteMailReceiveRecordService.batchFlagMail(mailMarkVo);
        }
    }

    /**
     * 修改联系记录
     *
     * @param id       联系记录id
     * @param recordVo 联系记录信息实体类
     * @return 是否成功
     */
    public BaseResult<String> edit(Long id, BpContactRecordVo recordVo) {
        BpContactRecord contactRecord = baseMapper.selectById(id);
        if (ObjectUtil.isNull(contactRecord)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        if (!Objects.equals(recordVo.getCurrentObjId(), contactRecord.getObjId())) {
            throw new ServiceException(CustomerErrorCode.E26303);
        }
        BeanUtils.copyProperties(recordVo, contactRecord);
        contactRecord.setRecordId(id);
        baseMapper.updateById(contactRecord);
        // 附件处理
        if (CollUtil.isNotEmpty(recordVo.getFileReqs())) {
            List<BizFileReq> fileReqs = recordVo.getFileReqs();
            fileReqs.forEach(i -> i.setObjId(contactRecord.getRecordId()));
        }
        sysFileService.updateFileRelated(recordVo.getFileReqs(), id);
        return BaseResult.ofSuccess();
    }

    /**
     * 查询联系记录/邮件详情
     *
     * @param extVo 联系记录
     * @return 联系记录详情
     */
    public BaseResult<Object> findById(BpFollowUpRdDelExtVo extVo) {
        // 邮件记录
        if (BpRecordTypeEnum.E_MAIL.getVal().equals(extVo.getRecordType())) {
            BpMailInfoExtRespVo mailInfoExtRespVo = mailRecordDetails(extVo);
            return BaseResult.ofSuccess(mailInfoExtRespVo);
        }
        // 跟进记录类型 0：供货商，1：承运商，2：服务商
        Integer objType = extVo.getObjType();
        Integer fileObjType = null;
        if (Objects.nonNull(objType)) {
            if (objType.equals(0)) {
                fileObjType = FileObjTypeEnum.SUPPLIER_FOLLOW_UP_ATTACHMENT.getObjType();
            } else if (objType.equals(1)) {
                fileObjType = FileObjTypeEnum.CARRIER_FOLLOW_UP_ATTACHMENT.getObjType();
            } else if (objType.equals(2)) {
                fileObjType = FileObjTypeEnum.DEALINGS_FOLLOW_UP_ATTACHMENT.getObjType();
            }
        }
        // 联系记录
        if (BpRecordTypeEnum.CONTACT.getVal().equals(extVo.getRecordType())) {
            BpContactRecord contactRecord = baseMapper.selectById(extVo.getRecordId());
            if (ObjectUtil.isNull(contactRecord)) {
                return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
            }
            BpContactRecordRespVo respVo = new BpContactRecordRespVo();
            BeanUtils.copyProperties(contactRecord, respVo);
            // 获取附件信息
            respVo.setAttachmentFileList(fileRelatedSearchService.getFullFileByObjIdAndObjType(extVo.getRecordId(), fileObjType));
            respVo.setRecordType(extVo.getRecordType());
            return BaseResult.ofSuccess(respVo);
        }
        return BaseResult.ofFail(BpErrorCode.BP_RECORD_TYPE_FAIL);
    }

    private BpMailInfoExtRespVo mailRecordDetails(BpFollowUpRdDelExtVo extVo) {
        BpMailInfoExtRespVo mailInfoExtRespVo = new BpMailInfoExtRespVo();
        Integer isInto = extVo.getIsInto();
        Long recordId = extVo.getRecordId();
        final Integer dispenseType = extVo.getDispenseType();
        mailInfoExtRespVo.setRecordType(BpRecordTypeEnum.E_MAIL.getVal());
        final MailVo mailVo = MailVo.builder().mailId(recordId).dispenseType(dispenseType).build();
        // 当跟进记录类型是邮件并且是收件箱邮件时 判断是否要更新邮件已读状态 需要满足以下2个条件任1条件
        // 1、判断当前操作用户是否是该业务伙伴（承运商、 供应商、服务商的）分管人 如果是 则需要更新邮件已读状态  如不是 不需要更新
        // 2、如果当前操作人是邮箱账号的分管人 则需要更新邮件已读状态
        SecurityUserInfo user = SecurityUtil.getUser();
        boolean updateSeenStatus = false;
        if (MailFolderBoxEnum.INBOX.getKey().equals(isInto)) {
            List<Long> chargeUserId = chargeUserService.getBpChargeUserId(extVo.getObjId(), extVo.getObjType(), user.getOrgId());
            updateSeenStatus = CollUtil.isNotEmpty(chargeUserId) && chargeUserId.contains(user.getUserId());
        }
        MailDetailDto detailVo = remoteMailReceiveRecordService.queryDetailByMailId(mailVo, updateSeenStatus).getData();
        BeanUtils.copyProperties(detailVo, mailInfoExtRespVo);
        mailInfoExtRespVo.setRecordId(detailVo.getMailId());
        mailInfoExtRespVo.setIsInto(isInto);
        //查询邮件附件
        mailInfoExtRespVo.setFileResp(fileRelatedSearchService.getFullFileByObjId(mailInfoExtRespVo.getMailId()));
        return mailInfoExtRespVo;
    }

    /**
     * 查询联系记录列表
     *
     * @param reqVo 查询条件实体类
     * @return 联系记录列表
     */
    public BaseResult<Page<BpFollowUpRecordRespVo>> findContactRecordList(Page<BpFollowUpRecordRespVo> page, BpFollowUpRecordReqVo reqVo) {
        Page<BpFollowUpRecordRespVo> iPage = baseMapper.findList(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 根据业务伙伴id删除联系记录
     *
     * @param carrierIds 业务伙伴id
     */
    public void deleteByModuleIdList(List<Long> carrierIds) {
        if (CollUtil.isEmpty(carrierIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<BpContactRecord>().in(BpContactRecord::getObjId, carrierIds));
    }


    /**
     * 查询业务伙伴联系记录ids
     *
     * @param carrierIds 业务伙伴ids
     * @return 业务伙伴联系记录ids
     */
    public List<Long> getRecordIdsByModuleIds(List<Long> carrierIds) {
        if (CollUtil.isEmpty(carrierIds)) {
            return new ArrayList<>();
        }
        List<BpContactRecord> bpContactRecords = baseMapper.selectList(new LambdaQueryWrapper<BpContactRecord>().in(BpContactRecord::getObjId, carrierIds));
        return bpContactRecords.stream().map(BpContactRecord::getRecordId).collect(Collectors.toList());
    }

    /**
     * 返回业务伙伴来源单类型枚举
     *
     * @param objType 业务伙伴类型 0：供货商，1：承运商，2：服务商
     * @return
     */
    private BizSourceBillTypeEnum getBizSourceBillTypeEnum(Integer objType) {
        return switch (objType) {
            case 0 -> BizSourceBillTypeEnum.SUPPLIER;
            case 1 -> BizSourceBillTypeEnum.CARRIER;
            default -> BizSourceBillTypeEnum.CORRESPONDENT;
        };
    }


    public BaseResult<Boolean> validationContactRecord(Long recordId, Long objId) {
        BpContactRecord contactRecord = getById(recordId);
        if (Objects.isNull(contactRecord)) {
            throw new ServiceException(CustomerErrorCode.CUSTOMER_CONTACT_RECORD_NOT_EXISTS);
        }
        if (!objId.equals(contactRecord.getObjId())) {
            return BaseResult.ofSuccess(false);
        }
        return BaseResult.ofSuccess(true);
    }

}
