package com.huake.erp.common.ai.mail;

import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 邮件智能建议上下文，供 jh-mail 透传用户令牌调用（按当前用户的数据权限取数；不在 /internal/ai/** 下，那里只给 jh-ai 验签调用）。
 * 同时校验 Feign 内部调用标记和组织用户认证身份。
 *
 * @author ai
 * @since 2026-11-16
 */
@RestController
@RequestMapping("/internal/mail-ai")
@RequiredArgsConstructor
public class MailAiContextController {

    private final MailAiContextService mailAiContextService;

    /**
     * 依据档案与往来邮件 ID
     *
     * @param feignRequest 服务间调用标识头
     * @param req          请求
     * @return 上下文
     */
    @PostMapping("/context")
    public BaseResult<MailAiContextRespVo> context(
            @RequestHeader(value = SecurityCons.FEIGN_REQUEST, required = false) String feignRequest,
            @RequestBody MailAiContextReqVo req) {
        if (!SecurityCons.FEIGN_REQUEST_VALUE.equals(feignRequest) || SecurityUtil.authenticatedOrgUser() == null) {
            return BaseResult.ofFail("接口不存在");
        }
        return BaseResult.ofSuccess(mailAiContextService.context(req));
    }
}
