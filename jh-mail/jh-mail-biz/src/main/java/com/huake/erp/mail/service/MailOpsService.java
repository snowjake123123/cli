package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Tuple;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.FileNameFormatUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.mail.entity.MailAccountSetting;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.enums.MailAccounCleanCycleEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.io.InputStream;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件运维相关 service
 *
 * @author xiaokang
 * @since 2024-04-10
 */
@Slf4j
@Service
public class MailOpsService {

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private MailAccountSettingService mailAccountSettingService;

    @Resource
    private MailSyncTaskService mailSyncTaskService;

    @Resource
    private IMailClientService mailClientService;

    @Resource
    private MailCommonCacheService mailCommonCacheService;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailSendInfoService mailSendInfoService;

    @Resource
    private MailFolderStatisticService mailFolderStatisticService;


    /**
     * 补充指定账户所有文件夹的邮件历史记录。
     *
     * @param accountId 账户ID，路径变量，用于指定需要补充邮件历史的账户。
     * @return 返回一个基础结果对象，如果操作成功，则结果对象标记为成功状态。
     */
    public BaseResult<Boolean> complementAllFolderHisMails(Long accountId) {
        MailAccountVo accountVo = mailAccountInfoService.getAccountById(accountId);
        return complementHisMails(accountVo, Lists.newArrayList(accountVo.getAllMailFolders()));
    }

    /**
     * 补充指定账户指定文件夹的邮件历史记录。
     *
     * @param accountId 账户ID，路径变量，用于指定需要补充邮件历史的账户。
     * @return 返回一个基础结果对象，如果操作成功，则结果对象标记为成功状态。
     */
    public BaseResult<Boolean> complementHisMailsByFolder(Long accountId, Set<Long> folderIds) {
        MailAccountVo accountVo = mailAccountInfoService.getAccountById(accountId);
        List<MailFolderInfo> folderInfos = accountVo.getAllMailFolders().stream().filter(mailFolderInfo -> folderIds.contains(mailFolderInfo.getFolderId())).collect(Collectors.toList());
        if (CollUtil.isEmpty(folderInfos)) {
            log.error("complementHisMailsByFolder folderInfos is empty accountId = {}", accountId);
            return BaseResult.ofFail(MailErrorCode.MAIL_FOLDER_NOT_FOUND);
        }
        return complementHisMails(accountVo, folderInfos);
    }


    /**
     * 补充指定账户的邮件历史记录。
     *
     * @param accountVo       账户账户
     * @param mailFolderInfos 邮件文件夹信息集合
     * @return 返回一个基础结果对象，如果操作成功，则结果对象标记为成功状态。
     */
    public BaseResult<Boolean> complementHisMails(MailAccountVo accountVo, List<MailFolderInfo> mailFolderInfos) {
        Long accountId = accountVo.getAccountId();
        List<SecurityUserInfo> securityUserInfos = mailAccountInfoService.dealMailAccountUser(Lists.newArrayList(accountVo));
        if (CollUtil.isEmpty(securityUserInfos)) {
            log.error("邮箱账号【" + accountId + "-" + accountVo.getAccountNo() + "】分管人不存在");
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
        mailSyncTaskService.syncSpecFolderMails(accountVo, mailFolderInfos);
        return BaseResult.ofSuccess();
    }


    /**
     * 补充指定账户指定文件夹指定uid的邮件记录。
     *
     * @param accountId 账户ID，路径变量，用于指定需要补充邮件历史的账户。
     * @return 返回一个基础结果对象，如果操作成功，则结果对象标记为成功状态。
     */
    public BaseResult<Boolean> complementSingleMail(Long accountId, Long folderId, String uid) {
        log.info("complementSingleMail accountId = {} folderId = {} uid = {}", accountId, folderId, uid);
        // 校验邮箱账号是否有效
        MailAccountVo accountVo = mailAccountInfoService.getAccountCacheById(accountId);
        MailAuthInfo authInfo = mailClientService.convertAndCheckMail(accountVo);
        MailFolderInfo folder = accountVo.findFolderThrow(folderId);
        MailAllFieldVo mailAllFieldVo = mailClientService.searchMailByUid(authInfo, folder, uid);
        if (ObjectUtil.isNull(mailAllFieldVo)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_INFO_NO_EXIST);
        }

        List<SecurityUserInfo> securityUserInfos = mailAccountInfoService.dealMailAccountUser(Lists.newArrayList(accountVo));
        if (CollUtil.isEmpty(securityUserInfos)) {
            return BaseResult.ofSuccess(false);
        }
        String accountNo = accountVo.getAccountNo();
        try {
            SecurityUserInfo securityUserInfo = securityUserInfos.get(0);
            SecurityUserInfo userInfo = BeanUtil.copyProperties(securityUserInfo, SecurityUserInfo.class);
            userInfo.setOrgId(accountVo.getOrgId());
            HuakeSecurityContextHolder.setContext(userInfo);
            Long tenantId = securityUserInfo.getTenantId();
            Long orgId = securityUserInfo.getOrgId();
            // 过滤已经同步过的邮件
            Set<String> existUidSet = mailCommonCacheService.getFolderAllUniqueKey(tenantId, orgId, accountId, folder);
            List<MailAllFieldVo> mailAllFieldVos = Lists.newArrayList(mailAllFieldVo).stream().filter(o -> !existUidSet.contains(o.getUniqueKey())).toList();
            if (CollUtil.isEmpty(mailAllFieldVos)) {
                return BaseResult.ofSuccess(false);
            }
            // 保存收件邮件详情
            mailInfoService.saveMailInfos(securityUserInfo, Sets.newHashSet(mailAllFieldVos), folder, false);
            return BaseResult.ofSuccess(true);
        } catch (Exception e) {
            log.error("complementSingleMail error accountId = {} accountNo = {} folderId = {} uid = {}", accountId, accountNo, folderId, uid, e);
        } finally {
            HuakeSecurityContextHolder.clearContext();
        }
        return BaseResult.ofSuccess(false);
    }

