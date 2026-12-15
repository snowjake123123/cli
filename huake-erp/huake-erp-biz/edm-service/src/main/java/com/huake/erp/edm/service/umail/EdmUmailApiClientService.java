package com.huake.erp.edm.service.umail;

import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.XmlUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.edm.client.umail.EdmUmailApiUrlConstants;
import com.huake.erp.edm.client.umail.EdmUmailHttpClient;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.annotation.Resource;
import java.io.File;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * UMail API 客户端服务
 * 封装UMail平台API调用
 *
 * @author lwk
 * @since 2026-03-18
 */
@Slf4j
@Service
public class EdmUmailApiClientService {

    private static final DateTimeFormatter UMAIL_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter UMAIL_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    /**
     * 文件导入属于异步解析，这里做短轮询等待，避免任务创建时联系人尚未入库
     */
    private static final int FILE_IMPORT_QUERY_INTERVAL_MILLIS = 2000;
    private static final int FILE_IMPORT_QUERY_MAX_RETRY = 150;
    private static final int MAIL_LIST_QUERY_INTERVAL_MILLIS = 2000;
    private static final int MAIL_LIST_QUERY_MAX_RETRY = 60;
    private static final int TEMPLATE_STATUS_QUERY_INTERVAL_MILLIS = 2000;
    private static final int TEMPLATE_STATUS_QUERY_MAX_RETRY = 60;

    @Resource
    private EdmUmailHttpClient httpClient;

