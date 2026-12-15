package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationImportRecordMapper;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationReceiveLeadMapper;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationReceiveLogMapper;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationResponseStatusMapper;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationSourceMapper;
import com.huake.erp.edm.marketing.lead.aggregation.message.MarketingLeadAggregationMessage;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationAcceptResultDto;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationImportMessageDto;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationImportRecord;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationReceiveLead;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationReceiveLog;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationResponseStatus;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationImportResultStatusEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationImportTargetEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationReceiveFailReasonEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationReceiveStatusEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationResponseStatusTypeEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 线索聚合接收服务
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Slf4j
@Service
public class MarketingLeadAggregationReceiveService extends ServiceImpl<MarketingLeadAggregationReceiveLeadMapper, MarketingLeadAggregationReceiveLead> {

    private static final MediaType JAVASCRIPT_MEDIA_TYPE = MediaType.parseMediaType("application/javascript;charset=UTF-8");
    private static final String RESPONSE_STATUS_KEY = "code";
    private static final String RESPONSE_MESSAGE_KEY = "message";
    private static final String RESPONSE_SUCCESS_CODE = "0";
    private static final String RESPONSE_SUCCESS_MESSAGE = "success";
    private static final String RESPONSE_UNAUTHORIZED_CODE = "401";
    private static final String RESPONSE_UNAUTHORIZED_MESSAGE = "invalid website token";
    private static final String RESPONSE_FORBIDDEN_CODE = "403";
    private static final String RESPONSE_FORBIDDEN_MESSAGE = "white domain forbidden";
    private static final String RESPONSE_NOT_FOUND_CODE = "404";
    private static final String RESPONSE_NOT_FOUND_MESSAGE = "source not found";
    private static final String RESPONSE_BAD_REQUEST_CODE = "400";
    private static final String RESPONSE_BAD_REQUEST_MESSAGE = "platformLeadId required";
    // Webhook请求重复时,统一返回中文提示便于操作者排查
    private static final String RESPONSE_DUPLICATE_MESSAGE_CN = "平台线索ID重复";
    private static final String RESPONSE_RATE_LIMIT_CODE = "429";
    private static final String RESPONSE_RATE_LIMIT_MESSAGE = "too many requests";
    private static final String RESPONSE_SYSTEM_ERROR_CODE = "500";
    private static final String RESPONSE_SYSTEM_ERROR_MESSAGE = "system error";
    private static final String HEADER_X_FORWARDED_FOR = "X-Forwarded-For";
    private static final String HEADER_X_REAL_IP = "X-Real-IP";
    private static final String HEADER_ORIGIN = "Origin";
    private static final String HEADER_REFERER = "Referer";
    private static final String HEADER_AUTHORIZATION = "Authorization";
    private static final String AUTHORIZATION_BEARER_PREFIX = "Bearer ";

    @Value("${marketing.lead.aggregation.system-user-id:0}")
    private Long systemUserId;

    @Resource
    private MarketingLeadAggregationWebsiteEmbedJsService websiteEmbedJsService;

    @Resource
    private MarketingLeadAggregationSourceMapper sourceMapper;

    @Resource
    private MarketingLeadAggregationReceiveLogMapper receiveLogMapper;

    @Resource
    private MarketingLeadAggregationResponseStatusMapper responseStatusMapper;

    @Resource
    private MarketingLeadAggregationImportRecordMapper importRecordMapper;

    @Resource
    private MarketingLeadAggregationReceiveRateLimitService rateLimitService;

    @Resource
    private MarketingLeadAggregationWebsiteWhiteDomainValidateService whiteDomainValidateService;

    @Resource
    private MarketingLeadAggregationParserService parserService;