    /**
     * 邮件账号巡检任务处理器
     */
    public void mailInspectionJobHandler() {
        log.info("=========== 定时任务start 【邮件账号巡检】{}", formatDate());
        // 1、查询服务器邮件数量和数据库邮件数量不一致的邮箱账号
        try {
            List<MailAccountVo> troubleAccounts = mailFolderStatisticService.getTroubleAccount();
            if (CollUtil.isEmpty(troubleAccounts)) {
                log.info("没有需要巡检的邮箱账号");
                return;
            }
            Set<Long> accountIds = troubleAccounts.stream().map(MailAccountVo::getAccountId).collect(Collectors.toSet());
            log.info("mailInspectionJob accountIds = {}", accountIds);
            for (MailAccountVo accountVo : troubleAccounts) {
                mailSyncTaskService.syncSpecFolderMails(accountVo, accountVo.getAllMailFolders());
            }
        } catch (Exception e) {
            log.error("邮件账号巡检任务异常", e);
        } finally {
            log.info("=========== 定时任务end【邮件账号巡检】=========== {}", formatDate());
        }
    }


    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }


    /**
     * 定期清理邮件
     */
    public void cleanMails() {
        log.info("邮件清理定时任务开始");
        // 1、查询所有设置了清理的邮件账户设置
        Set<MailAccountSetting> mailAccountVos = mailAccountSettingService.queryAllCleanAccount();
        if (CollUtil.isEmpty(mailAccountVos)) {
            return;
        }
        // 2、查询所有需要清理账号的所有收件箱邮件
        Set<String> fromAddress = mailAccountVos.stream().map(MailAccountSetting::getMailAccount).collect(Collectors.toSet());
        List<MailInfo> mailByFromAddress = mailInfoService.getReceiveMailByFromAddress(fromAddress);
        if (CollUtil.isEmpty(mailByFromAddress)) {
            return;
        }
        Map<String, MailAccountSetting> orgAccountMap = mailAccountVos.stream().collect(
                Collectors.toMap(v -> v.getOrgId() + StrPool.UNDERLINE + v.getMailAccount(), Function.identity()));
        Map<String, List<MailInfo>> mailReceiveInfoMap = mailByFromAddress.stream().collect(
                Collectors.groupingBy(v -> v.getOrgId() + StrPool.UNDERLINE + v.getFromAddress()));
        Date currentDate = new Date();
        Set<Long> mailIds = Sets.newHashSet();
        orgAccountMap.forEach((k, v) -> {
            Integer clearValue = MailAccounCleanCycleEnum.getValueByKey(v.getClearCycle());
            if (mailReceiveInfoMap.containsKey(k)) {
                List<MailInfo> mailInfos = mailReceiveInfoMap.get(k);
                mailInfos.forEach(mailReceiveInfo -> {
                    // 判断邮件接收时间是否超过清理周期：优先实际接收时间，避免对方 MIME Date 偏差导致提前清理或永不清理
                    Date effectiveDate = ObjectUtil.defaultIfNull(mailReceiveInfo.getReceivedDate(), mailReceiveInfo.getSendDate());
                    if (DateUtil.between(currentDate, effectiveDate, DateUnit.HOUR) >= clearValue) {
                        mailIds.add(mailReceiveInfo.getMailId());
                    }
                });
            }
        });
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        // 3、删除邮件
        mailInfoService.deleteByMailIds(mailIds, false);
        log.info("=========== 定时任务【邮件清理定时任务】=========== 清理邮件数量 {}", CollUtil.size(mailIds));
    }


    /**
     * 导出邮件 windows环境会对特殊字符进行替换
     *
     * @param accountId 邮箱账号ID
     * @param mailId    邮件ID
     * @param folderId  文件夹ID
     * @param request   请求对象
     * @return 邮件流
     */
    public ResponseEntity<InputStreamResource> exportEml(Long accountId, Long mailId, Long folderId, HttpServletRequest request) {
        // 校验邮箱账号是否有效
        MailAccountVo accountVo = mailAccountInfoService.getAccountCacheById(accountId);
        MailFolderInfo folder = accountVo.findFolderThrow(folderId);
        Long uid = null;
        // 校验邮件是否存在
        MailInfo mailInfo = mailInfoService.getMailInfoByMailId(mailId);
        if (mailInfo != null) {
            uid = Long.valueOf(mailInfo.getUid());
        }
        if (uid == null) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        MailAuthInfo authInfo = mailClientService.convertAndCheckMail(accountVo);
        Tuple tuple = mailClientService.scanMailByUid(authInfo, folder, uid);
        if (tuple == null) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        InputStream inputStream = tuple.get(0);
        String subject = tuple.get(1);
        // 设置响应头，指示这是一个下载流
        HttpHeaders headers = new HttpHeaders();
        // 这里URLEncoder.encode可以防止中文乱码
        headers.add(HttpHeaders.CONTENT_DISPOSITION, FileNameFormatUtil.buildContentDisposition(subject + ".eml", request));
        // 返回文件流
        return ResponseEntity.ok().headers(headers).body(new InputStreamResource(inputStream));
    }


}


