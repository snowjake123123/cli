package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmAttachmentAllMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmAttachmentPageReqVo;
import com.huake.erp.crm.vo.resp.CrmAttachmentPageRespVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2022-12-01
 */
@Slf4j
@Service
public class CrmAttachmentService {
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private CrmAttachmentAllMapper crmAttachmentAllMapper;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private SysContactService sysContactService;

    /**
     * 根据客户id查询往来附件列表
     *
     * @param id 客户id
     * @return 往来附件列表
     */
    public BaseResult<List<BizFileResp>> listFile(Long id) {
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.CRM_CUSTOMER_ATTACHMENT.getObjType());
        return BaseResult.ofSuccess(fileRespList);
    }

    /**
     * 分页查询
     * <p>
     * 自己上传的附件
     * 邮件附件
     * 联系记录附件
     *
     * @param attachmentPageReqVo 查询条件
     * @return 分页查询返回的数据
     */
    public BaseResult<Page<CrmAttachmentPageRespVo>> page(CrmAttachmentPageReqVo attachmentPageReqVo) {
        Page<CrmAttachmentPageRespVo> page = new Page<>(attachmentPageReqVo.getPageNum(), attachmentPageReqVo.getPageSize());
        CrmCustomerBase customerBase = crmCustomerBaseService.getById(attachmentPageReqVo.getCustomerId());
        if (Objects.isNull(customerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        // 设置组织
        attachmentPageReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        // 设置客户名称
        attachmentPageReqVo.setCustomerName(customerBase.getCustomerName());
        // 设置邮件信息
        setContactMailInfo(attachmentPageReqVo);
        // 分页查询
        return BaseResult.ofSuccess(crmAttachmentAllMapper.page(page, attachmentPageReqVo));
    }

    /**
     * 设置待跟进邮件信息
     *
     * @param attachmentPageReqVo 查询条件
     */
    private void setContactMailInfo(CrmAttachmentPageReqVo attachmentPageReqVo) {
        // 非邮件查询
        if (Objects.nonNull(attachmentPageReqVo.getSource())
                && !Objects.equals(attachmentPageReqVo.getSource(), NumberConstants.TWO)) {
            return;
        }

        List<SysContactVo> contactList = sysContactService
                .getContactAndFieldValueByModuleIds(Collections.singletonList(attachmentPageReqVo.getCustomerId()));
        if (CollUtil.isEmpty(contactList)) {
            return;
        }

        // 获取去常用邮箱
        Set<String> commonMails = contactList.stream().map(SysContactVo::getCommonMail)
                .filter(StringUtils::isNotBlank).collect(Collectors.toSet());

        // 获取去备用邮箱
        Set<String> alternativeMails = contactList.stream().map(SysContactVo::getAlternativeMail)
                .filter(StringUtils::isNotBlank).collect(Collectors.toSet());
        commonMails.addAll(alternativeMails);
        if (CollUtil.isEmpty(commonMails)) {
            return;
        }

        attachmentPageReqVo.setEmails(Lists.newArrayList(commonMails));
    }


    /**
     * 文件上传
     *
     * @param fileReq 上传的文件集合
     * @return 上传文件数量
     */
    public BaseResult<String> uploadFile(List<BizFileReq> fileReq) {
        return sysFileService.updateFileRelated(fileReq, null)
                ? BaseResult.ofSuccess() : BaseResult.ofFail(BpErrorCode.BP_CERTIFICATION_UPLOAD_FAIL);
    }

    /**
     * 删除附件
     *
     * @param fileReq 附件ids
     * @return 删除成功数量
     */
    public BaseResult<String> deleteFile(List<BizFileReq> fileReq) {
        if (CollUtil.isEmpty(fileReq)) {
            return BaseResult.ofSuccess();
        }
        BizFileReq bizFileReq = fileReq.get(0);
        // 判断附件来源邮件/联系记录 不能在这里进行删除
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(bizFileReq.getObjId());
        List<Long> ids = fileRespList.stream().map(BizFileResp::getRelatedId).toList();
        if (!new HashSet<>(ids).containsAll(bizFileReq.getDeleteIdList())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_ATTACHMENT_NOT_DELETE);
        }
        sysFileService.updateFileRelated(bizFileReq);
        return BaseResult.ofSuccess();
    }

    /**
     * 通过客户id列表删除关联附件
     *
     * @param customerIds 客户id列表
     */
    public void deleteFilesByCustomerIds(List<Long> customerIds) {
        sysFileService.deleteFileByObjIds(customerIds);
    }

}


