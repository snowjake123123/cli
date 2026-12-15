package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.dao.BpMailRecordMapper;
import com.huake.erp.bp.vo.req.BpFollowUpRecordReqVo;
import com.huake.erp.bp.vo.resp.BpFollowUpRecordRespVo;
import com.huake.erp.business.enums.FollowUpRdTypeEnum;
import com.huake.erp.common.service.BusinessArchivesService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.api.feign.RemoteMailCommonService;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContactService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 业务伙伴邮件记录业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-06
 */
@Service
public class BpMailRecordService {

    @Resource
    private BpMailRecordMapper mailRecordMapper;
    @Resource
    private SysContactService contactService;
    @Resource
    private BpContactRecordService contactRecordService;
    @Resource
    private RemoteMailCommonService remoteMailCommonService;
    @Resource
    private BusinessArchivesService businessArchivesService;

    /**
     * 根据条件分页查询记录信息
     *
     * @param reqVo 查询参数
     * @return 跟进记录列表
     */
    public BaseResult<Page<BpFollowUpRecordRespVo>> findRecordList(BpFollowUpRecordReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setCurrentUserId(user.getUserId());
        // 分页模型
        Page<BpFollowUpRecordRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());

        Integer recordType = reqVo.getRecordType();
        // 判断查询的记录类型 1：邮件记录，2：联系记录，空则查询全部
        if (FollowUpRdTypeEnum.CONTACT_RECORD.getVal().equals(recordType)) {
            return contactRecordService.findContactRecordList(page, reqVo);
        }
        // 获取当前业务伙伴下所有联系人邮箱
        Set<SysContact> sysContacts = getContactMails(reqVo);
        reqVo.setContactMails(sysContacts.stream().flatMap(i -> Stream.of(i.getCommonMail(), i.getAlternativeMail()))
                .filter(StrUtil::isNotBlank).collect(Collectors.toSet()));
        if (FollowUpRdTypeEnum.MAIL_RECORD.getVal().equals(recordType)) {
            // 邮件记录
            return BaseResult.ofSuccess(findMailRecordList(page, sysContacts, reqVo));
        }

        Page<BpFollowUpRecordRespVo> iPage = mailRecordMapper.findList(page, reqVo);
        // 处理邮件阅读记录
        BaseResult<Page<BpFollowUpRecordRespVo>> pageBaseResult = remoteMailCommonService.dealBpMailSeenRecord(iPage);
        if (!pageBaseResult.isSuccess()) {
            return pageBaseResult;
        }
        iPage = pageBaseResult.getData();
        // 设置联系人名称
        businessArchivesService.setBpContactNames(iPage, sysContacts);
        return BaseResult.ofSuccess(iPage);
    }

    @NotNull
    private Set<SysContact> getContactMails(BpFollowUpRecordReqVo reqVo) {
        Set<SysContact> sysContacts = new HashSet<>();
        if (ObjectUtil.isNotNull(reqVo.getContactId())) {
            SysContact sysContact = contactService.getBaseMapper().selectById(reqVo.getContactId());
            if (Objects.nonNull(sysContact)) {
                sysContacts.add(sysContact);
            }
        } else {
            List<SysContact> contacts = contactService.getBaseMapper().selectList(new LambdaQueryWrapper<SysContact>().eq(SysContact::getModuleId, reqVo.getObjId()));
            if (CollUtil.isNotEmpty(contacts)) {
                sysContacts.addAll(contacts);
            }
        }
        return sysContacts;
    }

    /**
     * 分页查询邮件记录列表
     *
     * @param reqVo 查询参数
     * @return 邮件记录列表
     */
    public Page<BpFollowUpRecordRespVo> findMailRecordList(Page<BpFollowUpRecordRespVo> page, Set<SysContact> sysContacts,
                                                           BpFollowUpRecordReqVo reqVo) {
        if (reqVo.getContactMails().isEmpty()) {
            // 没有联系人邮箱，直接返回空列表
            return page;
        }
        Page<BpFollowUpRecordRespVo> iPage = mailRecordMapper.findMailRecordList(page, reqVo);
        // 处理邮件阅读记录
        BaseResult<Page<BpFollowUpRecordRespVo>> pageBaseResult = remoteMailCommonService.dealBpMailSeenRecord(iPage);
        if (!pageBaseResult.isSuccess()) {
            throw new ServiceException(pageBaseResult.errorCode());
        }
        iPage = pageBaseResult.getData();
        // 设置联系人名称
        businessArchivesService.setBpContactNames(iPage, sysContacts);
        return iPage;
    }


}
