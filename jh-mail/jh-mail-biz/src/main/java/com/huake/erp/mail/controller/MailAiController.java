package com.huake.erp.mail.controller;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.mail.ai.MailAiService;
import com.huake.erp.mail.ai.client.JhAiException;
import com.huake.erp.mail.ai.vo.MailAiEstimateReqVo;
import com.huake.erp.mail.ai.vo.MailAiEstimateRespVo;
import com.huake.erp.mail.ai.vo.MailAiPreferenceVo;
import com.huake.erp.mail.ai.vo.MailAiStreamReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 写信页 AI 助手（REQ-0007）。前端经网关 /api/mail/ai/** 访问；模型调用由本服务经 Nacos 转给 jh-ai。
 *
 * @author ai
 * @since 2026-11-15
 */
@RestController
@Api(tags = "邮件 AI 助手")
@RequestMapping(ApiUrlConstant.MAIL + "ai")
public class MailAiController {

    @Resource
    private MailAiService mailAiService;

    /**
     * 查询面板偏好
     *
     * @return 偏好
     */
    @GetMapping("/preference")
    @ApiOperation("查询面板偏好")
    public BaseResult<MailAiPreferenceVo> getPreference() {
        return BaseResult.ofSuccess(mailAiService.getPreference());
    }

    /**
     * 保存面板偏好
     *
     * @param reqVo 偏好
     * @return 成功
     */
    @PutMapping("/preference")
    @ApiOperation("保存面板偏好")
    public BaseResult<Void> savePreference(@RequestBody MailAiPreferenceVo reqVo) {
        mailAiService.savePreference(reqVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 当前用户可用的能力，前端据此置灰未开放的页签
     *
     * @return 能力编码
     */
    @GetMapping("/abilities")
    @ApiOperation("可用能力")
    public BaseResult<List<String>> abilities() {
        return BaseResult.ofSuccess(mailAiService.enabledAbilities());
    }

    /**
     * 剩余积分与预计消耗
     *
     * @param reqVo 能力、参考封数、正文长度
     * @return 剩余与预计
     */
    @PostMapping("/estimate")
    @ApiOperation("剩余积分与预计消耗")
    public BaseResult<MailAiEstimateRespVo> estimate(@Validated @RequestBody MailAiEstimateReqVo reqVo) {
        return BaseResult.ofSuccess(mailAiService.estimate(reqVo));
    }

    /**
     * 智能建议的依据档案与往来封数
     *
     * @param address 第一个收件人
     * @return { mode: archive | own | none, options, mailCount }
     */
    @GetMapping("/suggest/basis")
    @ApiOperation("智能建议依据")
    public BaseResult<JSONObject> suggestBasis(@RequestParam("address") String address) {
        return BaseResult.ofSuccess(mailAiService.suggestBasis(address));
    }

    /**
     * 润色、翻译、智能建议（流式）：think、delta、done、error 事件
     *
     * @param ability  能力：polish、translate、suggest
     * @param reqVo    请求 ID、正文、目标语言；智能建议另带地址、依据、参考封数、被回复邮件
     * @param response HTTP 响应（关闭代理缓冲，确保 SSE 逐块输出）
     * @return SSE
     */
    @PostMapping(value = "/{ability}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ApiOperation("润色、翻译、智能建议（流式）")
    public SseEmitter stream(@PathVariable String ability, @RequestBody MailAiStreamReqVo reqVo,
                             HttpServletResponse response) {
        response.setHeader("X-Accel-Buffering", "no");
        return mailAiService.stream(ability, reqVo);
    }

    /**
     * 停止生成
     *
     * @param requestId 请求 ID
     * @return 是否停止了进行中的生成
     */
    @PostMapping("/requests/{requestId}/cancel")
    @ApiOperation("停止生成")
    public BaseResult<Boolean> cancel(@PathVariable String requestId) {
        return BaseResult.ofSuccess(mailAiService.cancel(requestId));
    }

    /**
     * 调 jh-ai 失败：返回 jh-ai 的业务码与提示（只作用于本控制器）
     *
     * @param e 异常
     * @return 失败结果
     */
    @ExceptionHandler(JhAiException.class)
    public BaseResult<Void> handleJhAi(JhAiException e) {
        return BaseResult.ofFail(e.getCode(), e.getMessage());
    }
}
