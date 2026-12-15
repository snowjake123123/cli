package com.huake.erp.mail.controller.agent;

import com.huake.erp.common.config.agent.AgentAudit;
import com.huake.erp.common.config.agent.AgentPermission;
import com.huake.erp.common.config.agent.AgentRiskMeter;
import com.huake.erp.common.config.agent.AgentWriteExecutor;
import com.huake.erp.mail.agent.AgentMailService;
import com.huake.erp.mail.vo.agent.AgentMailAccountRespVo;
import com.huake.erp.mail.vo.agent.AgentMailDetailReqVo;
import com.huake.erp.mail.vo.agent.AgentMailDetailRespVo;
import com.huake.erp.mail.vo.agent.AgentMailDraftReqVo;
import com.huake.erp.mail.vo.agent.AgentMailListRespVo;
import com.huake.erp.mail.vo.agent.AgentMailPageReqVo;
import com.huake.erp.mail.vo.agent.AgentMailSearchReqVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import javax.annotation.Resource;

/**
 * AI Agent 邮件接口（仅 API 令牌访问，网关 /api/agent/mail/**）
 *
 * <p>只读与保存草稿；不提供任何发送、定时、群发、转发接口。邮箱账号归属在服务内校验。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@RestController
@RequestMapping("agent/mail")
@Api(tags = "AI Agent-邮件")
public class AgentMailController {

    @Resource
    private AgentMailService mailService;

    @Resource
    private AgentWriteExecutor writeExecutor;

    /**
     * 我的邮箱账号
     *
     * @return 账号
     */
    @PostMapping("accounts")
    @ApiOperation("我的邮箱账号")
    @AgentAudit(action = "mail.accounts", targetType = "MAIL")
    @AgentPermission(anyOf = {"mail:account:overview"})
    public BaseResult<List<AgentMailAccountRespVo>> accounts() {
        return BaseResult.ofSuccess(mailService.accounts());
    }

    /**
     * 邮件列表
     *
     * @param reqVo 条件
     * @return 分页
     */
    @PostMapping("page")
    @ApiOperation("邮件列表")
    @AgentAudit(action = "mail.page", targetType = "MAIL")
    @AgentRiskMeter(value = AgentRiskMeter.Metric.LIST, archiveType = "mail", listIdField = "mailId")
    @AgentPermission(anyOf = {"mail:account:overview"})
    public BaseResult<AgentPageRespVo<AgentMailListRespVo>> page(@Validated @RequestBody AgentMailPageReqVo reqVo) {
        return mailService.page(reqVo);
    }

    /**
     * 邮件检索
     *
     * @param reqVo 条件
     * @return 分页
     */
    @PostMapping("search")
    @ApiOperation("邮件检索")
    @AgentAudit(action = "mail.search", targetType = "MAIL")
    @AgentRiskMeter(value = AgentRiskMeter.Metric.LIST, archiveType = "mail", listIdField = "mailId")
    @AgentPermission(anyOf = {"mail:account:overview"})
    public BaseResult<AgentPageRespVo<AgentMailListRespVo>> search(@RequestBody AgentMailSearchReqVo reqVo) {
        return mailService.search(reqVo);
    }

    /**
     * 邮件详情
     *
     * @param reqVo 邮件 ID
     * @return 详情
     */
    @PostMapping("detail")
    @ApiOperation("邮件详情")
    @AgentAudit(action = "mail.detail", targetType = "MAIL")
    @AgentRiskMeter(value = AgentRiskMeter.Metric.DETAIL, archiveType = "mail", idField = "mailId")
    @AgentPermission(anyOf = {"mail:account:overview"})
    public BaseResult<AgentMailDetailRespVo> detail(@Validated @RequestBody AgentMailDetailReqVo reqVo) {
        return mailService.detail(reqVo);
    }

    /**
     * 保存草稿（预览—确认，不发送）
     *
     * @param reqVo 入参
     * @return 预览或结果
     */
    @PostMapping("draft/create")
    @ApiOperation("保存邮件草稿")
    @AgentAudit(action = "mail.draft.create", targetType = "MAIL")
    @AgentPermission(anyOf = {"mail:account:overview"})
    public BaseResult<?> createDraft(@Validated @RequestBody AgentMailDraftReqVo reqVo) {
        return writeExecutor.execute("mail.draft.create", reqVo,
                () -> mailService.previewDraft(reqVo), () -> mailService.saveDraft(reqVo));
    }
}
