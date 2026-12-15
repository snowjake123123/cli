package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.bo.entity.BoClueContactRecords;
import com.huake.erp.bp.entity.BpContactRecord;
import com.huake.erp.bp.service.BpContactRecordService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.service.CrmContactRecordService;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.entity.attendance.HrAttSignIn;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInSignOutReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInDetailRespVo;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 签退跟进写入正式档案及签到详情读取，共用签退事务。
 *
 * @author lwk
 * @since 2026-10-30
 */
@Service
@Slf4j
public class HrAttSignInFollowUpService {
    @Resource
    private CrmContactRecordService customerContacts;
    @Resource
    private CrmCustomerEsService customerEsService;
    @Resource
    private BpContactRecordService partnerContacts;
    @Resource
    private HrAttSignInCluePageQuery clues;
    @Resource
    private SysFileService files;
    @Resource
    private SysFileRelatedService relatedFiles;
    @Resource
    private CrmFollowedUpCommonService customerFollowup;
    @Resource
    private SysContactService contacts;

    /**
     * 创建联系记录；通用内容由签到主表保存，此处不创建档案记录。
     *
     * @param record  本人签到记录
     * @param request 签退与跟进请求
     * @param now     共同提交时间
     * @return 联系记录ID，通用跟进为空
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public Long save(HrAttSignIn record, HrAttSignInSignOutReqVo request, Date now) {
        // 1. 通用跟进由签到主表保存；线索仅使用内容，忽略其他跟进字段。
        if (Integer.valueOf(1).equals(request.getGeneralFollowUpFlag())
                || !JHLongUtil.isNotNullOrZero(record.getObjectId())) {
            return null;
        }
        String theme = buildFollowUpTheme(request.getContent());
        if (Integer.valueOf(82).equals(record.getObjectType())) {
            Long id = clues.saveContact(record.getObjectId(), request.getContent(), theme);
            requireSaved(JHLongUtil.isNotNullOrZero(id));
            log.info("工作签退线索跟进保存完成，signInId={}，contactRecordId={}", record.getId(), id);
            return id;
        }
        // 四类档案使用联系方向、联系人和附件，实际写入前校验。
        if (request.getIsInto() != null && request.getIsInto() != 1 && request.getIsInto() != 2) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_FOLLOW_UP_PARAM_INVALID);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 创建人编号与姓名统一由公共审计填充写入，避免切换账号时分别取不同身份
        validateFiles(request.getFollowUpFileReq());
        if (JHLongUtil.isNotNullOrZero(request.getContactId())) {
            var contact = contacts.getById(request.getContactId());
            if (contact == null || !Objects.equals(contact.getModuleId(), record.getObjectId())
                    || !Objects.equals(contact.getOrgId(), user.getOrgId())
                    || !Objects.equals(contact.getTenantId(), user.getTenantId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_FOLLOW_UP_PARAM_INVALID);
            }
        }
        Long id;
        // 2. 复用各档案本地服务写入，附件在同一事务内关联正式记录。
        if (Integer.valueOf(58).equals(record.getObjectType())) {
            CrmContactRecord contact = BeanUtil.copyProperties(request, CrmContactRecord.class);
            contact.setRecordId(null);
            contact.setRecordTheme(theme);
            contact.setCustomerId(record.getObjectId());
            contact.setStartTime(record.getSignInTime());
            contact.setEndTime(now);
            contact.setCreateBy(user.getUserId());
            contact.setCreateName(user.getRealName());
            contact.setHasAttachment(request.getFollowUpFileReq() != null
                    && request.getFollowUpFileReq().getAddFileList() != null
                    && !request.getFollowUpFileReq().getAddFileList().isEmpty());
            requireSaved(customerContacts.save(contact));
            id = contact.getRecordId();
            customerFollowup.recordContactSuccess(contact, user.getOrgId(), user.getTenantId());
            customerEsService.updateCustomerToEs(List.of(record.getObjectId()));
        } else {
            BpContactRecord contact = BeanUtil.copyProperties(request, BpContactRecord.class);
            contact.setRecordId(null);
            contact.setRecordTheme(theme);
            contact.setObjId(record.getObjectId());
            contact.setObjType(record.getObjectType() - 59);
            contact.setOrgId(user.getOrgId());
            contact.setStartTime(record.getSignInTime());
            contact.setEndTime(now);
            contact.setCreateBy(user.getUserId());
            contact.setCreateName(user.getRealName());
            requireSaved(partnerContacts.save(contact));
            id = contact.getRecordId();
        }
        requireSaved(JHLongUtil.isNotNullOrZero(id));
        BizFileReq attachments = request.getFollowUpFileReq();
        if (attachments != null) {
            attachments.setObjType(attachmentType(record.getObjectType()));
            files.updateFileRelated(attachments, id);
        }
        log.info("工作签退跟进保存完成，signInId={}，objectType={}，contactRecordId={}", record.getId(), record.getObjectType(), id);
        return id;
    }

    /**
     * 五类签到跟进统一取纯文本前20个字符，解析HTML实体并避免截断补充字符的代理对。
     *
     * @param content 原始跟进内容，正文仍按原值保存
     * @return 不足20个字符全部保留，无纯文本时返回空字符串
     */
    private String buildFollowUpTheme(String content) {
        String text = Jsoup.parse(content == null ? "" : content).text();
        int length = Math.min(20, text.codePointCount(0, text.length()));
        return text.substring(0, text.offsetByCodePoints(0, length));
    }