    @Resource
    private OutboxService outboxService;

    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<Map<String, Object>> receive(String platformCode,
                                                       String ruleCode,
                                                       String rawBody,
                                                       HttpServletRequest request) {
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            return doReceive(platformCode, ruleCode, rawBody, request);
        } finally {
            restoreTenantIgnore(previousTenantIgnore);
        }
    }

    private ResponseEntity<Map<String, Object>> doReceive(String platformCode,
                                                          String ruleCode,
                                                          String rawBody,
                                                          HttpServletRequest request) {
        Date receiveTime = new Date();
        String requestIp = resolveRequestIp(request);
        MarketingLeadAggregationSourcePlatformEnum platformEnum = MarketingLeadAggregationSourcePlatformEnum.getByPlatformCode(platformCode);
        MarketingLeadAggregationSource source = getSource(ruleCode, platformEnum);
        // 飞鱼CRM、百度爱番番只识别 HTTP 200,业务结果全部放入响应体,
        // 非则飞鱼报"http_post url调用失败,返回http状态码为【400】",百度报"客户服务器未返回信息"
        boolean httpOkOnly = MarketingLeadAggregationSourcePlatformEnum.FEIYU_CRM.equals(platformEnum)
                || MarketingLeadAggregationSourcePlatformEnum.BAIDU_MARKETING.equals(platformEnum);
        if (Objects.isNull(source)) {
            saveReceiveLog(null, null, MarketingLeadAggregationReceiveStatusEnum.FAILED.getCode(),
                    MarketingLeadAggregationReceiveFailReasonEnum.WEBHOOK_ID_NOT_EXIST.getCode(), RESPONSE_NOT_FOUND_MESSAGE, requestIp, receiveTime);
            return buildFailureEntity(httpOkOnly, HttpStatus.NOT_FOUND, RESPONSE_NOT_FOUND_CODE, RESPONSE_NOT_FOUND_MESSAGE);
        }

        JSONObject payload = parserService.parsePayload(rawBody);
        if (!validateWebsiteToken(source, platformEnum, payload, request)) {
            recordImmediateFailure(source, null, MarketingLeadAggregationReceiveFailReasonEnum.WEBSITE_TOKEN_ERROR.getCode(),
                    RESPONSE_UNAUTHORIZED_MESSAGE, requestIp, receiveTime);
            return buildFailureEntity(httpOkOnly, HttpStatus.UNAUTHORIZED, RESPONSE_UNAUTHORIZED_CODE, RESPONSE_UNAUTHORIZED_MESSAGE);
        }
        if (!validateWebsiteWhiteDomain(source, platformEnum, request, requestIp)) {
            recordImmediateFailure(source, null, MarketingLeadAggregationReceiveFailReasonEnum.WHITE_DOMAIN_ERROR.getCode(),
                    RESPONSE_FORBIDDEN_MESSAGE, requestIp, receiveTime);
            return buildFailureEntity(httpOkOnly, HttpStatus.FORBIDDEN, RESPONSE_FORBIDDEN_CODE, RESPONSE_FORBIDDEN_MESSAGE);
        }
        if (!rateLimitService.tryAcquire(source.getSourceId())) {
            recordImmediateFailure(source, null, MarketingLeadAggregationReceiveFailReasonEnum.RATE_LIMIT_ERROR.getCode(),
                    RESPONSE_RATE_LIMIT_MESSAGE, requestIp, receiveTime);
            return buildFailureEntity(httpOkOnly, HttpStatus.TOO_MANY_REQUESTS, RESPONSE_RATE_LIMIT_CODE, RESPONSE_RATE_LIMIT_MESSAGE);
        }

        String platformLeadId = parserService.extractPlatformLeadId(source, rawBody);
        if (StrUtil.isBlank(platformLeadId)) {
            recordImmediateFailure(source, null, MarketingLeadAggregationReceiveFailReasonEnum.SYSTEM_ERROR.getCode(),
                    RESPONSE_BAD_REQUEST_MESSAGE, requestIp, receiveTime);
            return buildFailureEntity(httpOkOnly, HttpStatus.BAD_REQUEST, RESPONSE_BAD_REQUEST_CODE, RESPONSE_BAD_REQUEST_MESSAGE);
        }

        MarketingLeadAggregationReceiveLead receiveLead;
        try {
            receiveLead = saveReceiveLead(source, platformLeadId, normalizeRawPayload(rawBody), receiveTime);
        } catch (DuplicateKeyException ex) {
            String duplicateMessage = buildDuplicatePlatformLeadIdMessage(platformEnum, platformLeadId);
            recordImmediateFailure(source, null, MarketingLeadAggregationReceiveFailReasonEnum.SYSTEM_ERROR.getCode(),
                    duplicateMessage, requestIp, receiveTime);
            return buildFailureEntity(httpOkOnly, HttpStatus.BAD_REQUEST, RESPONSE_BAD_REQUEST_CODE, duplicateMessage);
        } catch (Exception ex) {
            log.error("线索聚合接收原始数据保存失败, sourceId={}, platformLeadId={}", source.getSourceId(), platformLeadId, ex);
            recordImmediateFailure(source, null, MarketingLeadAggregationReceiveFailReasonEnum.SYSTEM_ERROR.getCode(),
                    RESPONSE_SYSTEM_ERROR_MESSAGE, requestIp, receiveTime);
            return buildFailureEntity(httpOkOnly, HttpStatus.INTERNAL_SERVER_ERROR, RESPONSE_SYSTEM_ERROR_CODE, RESPONSE_SYSTEM_ERROR_MESSAGE);
        }

        MarketingLeadAggregationImportRecord importRecord = savePendingImportRecord(source, receiveLead, receiveTime);
        try {
            outboxService.sendMessage(buildImportMessage(source, receiveLead), MarketingLeadAggregationMessage.importReceiveLead());
        } catch (Exception ex) {
            log.error("线索聚合Outbox消息写入失败, sourceId={}, receiveId={}", source.getSourceId(), receiveLead.getReceiveId(), ex);
            markImportRecordFailed(importRecord.getRecordId(), source, RESPONSE_SYSTEM_ERROR_MESSAGE);
            sourceMapper.updateImportResultQuietly(source.getSourceId(),
                    MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode(), null);
            MarketingLeadAggregationReceiveLog receiveLog = saveReceiveLog(source, receiveLead.getReceiveId(),
                    MarketingLeadAggregationReceiveStatusEnum.FAILED.getCode(),
                    MarketingLeadAggregationReceiveFailReasonEnum.SYSTEM_ERROR.getCode(),
                    RESPONSE_SYSTEM_ERROR_MESSAGE, requestIp, receiveTime);
            updateReceiveLogId(source, receiveLead.getReceiveId(), receiveLog.getLogId());
            return buildFailureEntity(httpOkOnly, HttpStatus.INTERNAL_SERVER_ERROR, RESPONSE_SYSTEM_ERROR_CODE, RESPONSE_SYSTEM_ERROR_MESSAGE);
        }

        MarketingLeadAggregationReceiveLog receiveLog = saveReceiveLog(source, receiveLead.getReceiveId(),
                MarketingLeadAggregationReceiveStatusEnum.SUCCESS.getCode(), null, null, requestIp, receiveTime);
        updateReceiveLogId(source, receiveLead.getReceiveId(), receiveLog.getLogId());
        updateSourceReceiveTime(source, receiveTime);
        return ResponseEntity.ok(buildConfiguredResponse(source, MarketingLeadAggregationResponseStatusTypeEnum.SUCCESS.getCode(),
                RESPONSE_SUCCESS_CODE, RESPONSE_SUCCESS_MESSAGE));
    }

    public ResponseEntity<String> embedFormJs(String ruleCode) {
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            BaseResult<String> renderResult = websiteEmbedJsService.renderByRuleCode(ruleCode);
            if (!renderResult.isSuccess()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .contentType(JAVASCRIPT_MEDIA_TYPE)
                        .body("");
            }
            return ResponseEntity.ok()
                    .contentType(JAVASCRIPT_MEDIA_TYPE)
                    .body(renderResult.getData());
        } finally {
            restoreTenantIgnore(previousTenantIgnore);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public MarketingLeadAggregationAcceptResultDto acceptPulledLead(MarketingLeadAggregationSource source,
                                                                    String platformLeadId,
                                                                    String rawPayload,
                                                                    Date receiveTime) {
        MarketingLeadAggregationAcceptResultDto resultDto = new MarketingLeadAggregationAcceptResultDto();
        resultDto.setPlatformLeadId(StrUtil.trim(platformLeadId));
        resultDto.setAccepted(false);
        resultDto.setDuplicate(false);
        try {
            MarketingLeadAggregationReceiveLead receiveLead = saveReceiveLead(source, platformLeadId, normalizeRawPayload(rawPayload), receiveTime);
            MarketingLeadAggregationImportRecord importRecord = savePendingImportRecord(source, receiveLead, receiveTime);
            outboxService.sendMessage(buildImportMessage(source, receiveLead), MarketingLeadAggregationMessage.importReceiveLead());
            MarketingLeadAggregationReceiveLog receiveLog = saveReceiveLog(source, receiveLead.getReceiveId(),
                    MarketingLeadAggregationReceiveStatusEnum.SUCCESS.getCode(), null, null, null, receiveTime);
            updateReceiveLogId(source, receiveLead.getReceiveId(), receiveLog.getLogId());
            updateSourceReceiveTime(source, receiveTime);
            resultDto.setAccepted(true);
            resultDto.setReceiveId(importRecord.getReceiveId());
            resultDto.setReceiveLogId(receiveLog.getLogId());
            return resultDto;
        } catch (DuplicateKeyException ex) {
            resultDto.setDuplicate(true);
            return resultDto;
        }
    }

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void recordPullFailure(MarketingLeadAggregationSource source,
                                  Integer failReason,
                                  String errorMessage,
                                  Date receiveTime) {
        recordImmediateFailure(source, null, failReason, errorMessage, null, receiveTime);
    }

    private MarketingLeadAggregationSource getSource(String ruleCode, MarketingLeadAggregationSourcePlatformEnum platformEnum) {
        if (StrUtil.isBlank(ruleCode) || Objects.isNull(platformEnum)) {
            return null;
        }
        return sourceMapper.selectOne(new LambdaQueryWrapper<MarketingLeadAggregationSource>()
                .eq(MarketingLeadAggregationSource::getRuleCode, ruleCode)
                .eq(MarketingLeadAggregationSource::getSourcePlatform, platformEnum.getCode())
                .eq(MarketingLeadAggregationSource::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
    }

    private boolean validateWebsiteToken(MarketingLeadAggregationSource source,
                                         MarketingLeadAggregationSourcePlatformEnum platformEnum,
                                         JSONObject payload,
                                         HttpServletRequest request) {
        // 官网推送暂时停用Token校验，后续需要恢复时还原以下校验逻辑。
//        if (!MarketingLeadAggregationSourcePlatformEnum.WEBSITE.equals(platformEnum)) {
//            return true;
//        }
//        String websiteToken = resolveWebsiteToken(payload, request);
//        return StrUtil.isNotBlank(websiteToken) && Objects.equals(source.getWebsiteToken(), websiteToken);
        return true;
    }

    private String resolveWebsiteToken(JSONObject payload, HttpServletRequest request) {
        String authorization = Objects.isNull(request) ? null : request.getHeader(HEADER_AUTHORIZATION);
        if (StrUtil.isNotBlank(authorization) && StrUtil.startWithIgnoreCase(authorization, AUTHORIZATION_BEARER_PREFIX)) {
            return StrUtil.trim(StrUtil.removePrefixIgnoreCase(authorization, AUTHORIZATION_BEARER_PREFIX));
        }
        return Objects.isNull(payload) ? null : StrUtil.trim(payload.getStr("websiteToken"));
    }

    private boolean validateWebsiteWhiteDomain(MarketingLeadAggregationSource source,
                                               MarketingLeadAggregationSourcePlatformEnum platformEnum,
                                               HttpServletRequest request,
                                               String requestIp) {
        if (!MarketingLeadAggregationSourcePlatformEnum.WEBSITE.equals(platformEnum)) {
            return true;
        }
        String origin = Objects.isNull(request) ? null : request.getHeader(HEADER_ORIGIN);
        String referer = Objects.isNull(request) ? null : request.getHeader(HEADER_REFERER);
        return whiteDomainValidateService.validate(source, origin, referer, requestIp);
    }

    private MarketingLeadAggregationReceiveLead saveReceiveLead(MarketingLeadAggregationSource source,
                                                                String platformLeadId,
                                                                String rawPayload,
                                                                Date receiveTime) {
        MarketingLeadAggregationReceiveLead receiveLead = new MarketingLeadAggregationReceiveLead();
        receiveLead.setSourceId(source.getSourceId());
        receiveLead.setPlatformLeadId(StrUtil.trim(platformLeadId));
        receiveLead.setRawPayload(rawPayload);
        receiveLead.setReceiveTime(receiveTime);
        receiveLead.setOrgId(source.getOrgId());
        receiveLead.setTenantId(source.getTenantId());
        receiveLead.setCreateBy(systemUserId);
        receiveLead.setCreateTime(receiveTime);
        baseMapper.insert(receiveLead);
        return receiveLead;
    }

    private MarketingLeadAggregationImportRecord savePendingImportRecord(MarketingLeadAggregationSource source,
                                                                         MarketingLeadAggregationReceiveLead receiveLead,
                                                                         Date receiveTime) {
        MarketingLeadAggregationImportTargetEnum importTargetEnum = MarketingLeadAggregationImportTargetEnum.getByCode(source.getImportTarget());
        MarketingLeadAggregationImportRecord importRecord = new MarketingLeadAggregationImportRecord();
        importRecord.setSourceId(source.getSourceId());
        importRecord.setReceiveId(receiveLead.getReceiveId());
        importRecord.setSourceNameSnapshot(source.getSourceName());
        importRecord.setSourcePlatform(source.getSourcePlatform());
        importRecord.setPlatformLeadId(receiveLead.getPlatformLeadId());
        importRecord.setImportTarget(source.getImportTarget());
        importRecord.setResultStatus(MarketingLeadAggregationImportResultStatusEnum.PENDING.getCode());
        importRecord.setBusinessType(Objects.nonNull(importTargetEnum) ? importTargetEnum.getBusinessType() : null);
        importRecord.setImportTime(receiveTime);
        importRecord.setRetryCount(0);
        importRecord.setOrgId(source.getOrgId());
        importRecord.setTenantId(source.getTenantId());
        importRecord.setCreateBy(systemUserId);
        importRecord.setCreateTime(receiveTime);
        importRecordMapper.insert(importRecord);
        return importRecord;
    }

    private MarketingLeadAggregationReceiveLog saveReceiveLog(MarketingLeadAggregationSource source,
                                                              Long receiveId,
                                                              Integer status,
                                                              Integer failReason,
                                                              String errorMessage,
                                                              String requestIp,
                                                              Date receiveTime) {
        MarketingLeadAggregationReceiveLog receiveLog = new MarketingLeadAggregationReceiveLog();
        if (Objects.nonNull(source)) {
            receiveLog.setSourceId(source.getSourceId());
            receiveLog.setTenantId(source.getTenantId());
        }
        receiveLog.setReceiveId(receiveId);
        receiveLog.setStatus(status);
        receiveLog.setFailReason(failReason);
        receiveLog.setErrorMessage(errorMessage);
        receiveLog.setReceiveTime(receiveTime);
        receiveLog.setRequestIp(requestIp);
        receiveLogMapper.insert(receiveLog);
        return receiveLog;
    }

    private void recordImmediateFailure(MarketingLeadAggregationSource source,
                                        Long receiveId,
                                        Integer failReason,
                                        String errorMessage,
                                        String requestIp,
                                        Date receiveTime) {
        saveReceiveLog(source, receiveId, MarketingLeadAggregationReceiveStatusEnum.FAILED.getCode(),
                failReason, errorMessage, requestIp, receiveTime);
    }

    private void updateReceiveLogId(MarketingLeadAggregationSource source, Long receiveId, Long receiveLogId) {
        update(new LambdaUpdateWrapper<MarketingLeadAggregationReceiveLead>()
                .set(MarketingLeadAggregationReceiveLead::getReceiveLogId, receiveLogId)
                .eq(MarketingLeadAggregationReceiveLead::getReceiveId, receiveId)
                .eq(MarketingLeadAggregationReceiveLead::getSourceId, source.getSourceId())
                .eq(MarketingLeadAggregationReceiveLead::getTenantId, source.getTenantId()));
    }

    private void markImportRecordFailed(Long recordId, MarketingLeadAggregationSource source, String failReason) {
        importRecordMapper.update(null, new LambdaUpdateWrapper<MarketingLeadAggregationImportRecord>()
                .set(MarketingLeadAggregationImportRecord::getResultStatus, MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode())
                .set(MarketingLeadAggregationImportRecord::getFailReason, failReason)
                .set(MarketingLeadAggregationImportRecord::getProcessedTime, new Date())
                .eq(MarketingLeadAggregationImportRecord::getRecordId, recordId)
                .eq(MarketingLeadAggregationImportRecord::getTenantId, source.getTenantId()));
    }

    private void updateSourceReceiveTime(MarketingLeadAggregationSource source, Date receiveTime) {
        sourceMapper.updateLastReceiveTimeQuietly(source.getSourceId(), source.getTenantId(), receiveTime,
                NormalDeleteEnum.NORMAL.getKey());
    }

    private MarketingLeadAggregationImportMessageDto buildImportMessage(MarketingLeadAggregationSource source,
                                                                        MarketingLeadAggregationReceiveLead receiveLead) {
        MarketingLeadAggregationImportMessageDto messageDto = new MarketingLeadAggregationImportMessageDto();
        messageDto.setReceiveId(receiveLead.getReceiveId());
        messageDto.setSourceId(source.getSourceId());
        messageDto.setSourcePlatform(source.getSourcePlatform());
        messageDto.setPlatformLeadId(receiveLead.getPlatformLeadId());
        messageDto.setTenantId(receiveLead.getTenantId());
        messageDto.setOrgId(receiveLead.getOrgId());
        return messageDto;
    }

    private Map<String, Object> buildConfiguredResponse(MarketingLeadAggregationSource source,
                                                        Integer statusType,
                                                        String defaultCode,
                                                        String defaultMessage) {
        MarketingLeadAggregationResponseStatus responseStatus = null;
        if (Objects.nonNull(source)) {
            responseStatus = responseStatusMapper.selectOne(new LambdaQueryWrapper<MarketingLeadAggregationResponseStatus>()
                    .eq(MarketingLeadAggregationResponseStatus::getSourceId, source.getSourceId())
                    .eq(MarketingLeadAggregationResponseStatus::getStatusType, statusType)
                    .eq(MarketingLeadAggregationResponseStatus::getTenantId, source.getTenantId())
                    .eq(MarketingLeadAggregationResponseStatus::getOrgId, source.getOrgId())
                    .last("LIMIT 1"));
        }
        String statusKey = Objects.nonNull(source) ? StrUtil.blankToDefault(source.getResponseStatusKey(), RESPONSE_STATUS_KEY) : RESPONSE_STATUS_KEY;
        String messageKey = Objects.nonNull(source) ? StrUtil.blankToDefault(source.getResponseMessageKey(), RESPONSE_MESSAGE_KEY) : RESPONSE_MESSAGE_KEY;
        String statusCode = Objects.nonNull(responseStatus) ? responseStatus.getStatusCode() : defaultCode;
        String statusMessage = Objects.nonNull(responseStatus) ? responseStatus.getStatusMessage() : defaultMessage;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(statusKey, statusCode);
        body.put(messageKey, statusMessage);
        return body;
    }

    private Map<String, Object> buildResponse(String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(RESPONSE_STATUS_KEY, code);
        body.put(RESPONSE_MESSAGE_KEY, message);
        return body;
    }

    /**
     * 构建Webhook失败响应。百度爱番番等第三方只识别 HTTP 200,
     * 业务结果需通过响应体携带;httpOkOnly=true 时统一返回 200,
     * 避免第三方因非 200 状态码丢弃响应体而显示"客户服务器未返回信息"。
     */
    private ResponseEntity<Map<String, Object>> buildFailureEntity(boolean httpOkOnly,
                                                                   HttpStatus status,
                                                                   String code,
                                                                   String message) {
        Map<String, Object> body = buildResponse(code, message);
        if (httpOkOnly) {
            return ResponseEntity.ok().body(body);
        }
        return ResponseEntity.status(status).body(body);
    }

    private String buildDuplicatePlatformLeadIdMessage(MarketingLeadAggregationSourcePlatformEnum platformEnum,
                                                        String platformLeadId) {
        String trimPlatformLeadId = StrUtil.trim(platformLeadId);
        if (StrUtil.isBlank(trimPlatformLeadId)) {
            return RESPONSE_DUPLICATE_MESSAGE_CN;
        }
        return RESPONSE_DUPLICATE_MESSAGE_CN + ": " + trimPlatformLeadId;
    }

    private String normalizeRawPayload(String rawBody) {
        String trimBody = StrUtil.trim(rawBody);
        if (StrUtil.isBlank(trimBody)) {
            return "{}";
        }
        if (JSONUtil.isTypeJSON(trimBody)) {
            return trimBody;
        }
        return "{}";
    }

    private String resolveRequestIp(HttpServletRequest request) {
        if (Objects.isNull(request)) {
            return null;
        }
        String xForwardedFor = request.getHeader(HEADER_X_FORWARDED_FOR);
        if (StrUtil.isNotBlank(xForwardedFor)) {
            return StrUtil.trim(StrUtil.subBefore(xForwardedFor, ",", false));
        }
        String realIp = request.getHeader(HEADER_X_REAL_IP);
        if (StrUtil.isNotBlank(realIp)) {
            return StrUtil.trim(realIp);
        }
        return request.getRemoteAddr();
    }

    private void restoreTenantIgnore(boolean previousTenantIgnore) {
        if (previousTenantIgnore) {
            TenantIgnoreContext.setIgnore(true);
            return;
        }
        TenantIgnoreContext.clear();
    }
}
