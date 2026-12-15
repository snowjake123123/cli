package com.huake.erp.common.config.agent;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.agent.desens.AgentWriteMaskScanner;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.agent.AgentPreviewData;
import com.huake.erp.model.base.vo.agent.AgentPreviewRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * AI Agent 写操作执行器：服务端强制“预览 → 用户确认 → 执行”
 *
 * <p>所有 /agent/** 写接口必须经此执行，控制器不得自行决定是否需要确认。</p>
 * <ol>
 *   <li>无确认令牌：只执行 preview（校验、查重、生成 willWrite，不落库），签发令牌，返回 87001 + 预览</li>
 *   <li>带确认令牌：校验同租户/组织/用户/动作与请求体哈希，抢占后执行 execute，成功结果缓存 10 分钟</li>
 *   <li>同一令牌再次提交直接返回首次成功结果（幂等）</li>
 * </ol>
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentWriteExecutor {

    private final AgentConfirmTokenService confirmTokenService;

    private final AgentRateLimiter rateLimiter;

    /**
     * 执行写操作
     *
     * @param action  动作，如 customer.create
     * @param reqVo   入参（参与请求体哈希）
     * @param preview 预览逻辑，不得落库
     * @param execute 执行逻辑
     * @param <T>     执行结果类型
     * @return 预览（87001）、执行结果或确认错误
     */
    public <T> BaseResult<?> execute(String action, Object reqVo, Supplier<BaseResult<AgentPreviewData>> preview,
                                     Supplier<BaseResult<T>> execute) {
        String maskedField = AgentWriteMaskScanner.findMaskedField(reqVo);
        if (maskedField != null) {
            // 只记录字段路径，不记录提交值，避免敏感内容进入日志；预览与确认两个阶段均拒绝。
            log.warn("agent write rejected because masked placeholder was submitted, action={}, field={}",
                    action, maskedField);
            AgentRequestContext.setAttribute(AgentCons.ATTR_OPERATION, AgentCons.OPERATION_CONFIRM_REJECTED);
            return BaseResult.ofFail(AgentErrorCode.MASK_PLACEHOLDER_REJECTED);
        }
        String token = AgentRequestContext.header(AgentCons.CONFIRM_TOKEN_HEADER);
        if (CharSequenceUtil.isBlank(token)) {
            return doPreview(action, reqVo, preview);
        }
        return doConfirm(action, reqVo, token, execute);
    }

    /**
     * 预览并签发确认令牌
     */
    private BaseResult<?> doPreview(String action, Object reqVo, Supplier<BaseResult<AgentPreviewData>> preview) {
        AgentRequestContext.setAttribute(AgentCons.ATTR_OPERATION, AgentCons.OPERATION_PREVIEW);
        BaseResult<AgentPreviewData> previewResult = preview.get();
        if (previewResult == null || !previewResult.isSuccess()) {
            return previewResult;
        }
        AgentPreviewData data = previewResult.getData();
        SecurityUserInfo user = SecurityUtil.getUser();
        AgentConfirmRecord record = new AgentConfirmRecord();
        record.setTenantId(user.getTenantId());
        record.setOrgId(user.getOrgId());
        record.setUserId(user.getUserId());
        record.setAction(action);
        record.setBodyHash(confirmTokenService.bodyHash(reqVo));
        String token = confirmTokenService.issue(record);

        AgentPreviewRespVo respVo = new AgentPreviewRespVo();
        respVo.setAction(action);
        respVo.setWillWrite(withOrg(user, data == null ? null : data.getWillWrite()));
        if (data != null) {
            respVo.setWarnings(data.getWarnings());
            respVo.setDefaults(data.getDefaults());
            AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, data.getTargetName());
        }
        respVo.setConfirmToken(token);
        respVo.setExpiresIn(AgentCons.CONFIRM_TOKEN_TTL_SECONDS);
        return BaseResult.ofFail(AgentErrorCode.CONFIRM_REQUIRED, respVo);
    }

    /**
     * 写入预览第一项固定为本次写入的组织，防止多组织用户写错组织
     */
    private static Map<String, Object> withOrg(SecurityUserInfo user, Map<String, Object> willWrite) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(AgentCons.PREVIEW_ORG_LABEL, CharSequenceUtil.blankToDefault(user.getOrgName(), String.valueOf(user.getOrgId())));
        if (willWrite != null) {
            willWrite.forEach((k, v) -> {
                if (!AgentCons.PREVIEW_ORG_LABEL.equals(k)) {
                    result.put(k, v);
                }
            });
        }
        return result;
    }

    /**
     * 校验确认令牌并执行
     */
    private <T> BaseResult<?> doConfirm(String action, Object reqVo, String token, Supplier<BaseResult<T>> execute) {
        AgentRequestContext.setAttribute(AgentCons.ATTR_OPERATION, AgentCons.OPERATION_WRITE);
        AgentConfirmRecord record = confirmTokenService.get(token);
        if (record == null) {
            // 令牌已被成功使用：幂等返回首次结果
            String cached = confirmTokenService.result(token);
            if (cached != null) {
                return BaseResult.ofSuccess(JSON.parse(cached));
            }
            return reject(AgentErrorCode.CONFIRM_EXPIRED);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!Objects.equals(record.getTenantId(), user.getTenantId()) || !Objects.equals(record.getOrgId(), user.getOrgId())
                || !Objects.equals(record.getUserId(), user.getUserId()) || !Objects.equals(record.getAction(), action)) {
            return reject(AgentErrorCode.CONFIRM_MISMATCH);
        }
        if (!Objects.equals(record.getBodyHash(), confirmTokenService.bodyHash(reqVo))) {
            return reject(AgentErrorCode.CONFIRM_BODY_MISMATCH);
        }
        // 写操作配额：只在真正执行时计数，预览与幂等重放不计
        ErrorCodeModel quota = rateLimiter.acquireWrite(user.getAccountId());
        if (quota != null) {
            AgentRequestContext.setAttribute(AgentCons.ATTR_OPERATION, AgentCons.OPERATION_CONFIRM_REJECTED);
            return BaseResult.ofFailWithArgs(quota, rateLimiter.writeQuotaArg(quota));
        }
        if (!confirmTokenService.lock(token)) {
            String cached = confirmTokenService.result(token);
            if (cached != null) {
                return BaseResult.ofSuccess(JSON.parse(cached));
            }
            return BaseResult.ofFail(AgentErrorCode.CONFIRM_IN_PROGRESS);
        }
        BaseResult<T> result;
        try {
            result = execute.get();
        } catch (RuntimeException e) {
            // 业务事务已回滚，释放执行权允许用户修正后重试
            confirmTokenService.unlock(token);
            throw e;
        }
        if (result != null && result.isSuccess()) {
            confirmTokenService.complete(token, JSON.toJSONString(result.getData()));
        } else {
            confirmTokenService.unlock(token);
        }
        return result;
    }

    /**
     * 确认被拒：标记审计操作类型
     */
    private BaseResult<?> reject(ErrorCodeModel code) {
        AgentRequestContext.setAttribute(AgentCons.ATTR_OPERATION, AgentCons.OPERATION_CONFIRM_REJECTED);
        return BaseResult.ofFail(code);
    }
}
