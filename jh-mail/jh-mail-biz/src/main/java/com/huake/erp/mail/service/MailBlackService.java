package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.entity.MailAccountSetting;
import com.huake.erp.mail.api.enums.MailMarkTypeEnum;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.vo.black.MailBlackAddVo;
import com.huake.erp.mail.vo.black.MailBlackReqVo;
import com.huake.erp.mail.vo.black.MailBlackRespVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 邮箱黑名单服务类
 *
 * @author xiaokang
 * @since 2024-10-30
 */
@Service
public class MailBlackService {

    @Resource
    private MailFlagService mailFlagService;

    @Resource
    private MailAccountSettingService accountSettingService;


    /**
     * 批量查询是否在黑名单列表
     *
     * @param blackReqVo 查询发件人
     */
    public void inBlackList(MailBlackReqVo blackReqVo) {
        List<MailBlackRespVo> reqMailAddress = blackReqVo.getMailAddress();
        if (CollUtil.isEmpty(reqMailAddress)) {
            return;
        }
        List<MailAccountSetting> accountSettings = accountSettingService.getAllBlackList();
        List<MailBlackRespVo> resp = new ArrayList<>();
        for (MailBlackRespVo blackRespVo : reqMailAddress) {
            String mailAddress = blackRespVo.getMailAddress();
            blackRespVo.setIsBlack(false);
            blackRespVo.setType(1);
            for (MailAccountSetting accountSetting : accountSettings) {
                // 邮箱全地址在黑名单或者邮箱域名在黑名单 都算黑名单
                if (accountSetting.getMailAccount().equalsIgnoreCase(mailAddress)) {
                    blackRespVo.setIsBlack(true);
                }
            }
            resp.add(blackRespVo);
        }

        for (MailBlackRespVo blackRespVo : reqMailAddress) {
            String mailAddress = blackRespVo.getMailAddress();
            String mailDomain = MailIdUtil.handleContactDomain(mailAddress);
            for (MailAccountSetting accountSetting : accountSettings) {
                if (accountSetting.getMailAccount().equalsIgnoreCase(mailDomain)) {
                    MailBlackRespVo domainRespVo = new MailBlackRespVo(mailDomain, true, 2);
                    domainRespVo.setFromType(blackRespVo.getFromType());
                    resp.add(domainRespVo);
                }
            }
        }
        blackReqVo.setMailAddress(resp);
    }


    /**
     * 拉黑邮件
     *
     * @param blackReqVo 拉黑邮件入参
     * @return 删除拉黑成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> addBlacklist(MailBlackAddVo blackReqVo) {
        Long mailId = blackReqVo.getMailId();
        final Integer dispenseType = blackReqVo.getDispenseType();
        Boolean isDelete = blackReqVo.getIsDelete();
        String remarks = blackReqVo.getRemarks();
        final MailVo mailVo = MailVo.builder().mailId(mailId).dispenseType(dispenseType).build();
//        mailReceiveInfoService.checkMailReceiveInfoById(mailId);
        // 删除收件箱邮件
        if (Boolean.TRUE.equals(isDelete)) {
            MailMarkVo markVo = new MailMarkVo();
            markVo.setMarkType(MailMarkTypeEnum.DEPRECATED.getKey());
            markVo.setMailVos(Lists.newArrayList(mailVo));
            markVo.setMarkValue(Boolean.TRUE);
            mailFlagService.batchFlagMail(markVo);
        }
        // 发件人加入到黑名单列表
        List<MailAccountSetting> allBlackList = accountSettingService.getAllBlackList();
        List<String> reqVoMailAddress = blackReqVo.getMailAddress();
        for (MailAccountSetting accountSetting : allBlackList) {
            for (String mailAddress : reqVoMailAddress) {
                if (accountSetting.getMailAccount().equals(mailAddress)) {
                    return BaseResult.ofFail(MailErrorCode.MAIL_BLACK_EXIST);
                }
            }
        }
        for (String mailAddress : reqVoMailAddress) {
            MailAccountSetting mailAccountSetting = new MailAccountSetting();
            mailAccountSetting.setMailAccount(mailAddress);
            mailAccountSetting.setType(MailSettingTypeEnum.BLACK.getKey());
            mailAccountSetting.setRemarks(remarks);
            accountSettingService.insert(mailAccountSetting);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 移除黑名单
     *
     * @return 是否移除成功
     */
    public Boolean removeBlack(String mailAddress) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return accountSettingService.deleteBlackAddress(user, mailAddress);
    }


}