    /**
     * 获取域名列表
     *
     * @return 域名列表
     */
    public List<Map<String, Object>> domainList() {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "domain-list");
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        return parseArrayResponse(body);
    }

    /**
     * 新增域名
     *
     * @param domain 域名
     * @return UMail域名ID
     */
    public Long domainAdd(String domain) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "customer-domain-add");
        params.put("domain", domain);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        JSONObject jsonObject = parseAndCheckXml(body);
        if (!jsonObject.containsKey("status") || !jsonObject.containsKey("data")) {
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
        }
        String status = (String) jsonObject.get("status");
        if (status.equals("success") || status.equals("success_and_check_ok")) {
            return jsonObject.getLong("data");
        } else if (status.equals("domain_exist")) {
            log.info("域名添加失败,失败原因：{}", jsonObject.get("data"));
            throw new ServiceException(EdmUmailErrorCode.DOMAIN_ALREADY_EXIST);
        } else {
            log.info("域名添加失败,失败原因：{}", jsonObject.get("data"));
            throw new ServiceException(EdmUmailErrorCode.DOMAIN_SETTING_ERROR);
        }
    }

    /**
     * 验证域名
     *
     * @param domain 域名
     * @return DKIM值
     */
    public JSONObject domainCheck(String domain) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "domain-check");
        params.put("domains", domain);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        return parseAndCheckXml(body);
    }

    /**
     * 批量校验域名
     *
     * @param domains 待校验域名列表
     * @return 域名校验结果
     */
    public List<JSONObject> checkDomains(List<String> domains) {
        if (domains == null || domains.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, Object> params = new HashMap<>();
        params.put("do", "domain-check");
        params.put("domains", String.join(",", domains));
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        return parseNodeListResponse(body, "domain");
    }

    /**
     * 删除域名
     *
     * @param domain 域名
     */
    public void domainDel(String domain) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "customer-domain-del");
        params.put("domain", domain);
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        JSONObject jsonObject = parseAndCheckXml(body);
        if (!jsonObject.containsKey("status") || !jsonObject.containsKey("data")) {
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
        }
        String status = (String) jsonObject.get("status");
        if (!status.equals("success")) {
            log.info("域名删除失败,失败原因：{}", jsonObject.get("data"));
        }
    }

    // ==================== 账号相关接口 ====================

    /**
     * 获取账号列表
     *
     * @param page     页码
     * @param pageSize 每页大小
     * @return 账号列表
     */
    public JSONObject mailboxList(int page, int pageSize) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "mailbox-list");
        params.put("page", page);
        params.put("pagesize", pageSize);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        return parseObjectResponse(body);
    }

    /**
     * 新增账号
     *
     * @param account  账号
     * @param password 密码
     * @return 账号ID
     */
    public boolean mailboxAdd(String account, String password) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "mailbox-add");
        params.put("mailbox", account);
        params.put("pwd", "123456");
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        JSONObject jsonObject = parseAndCheckXml(body);
        if (!jsonObject.containsKey("status") || !jsonObject.containsKey("data")) {
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
        }
        String status = (String) jsonObject.get("status");
        if (status.equals("success")) {
            return true;
        } else if (status.equals("domain_not_pass")) {
            throw new ServiceException(EdmUmailErrorCode.ACCOUNT_ADD_ERROR_NOT_VERIFIED);
        } else {
            log.info("账号添加失败,失败原因：{}", jsonObject.get("data"));
            throw new ServiceException(EdmUmailErrorCode.ACCOUNT_OPERATE_ERROR);
        }
    }

    /**
     * 修改账号
     *
     * @param account  账号
     * @param password 密码
     */
    public boolean mailboxEdit(String account, String password, Integer accountStatus) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "mailbox-edit");
        params.put("mailbox", account);
        params.put("pwd", password);
        params.put("status", accountStatus);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        JSONObject jsonObject = parseAndCheckXml(body);
        if (!jsonObject.containsKey("status") || !jsonObject.containsKey("data")) {
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
        }
        String status = (String) jsonObject.get("status");
        if (status.equals("success")) {
            return true;
        } else if (status.equals("domain_not_pass")) {
            throw new ServiceException(EdmUmailErrorCode.ACCOUNT_ADD_ERROR_NOT_VERIFIED);
        } else {
            log.info("账号修改失败,失败原因：{}", jsonObject.get("data"));
            throw new ServiceException(EdmUmailErrorCode.ACCOUNT_OPERATE_ERROR);
        }
    }

    /**
     * 删除账号
     *
     * @param account 账号ID
     */
    public void mailboxDel(String account) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "mailbox-del");
        params.put("mailbox", account);
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        JSONObject jsonObject = parseAndCheckXml(body);
        if (!jsonObject.containsKey("status") || !jsonObject.containsKey("data")) {
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
        }
        String status = (String) jsonObject.get("status");
        if (!status.equals("success")) {
            log.info("账号删除失败,失败原因：{}", jsonObject.get("data"));
        }
    }

    // ==================== 模板相关接口 ====================

    /**
     * 上传模板
     * <p>
     * UMail add-tpl 接口要求字段名使用 name，不能传 title。
     *
     * @param name    模板名称
     * @param subject 邮件主题
     * @param content 模板内容
     * @return 模板ID
     */
    public Long templateAdd(String name, String subject, String content) {
        Map<String, Object> params = new HashMap<>();
//        params.put("do", "add-tpl");
        // 模板名称是 UMail 创建模板的必填字段，兜底避免因空名称导致接口拒绝
        params.put("name", resolveTemplateName(name, subject));
        params.put("subject", subject);
        params.put("content", content);
        log.info("上传模板参数：{}", params);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "template.php?do=add-tpl", params);
        JSONObject jsonObject = parseAndCheckXml(body);
        if (!jsonObject.containsKey("status") || !jsonObject.containsKey("data")) {
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
        }
        String status = (String) jsonObject.get("status");
        if (status.equals("success")) {
            return jsonObject.getLong("data");
        } else {
            log.error("模板添加失败,失败原因：{}", jsonObject.get("data"));
            throw new ServiceException(EdmUmailErrorCode.TEMPLATE_OPERATE_ERROR);
        }
    }

    /**
     * 为已创建的 UMail 模板补传附件
     *
     * @param tplId 模板ID
     * @param file  附件文件
     */
    public void templateAttachmentAdd(Long tplId, File file) {
        String url = EdmUmailApiUrlConstants.API_NEW_URL + "template.php?do=tpl-attachment-add&tpl_id=" + tplId;
        String body = httpClient.postMultipart(url, null, "file", file);
        parseSuccessResponse(body);
    }

    /**
     * 组装 UMail 模板名称
     */
    private String resolveTemplateName(String name, String subject) {
        String trimmedName = StrUtil.trim(name);
        if (StrUtil.isNotBlank(trimmedName)) {
            return trimmedName;
        }
        String trimmedSubject = StrUtil.trim(subject);
        if (StrUtil.isNotBlank(trimmedSubject)) {
            return trimmedSubject;
        }
        return "UMail模板";
    }

    /**
     * 删除模板
     *
     * @param tplId 模板ID
     */
    public boolean templateDel(Long tplId) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "del-tpl");
        params.put("tpl_id", tplId);
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "template.php", params);
        JSONObject jsonObject = parseAndCheckXml(body);
        if (!jsonObject.containsKey("status") || !jsonObject.containsKey("data")) {
            throw new ServiceException(EdmUmailErrorCode.TEMPLATE_OPERATE_ERROR);
        }
        String status = (String) jsonObject.get("status");
        if (status.equals("success")) {
            return true;
        } else {
            log.info("模板删除失败,失败原因：{}", jsonObject.get("data"));
            throw new ServiceException(EdmUmailErrorCode.TEMPLATE_OPERATE_ERROR);
        }
    }

    /**
     * 获取模板检测状态及真实大小
     */
    public JSONObject getTemplateStatus(Long tplId) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "get-tpl-status");
        params.put("tpl_id", tplId);
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "template.php", params);
        return parseObjectResponse(body);
    }

    /**
     * 等待模板检测和大小统计完成。
     * 根据 UMail 接口文档：
     * size_status: -1=大小统计中, 1=统计完毕
     * status: -1=检测中, 0=红色模板不予通过, 1=检测通过(green/yellow/red_pass)
     */
    public JSONObject waitTemplateStatusReady(Long tplId) {
        for (int retry = 0; retry < TEMPLATE_STATUS_QUERY_MAX_RETRY; retry++) {
            JSONObject templateStatus = getTemplateStatus(tplId);
            Integer sizeStatus = extractIntegerValue(templateStatus, "size_status");
            Integer status = extractIntegerValue(templateStatus, "status");
            // 模板检测不通过（红色模板），直接拦截
            if (status != null && status == 0) {
                log.error("UMail模板检测未通过(红色模板): tplId={}, colour={}", tplId,
                        templateStatus != null ? templateStatus.getString("colour") : null);
                throw new ServiceException(EdmUmailErrorCode.UMAIL_TEMPLATE_REVIEW_REJECTED);
            }
            // 大小统计完成 且 模板检测完成（非-1）
            if (sizeStatus != null && sizeStatus == 1
                    && status != null && status != -1) {
                return templateStatus;
            }
            sleepQuietly(TEMPLATE_STATUS_QUERY_INTERVAL_MILLIS, "UMail模板状态等待被中断", tplId);
        }
        log.error("UMail模板状态等待超时: tplId={}", tplId);
        throw new ServiceException(EdmUmailErrorCode.UMAIL_API_TIMEOUT);
    }

    // ==================== 联系人分类相关接口 ====================

    /**
     * 创建联系人分类
     *
     * @param name 分类名称
     * @return 分类ID
     */
    public Long mailListAdd(String name) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "maillist-add");
        params.put("subject", name);
        params.put("status", "enabled");
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "mloperate.php", params);
        return parseMailListAddResponse(body);
    }

    /**
     * 联系人分类列表相关统计
     *
     * @param listId 联系人分类id
     * @return 分类ID
     */
    public JSONObject mailListStatistics(Long listId) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "maillist-detail");
        params.put("id", listId);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "mloperate.php", params);
        return parseObjectResponse(body);
    }

    /**
     * 添加联系人地址
     *
     * @param listId  分类ID
     * @param address 邮箱地址列表
     */
    public void mailListAddAddress(Long listId, List<String> address) {
        mailListBatchAddAddress(listId, String.join("\n", address));
    }

    /**
     * 批量添加收件人（支持变量var1~var10）
     * 格式：邮箱;名称;性别;生日;手机;地区;var1;var2;...var10，每行一个收件人
     *
     * @param listId 分类ID
     * @param mlAddr 格式化的收件人数据（多行用\n分隔）
     */
    public void mailListBatchAddAddress(Long listId, String mlAddr) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "ml-addr-add");
        params.put("list_id", listId);
        params.put("ml_addr", mlAddr);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "mloperate.php", params);
        parseSuccessResponse(body);
    }

    /**
     * 通过文件导入联系人地址（适合大批量变量收件人）
     *
     * @param listId 分类ID
     * @param file   联系人导入文件
     */
    public void mailListBatchAddAddressByFile(Long listId, File file) {
        Map<String, Object> params = new HashMap<>();
        params.put("list_id", listId);
        String body = httpClient.postMultipart(
                EdmUmailApiUrlConstants.API_NEW_URL + "mloperate.php?do=ml-addr-add-file",
                params, "file", file);
        Long importTaskId = parseImportTaskIdResponse(body);
        waitMailListFileImportCompleted(importTaskId);
    }

    /**
     * 获取联系人分类详情
     */
    public JSONObject mailListDetail(Long listId) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "maillist-detail");
        params.put("id", listId);
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "mloperate.php", params);
        return parseObjectResponse(body);
    }

    /**
     * 等待联系人分类导入完成，拿到 UMail 过滤后的真实地址数
     */
    public JSONObject waitMailListReady(Long listId) {
        for (int retry = 0; retry < MAIL_LIST_QUERY_MAX_RETRY; retry++) {
            JSONObject mailList = mailListDetail(listId);
            Integer inputStatus = extractIntegerValue(mailList, "input_status");
            if (inputStatus == null || inputStatus != 1) {
                return mailList;
            }
            sleepQuietly(MAIL_LIST_QUERY_INTERVAL_MILLIS, "UMail联系人分类导入等待被中断", listId);
        }
        log.error("UMail联系人分类导入超时: listId={}", listId);
        throw new ServiceException(EdmUmailErrorCode.UMAIL_API_TIMEOUT);
    }

    /**
     * 删除联系人分类
     */
    public boolean mailListDel(Long listId) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "maillist-del");
        params.put("id", listId);
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "mloperate.php", params);
        parseSuccessResponse(body);
        return true;
    }

    // ==================== 任务相关接口 ====================

    /**
     * 创建发送任务（使用已上传的模板ID）
     *
     * @param name          任务名称
     * @param tplId         UMail模板ID
     * @param listId        联系人分类ID
     * @param campaign      活动配置
     * @param sendTaskParam 发件参数
     * @param senderName    发件人昵称
     * @param replyAddress  回复地址
     * @param sendStatus    发送状态（1等待启动发送 2立即发送）
     * @param sendTime      发送时间（等待启动发送时需要）
     * @return 任务ID
     */
    public Long taskAdd(String name, Long tplId, Long listId, EdmUmailCampaign campaign,
                        EdmUmailSendTaskParam sendTaskParam, String senderName, String replyAddress,
                        Integer sendStatus, Date sendTime) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "add-task");
        params.put("name", name);
        params.put("tpl_id", tplId);
        params.put("maillist_id", listId);
        params.put("send_domain", sendTaskParam.getSendDomain());
        params.put("send_account", sendTaskParam.getSendAccount());
        if (StrUtil.isNotBlank(senderName)) {
            params.put("send_fullname", senderName);
        }
        if (sendStatus != null) {
            params.put("status", sendStatus);
        }
        if (sendTime != null && sendStatus != null && sendStatus == 1) {
            LocalDateTime localDateTime = LocalDateTime.ofInstant(sendTime.toInstant(), ZoneId.systemDefault());
            params.put("time", UMAIL_TIME_FORMATTER.format(localDateTime));
        }
        if (campaign.getTraceType() != null) {
            params.put("track_status", campaign.getTraceType());
        }
        if (campaign.getSendSpeed() != null && campaign.getSendSpeed() > 0) {
            params.put("hour_speed", campaign.getSendSpeed());
        }
        if (StrUtil.isNotBlank(replyAddress)) {
            params.put("send_replyto", replyAddress);
        }
        if (campaign.getTryResend() != null) {
            params.put("is_delay", Objects.equals(campaign.getTryResend(), 1) ? 1 : -1);
        }
        // 收件人去重，本地已通过 distinctMembersByMail 去重，UMail 侧做二次保底
        params.put("is_duplicate", 1);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "task.php", params);
        return parseTaskAddResponse(body);
    }

    /**
     * 按任务完整参数修改发送任务
     *
     * @param taskId        任务ID
     * @param tplId         UMail模板ID
     * @param listId        UMail联系人分类ID
     * @param campaign      活动信息
     * @param sendTaskParam 发件参数
     * @param senderName    发件人昵称
     * @param replyAddress  回复地址
     * @param sendStatus    发送状态
     * @param sendTime      发送时间
     */
    public void taskEdit(Long taskId, Long tplId, Long listId, EdmUmailCampaign campaign,
                         EdmUmailSendTaskParam sendTaskParam, String senderName, String replyAddress,
                         Integer sendStatus, Date sendTime) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "edit-task");
        params.put("id", taskId);
        params.put("tpl_id", tplId);
        params.put("maillist_id", listId);
        if (sendTaskParam != null) {
            params.put("send_domain", sendTaskParam.getSendDomain());
            params.put("send_account", sendTaskParam.getSendAccount());
        }
        if (StrUtil.isNotBlank(senderName)) {
            params.put("send_fullname", senderName);
        }
        if (sendStatus != null) {
            params.put("send_status", sendStatus);
        }
        // 实测 edit-task 传 time 会导致任务立即执行，这里保留入参仅兼容旧调用，不再下发时间
        if (campaign != null && campaign.getTraceType() != null) {
            params.put("track_status", campaign.getTraceType());
        }
        if (campaign != null && campaign.getSendSpeed() != null && campaign.getSendSpeed() > 0) {
            params.put("hour_speed", campaign.getSendSpeed());
        }
        if (StrUtil.isNotBlank(replyAddress)) {
            params.put("send_replyto", replyAddress);
        }
        if (campaign != null && campaign.getTryResend() != null) {
            params.put("is_delay", Objects.equals(campaign.getTryResend(), 1) ? 1 : -1);
        }
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "task.php", params);
        parseVoidResponse(body);
    }


    /**
     * 获取任务详情（含批次号）
     *
     * @param taskId 任务ID
     * @return 任务详情
     */
    public JSONObject taskDetail(Long taskId) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "task-list");
        params.put("id", taskId);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "task.php", params);
        return unwrapObjectValue(parseObjectResponse(body), "task");
    }

    /**
     * 按发送日期查询任务列表，供本地重试前反查是否已在UMail创建成功
     *
     * @param date 发送日期
     * @return 任务列表
     */
    public List<JSONObject> listTaskByDate(Date date) {
        if (date == null) {
            return Collections.emptyList();
        }
        Map<String, Object> params = new HashMap<>();
        params.put("do", "list-task");
        LocalDateTime localDateTime = LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
        params.put("date", UMAIL_DATE_FORMATTER.format(localDateTime));
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "task.php", params);
        return parseNodeListResponse(body, "task");
    }

    /**
     * 修改任务状态
     *
     * @param taskId     任务ID
     * @param sendStatus 发送状态：-2暂停 1等待启动发送 -3取消
     */
    public void taskEdit(Long taskId, Integer sendStatus) {
        taskEdit(taskId, sendStatus, null);
    }

    /**
     * 修改任务状态/发送时间
     *
     * @param taskId     任务ID
     * @param sendStatus 发送状态
     * @param sendTime   发送时间
     */
    public void taskEdit(Long taskId, Integer sendStatus, Date sendTime) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "edit-task");
        params.put("id", taskId);
        if (sendStatus != null) {
            params.put("send_status", sendStatus);
        }
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "task.php", params);
        parseVoidResponse(body);
    }

    /**
     * 删除发送任务
     *
     * @param taskId 任务ID
     */
    public boolean taskDel(Long taskId) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "del-task");
        params.put("id", taskId);
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "task.php", params);
        JSONObject jsonObject = parseAndCheckXml(body);
        if (!jsonObject.containsKey("status") || !jsonObject.containsKey("data")) {
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
        }
        String status = (String) jsonObject.get("status");
        if (status.equals("success")) {
            return true;
        } else {
            log.info("任务删除失败,失败原因：{}", jsonObject.get("data"));
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_ERROR);
        }
    }

    /**
     * //todo 实现系统内部，查管理端的表
     * 查询服务信息（余额等）
     *
     * @return 服务信息
     */
    public JSONObject serviceInfo() {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "service-info");
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "bs.php", params);
        return parseObjectResponse(body);
    }

    // ==================== 统计相关接口 ====================

    /**
     * 获取任务统计概览
     *
     * @param taskId 任务ID
     * @param ident  任务批次号
     * @return 统计数据
     */
    public JSONObject trackOverview(Long taskId, String ident) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "overview");
        if (taskId != null) {
            params.put("id", taskId);
        }
        if (ident != null) {
            params.put("ident", ident);
        }
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "track.php", params);
        return parseObjectResponse(body);
    }

    /**
     * 获取打开明细
     *
     * @param ident 任务批次号
     * @param page  页码
     * @return 打开明细列表
     */
    public JSONObject trackOpenDetail(String ident, int page) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "open-detail");
        params.put("ident", ident);
        params.put("page", page);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "track.php", params);
        return parseObjectResponse(body);
    }

    /**
     * 获取点击明细
     *
     * @param ident 任务批次号
     * @param page  页码
     * @return 点击明细列表
     */
    public JSONObject trackClickDetail(String ident, int page) {
        Map<String, Object> params = new HashMap<>();
        params.put("do", "click-detail");
        params.put("ident", ident);
        params.put("page", page);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "track.php", params);
        return parseObjectResponse(body);
    }

    /**
     * 获取失败地址
     *
     * @param ident 任务批次号
     * @return 失败地址列表
     */
    public List<Map<String, Object>> failExportAll(String ident) {
        Map<String, Object> params = new HashMap<>();
        params.put("ident", ident);
        String body = httpClient.post(EdmUmailApiUrlConstants.API_NEW_URL + "failexportall.php", params);
        return parseArrayResponse(body);
    }

    /**
     * 获取任务维度真实计费统计
     */
    public JSONObject taskBillingStat(Long taskId, String ident) {
        Map<String, Object> params = new HashMap<>();
        if (taskId != null) {
            params.put("id", taskId);
        }
        if (StrUtil.isNotBlank(ident)) {
            params.put("ident", ident);
        }
        String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "stask.php", params);
        return unwrapObjectValue(parseObjectResponse(body), "task");
    }

    // ==================== 响应解析方法 ====================

    private JSONObject parseAndCheckXml(String body) {
        try {
            Document doc = XmlUtil.parseXml(body);
            Object obj = nodeToObject(doc.getDocumentElement());
            JSONObject json = new JSONObject();
            if (Objects.nonNull(obj)) {
                json = (JSONObject) obj;
            }
            return json;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("UMail XML解析失败: {}", body, e);
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
        }
    }

    private Object nodeToObject(Node node) {
        if (node.getNodeType() == Node.ELEMENT_NODE) {
            Element element = (Element) node;
            NodeList children = element.getChildNodes();
            // check if just text
            boolean hasElementChildren = false;
            for (int i = 0; i < children.getLength(); i++) {
                if (children.item(i).getNodeType() == Node.ELEMENT_NODE) {
                    hasElementChildren = true;
                    break;
                }
            }
            if (!hasElementChildren) {
                return element.getTextContent();
            }
            JSONObject json = new JSONObject();
            for (int i = 0; i < children.getLength(); i++) {
                Node child = children.item(i);
                if (child.getNodeType() == Node.ELEMENT_NODE) {
                    String key = child.getNodeName();
                    Object value = nodeToObject(child);
                    if (json.containsKey(key)) {
                        Object existing = json.get(key);
                        if (existing instanceof JSONArray) {
                            ((JSONArray) existing).add(value);
                        } else {
                            JSONArray array = new JSONArray();
                            array.add(existing);
                            array.add(value);
                            json.put(key, array);
                        }
                    } else {
                        json.put(key, value);
                    }
                }
            }
            return json;
        }
        return null;
    }

    private Long parseIdResponse(String body, String idKey) {
        JSONObject json = parseAndCheckXml(body);
        Long idValue = extractLongValue(json, idKey);
        if (idValue != null) {
            return idValue;
        }
        log.error("UMail接口返回缺少ID字段: idKey={}, response={}", idKey, json);
        throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
    }

    /**
     * 任务创建接口需先校验状态，再提取任务ID，避免仅凭ID字段误判发送成功
     */
    private Long parseTaskAddResponse(String body) {
        JSONObject jsonObject = parseAndCheckXml(body);
        if (!jsonObject.containsKey("status") || !jsonObject.containsKey("data")) {
            log.error("UMail任务创建返回缺少必要字段: body={}", body);
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
        }
        String status = jsonObject.getString("status");
        if (!StrUtil.equalsIgnoreCase(status, "success")) {
            log.error("UMail任务创建失败, status={}, 失败原因：{}", status, jsonObject.get("data"));
            throw new ServiceException(EdmUmailErrorCode.UMAIL_TASK_CREATE_FAILED);
        }
        Long taskId = extractLongValue(jsonObject, "id");
        if (taskId != null) {
            return taskId;
        }
        log.error("UMail任务创建成功但返回缺少任务ID: body={}", body);
        throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
    }

    /**
     * 联系人分类创建接口返回格式与其他 ID 型接口不同，这里单独解析并保留原始失败信息
     */
    private Long parseMailListAddResponse(String body) {
        JSONObject json = parseAndCheckXml(body);
        String status = StrUtil.trim(json.getString("status"));
        if (!StrUtil.equalsIgnoreCase(status, "success")) {
            log.error("UMail联系人分类创建失败: status={}, data={}, body={}", status, json.get("data"), body);
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_ERROR);
        }
        Long listId = extractLongValue(json, "data");
        if (listId != null) {
            return listId;
        }
        log.error("UMail联系人分类创建返回缺少有效ID: status={}, data={}, body={}", status, json.get("data"), body);
        throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
    }

    private String parseStringResponse(String body, String key) {
        JSONObject json = parseAndCheckXml(body);
        if (json.containsKey("data")) {
            Object data = json.get("data");
            if (data instanceof JSONObject) {
                String val = ((JSONObject) data).getString(key);
                if (val != null) {
                    return val;
                }
            }
        }
        return json.getString(key);
    }

    private void parseVoidResponse(String body) {
        parseAndCheckXml(body);
    }

    private void parseSuccessResponse(String body) {
        JSONObject json = parseAndCheckXml(body);
        String status = StrUtil.trim(json.getString("status"));
        if (StrUtil.isBlank(status) || isSuccessStatus(status)) {
            return;
        }
        log.error("UMail接口返回失败: status={}, data={}", status, json.get("data"));
        throw new ServiceException(EdmUmailErrorCode.UMAIL_API_ERROR);
    }

    private JSONObject parseObjectResponse(String body) {
        JSONObject json = parseAndCheckXml(body);
        if (json.containsKey("data")) {
            Object data = json.get("data");
            if (data instanceof JSONObject) {
                return (JSONObject) data;
            }
        }
        return json;
    }

    private List<Map<String, Object>> parseArrayResponse(String body) {
        JSONObject json = parseAndCheckXml(body);
        Object data = json.get("data");
        List<Map<String, Object>> result = new ArrayList<>();
        if (data instanceof JSONObject) {
            result.add((Map<String, Object>) (Map) data);
        } else if (data instanceof JSONArray) {
            JSONArray array = (JSONArray) data;
            for (int i = 0; i < array.size(); i++) {
                Object item = array.get(i);
                if (item instanceof JSONObject) {
                    result.add((Map<String, Object>) (Map) item);
                }
            }
        }
        return result;
    }

    /**
     * 第七章接口返回的 XML 既可能是单节点，也可能是多节点数组，这里统一兼容处理
     */
    private List<JSONObject> parseNodeListResponse(String body, String nodeKey) {
        JSONObject json = parseAndCheckXml(body);
        String status = StrUtil.trim(json.getString("status"));
        if (StrUtil.equalsIgnoreCase(status, "empty")) {
            return Collections.emptyList();
        }
        if (StrUtil.isNotBlank(status) && !isSuccessStatus(status)) {
            log.error("UMail接口返回失败: status={}, data={}", status, json.get("data"));
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_ERROR);
        }
        Object nodeValue = json.get(nodeKey);
        if (nodeValue == null && json.containsKey("data") && json.get("data") instanceof JSONObject dataObject) {
            nodeValue = dataObject.get(nodeKey);
        }
        if (nodeValue == null) {
            return Collections.emptyList();
        }
        List<JSONObject> result = new ArrayList<>();
        if (nodeValue instanceof JSONObject) {
            result.add((JSONObject) nodeValue);
            return result;
        }
        if (nodeValue instanceof JSONArray array) {
            for (Object item : array) {
                if (item instanceof JSONObject) {
                    result.add((JSONObject) item);
                }
            }
        }
        return result;
    }

    private Long parseImportTaskIdResponse(String body) {
        JSONObject json = parseAndCheckXml(body);
        String status = StrUtil.trim(json.getString("status"));
        if (StrUtil.isNotBlank(status) && !isSuccessStatus(status)) {
            log.error("UMail文件导入提交失败: status={}, data={}", status, json.get("data"));
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_ERROR);
        }
        Long importTaskId = extractLongValue(json, "id");
        if (importTaskId != null) {
            return importTaskId;
        }
        log.error("UMail文件导入返回缺少任务ID: response={}", json);
        throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
    }

    /**
     * 等待UMail完成联系人文件解析，避免后续任务创建时名单尚未生效
     */
    private void waitMailListFileImportCompleted(Long importTaskId) {
        for (int retry = 0; retry < FILE_IMPORT_QUERY_MAX_RETRY; retry++) {
            Map<String, Object> params = new HashMap<>();
            params.put("do", "ml-addr-add-file-query");
            params.put("id", importTaskId);
            String body = httpClient.get(EdmUmailApiUrlConstants.API_NEW_URL + "mloperate.php", params);
            JSONObject json = parseAndCheckXml(body);
            String status = StrUtil.trim(json.getString("status"));
            if (StrUtil.equalsIgnoreCase(status, "success")) {
                return;
            }
            if (StrUtil.equalsIgnoreCase(status, "no_complete")) {
                sleepForFileImport(importTaskId);
                continue;
            }
            log.error("UMail文件导入解析失败: importTaskId={}, status={}, data={}",
                    importTaskId, status, json.get("data"));
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_ERROR);
        }
        log.error("UMail文件导入解析超时: importTaskId={}", importTaskId);
        throw new ServiceException(EdmUmailErrorCode.UMAIL_API_TIMEOUT);
    }

    private void sleepForFileImport(Long importTaskId) {
        sleepQuietly(FILE_IMPORT_QUERY_INTERVAL_MILLIS, "UMail文件导入等待被中断", importTaskId);
    }

    private boolean isSuccessStatus(String status) {
        return StrUtil.equalsAnyIgnoreCase(status, "success", "success_and_check_ok");
    }

    private Long extractLongValue(JSONObject json, String idKey) {
        if (json == null || StrUtil.isBlank(idKey)) {
            return null;
        }
        Long value = json.getLong(idKey);
        if (value != null) {
            return value;
        }
        Object data = json.get("data");
        if (data instanceof JSONObject) {
            return ((JSONObject) data).getLong(idKey);
        }
        if (data != null) {
            String text = StrUtil.trim(String.valueOf(data));
            if (StrUtil.isNumeric(text)) {
                return Long.valueOf(text);
            }
        }
        return null;
    }

    private Integer extractIntegerValue(JSONObject json, String key) {
        if (json == null || StrUtil.isBlank(key)) {
            return null;
        }
        Integer value = json.getInteger(key);
        if (value != null) {
            return value;
        }
        Object nestedValue = json.get(key);
        if (nestedValue != null && StrUtil.isNotBlank(String.valueOf(nestedValue))) {
            try {
                return Integer.valueOf(String.valueOf(nestedValue));
            } catch (NumberFormatException ignore) {
                log.warn("UMail整数字段解析失败: key={}, value={}", key, nestedValue);
            }
        }
        Object data = json.get("data");
        if (data instanceof JSONObject) {
            return ((JSONObject) data).getInteger(key);
        }
        return null;
    }

    private JSONObject unwrapObjectValue(JSONObject json, String key) {
        if (json == null || StrUtil.isBlank(key)) {
            return json;
        }
        Object value = json.get(key);
        if (value instanceof JSONObject) {
            return (JSONObject) value;
        }
        return json;
    }

    private void sleepQuietly(int sleepMillis, String message, Long bizId) {
        try {
            Thread.sleep(sleepMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("{}: bizId={}", message, bizId, e);
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_ERROR);
        }
    }
}