    /**
     * 跟进附件只允许新增有效文件，不接收客户端对其他文件关系的修改。
     *
     * @param request 附件请求
     */
    private void validateFiles(BizFileReq request) {
        if (request == null) {
            return;
        }
        if (request.getDeleteIdList() != null && !request.getDeleteIdList().isEmpty()
                || request.getUpdateFileList() != null && !request.getUpdateFileList().isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_FOLLOW_UP_PARAM_INVALID);
        }
        if (request.getAddFileList() == null || request.getAddFileList().isEmpty()) {
            return;
        }
        List<Long> ids = request.getAddFileList().stream().filter(Objects::nonNull)
                .map(file -> file.getFileId()).filter(Objects::nonNull).distinct().toList();
        if (ids.size() != request.getAddFileList().size() || files.selectUnDelFileByFileIds(ids).size() != ids.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_FOLLOW_UP_PARAM_INVALID);
        }
    }

    /**
     * 跟进详情只读取关联的正式联系记录，通用跟进仅返回主表内容。
     *
     * @param record   已校验访问权限的签到
     * @param response 签到详情
     */
    public void fillDetail(HrAttSignIn record, HrAttSignInDetailRespVo response) {
        // 1. 无关联ID的历史数据不回填，通用跟进只读取主表内容。
        response.setFollowUpPhotoUrls(List.of());
        if (!JHLongUtil.isNotNullOrZero(record.getFollowUpRecordId())) {
            response.setContent(Integer.valueOf(1).equals(record.getGeneralFollowUpFlag()) ? record.getContent() : null);
            return;
        }
        Long id = record.getFollowUpRecordId();
        // 2. 按类型读取并核对组织、租户和对象，防止错误关联泄露其他档案内容。
        if (Integer.valueOf(82).equals(record.getObjectType())) {
            BoClueContactRecords contact = clues.contact(id);
            if (contact != null && Objects.equals(contact.getOrgId(), record.getOrgId())
                    && Objects.equals(contact.getTenantId(), record.getTenantId())
                    && Objects.equals(contact.getClueId(), record.getObjectId())) {
                response.setContent(contact.getReleaseReplyContent());
            }
            return;
        }
        if (Integer.valueOf(58).equals(record.getObjectType())) {
            CrmContactRecord contact = customerContacts.getById(id);
            if (contact == null || !Objects.equals(contact.getCustomerId(), record.getObjectId())
                    || !Objects.equals(contact.getTenantId(), record.getTenantId())) {
                return;
            }
            BeanUtil.copyProperties(contact, response, "id", "followUpFlag");
            response.setFollowUpStartTime(contact.getStartTime());
            response.setFollowUpEndTime(contact.getEndTime());
        } else {
            BpContactRecord contact = partnerContacts.getById(id);
            if (contact == null || !Objects.equals(contact.getObjId(), record.getObjectId())
                    || !Objects.equals(contact.getObjType(), record.getObjectType() - 59)
                    || !Objects.equals(contact.getOrgId(), record.getOrgId())
                    || !Objects.equals(contact.getTenantId(), record.getTenantId())) {
                return;
            }
            BeanUtil.copyProperties(contact, response, "id", "followUpFlag");
            response.setFollowUpStartTime(contact.getStartTime());
            response.setFollowUpEndTime(contact.getEndTime());
        }
        List<SysFile> photos = relatedFiles.queryFilesByObjIdAndType(id, attachmentType(record.getObjectType()));
        response.setFollowUpPhotoUrls(photos == null ? List.of()
                : photos.stream().map(SysFile::getFilePath).filter(Objects::nonNull).toList());
    }

    /**
     * 档案跟进附件类型由服务端确定。
     *
     * @param type 拜访对象类型
     * @return 文件业务类型
     */
    private Integer attachmentType(Integer type) {
        return switch (type) {
            case 58 -> FileObjTypeEnum.CRM_CONTACT_RECORD.getObjType();
            case 59 -> FileObjTypeEnum.SUPPLIER_FOLLOW_UP_ATTACHMENT.getObjType();
            case 60 -> FileObjTypeEnum.CARRIER_FOLLOW_UP_ATTACHMENT.getObjType();
            case 61 -> FileObjTypeEnum.DEALINGS_FOLLOW_UP_ATTACHMENT.getObjType();
            default -> throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_FOLLOW_UP_PARAM_INVALID);
        };
    }

    /**
     * 写入失败必须回滚共同签退事务。
     *
     * @param saved 是否写入成功
     */
    private void requireSaved(boolean saved) {
        if (!saved) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_OUT_FOLLOW_UP_PARAM_INVALID);
        }
    }
}
