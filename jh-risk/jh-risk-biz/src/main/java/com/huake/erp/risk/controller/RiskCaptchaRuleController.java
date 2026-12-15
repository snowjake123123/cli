package com.huake.erp.risk.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.risk.model.msg.RiskErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.risk.model.entity.RiskCaptchaRule;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskCaptchaRuleReqVo;
import com.huake.erp.risk.model.vo.req.RiskCaptchaRuleSaveVo;
import com.huake.erp.risk.model.vo.req.RiskCheckRequestVo;
import com.huake.erp.risk.model.vo.resp.RiskCaptchaRuleRespVo;
import com.huake.erp.risk.service.RiskCaptchaRuleService;
import com.huake.erp.risk.service.RiskCheckService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 风控-人机交互验证规则控制层
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "risk/captcha")
@Api(tags = "数据泄露风控-人机交互验证规则")
public class RiskCaptchaRuleController {

    @Resource
    private RiskCaptchaRuleService riskCaptchaRuleService;

    @Resource
    private RiskCheckService riskCheckService;

    @PostMapping("page")
    @ApiOperation(value = "分页查询验证规则", notes = "pageNum|pageSize|keyword|enabled|moduleIds")
    public BaseResult<Page<RiskCaptchaRuleRespVo>> page(@RequestBody RiskCaptchaRuleReqVo reqVo) {
        return riskCaptchaRuleService.pageRule(reqVo);
    }

    @PostMapping("save")
    @ApiOperation(value = "保存验证规则", notes = "新增或修改；按 moduleId 唯一")
    public BaseResult<Integer> save(@Valid @RequestBody RiskCaptchaRuleSaveVo saveVo) {
        return riskCaptchaRuleService.saveRule(saveVo);
    }

    @PostMapping("delete")
    @ApiOperation(value = "批量删除验证规则", notes = "idList")
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return riskCaptchaRuleService.delete(idList);
    }

    @PostMapping("enableOrDisable")
    @ApiOperation(value = "启用/停用验证规则", notes = "idList|status")
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return riskCaptchaRuleService.enableOrDisable(reqVo);
    }

    /**
     * 生成图片验证码：返回 base64 图片，前端展示后用户输入图中字符
     *
     * @param moduleId 受控模块ID
     * @return 图片验证码（data:image 前缀的 base64 字符串 + 有效期秒数）
     */
    @GetMapping("image")
    @ApiOperation(value = "生成图片验证码", notes = "moduleId")
    public BaseResult<Map<String, Object>> image(@RequestParam("moduleId") Long moduleId) {
        return BaseResult.ofSuccess(riskCaptchaRuleService.generateImage(moduleId));
    }

    /**
     * 人机交互验证通过后回调（前端验证弹窗关闭后调用）
     * <p>清零该用户在该模块下的挑战计数；查当天 PENDING_CHALLENGE event 置为 CHALLENGE_PASSED。
     * 滑块感应证（answer 非空即可）；图片验证答案需与后端生成并存储的验证码一致。</p>
     */
    @PostMapping("verify")
    @ApiOperation(value = "验证通过回调", notes = "moduleId|answer")
    public BaseResult<Boolean> verify(@RequestBody RiskCheckRequestVo req) {
        if (Objects.isNull(req) || Objects.isNull(req.getModuleId()) || StrUtil.isBlank(req.getAnswer())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_CAPTCHA_MODULE_INVALID);
        }
        Long moduleId = req.getModuleId();
        // 图片验证码方式：answer 需匹配该模块配置下后端生成并存储在 Redis 的验证码
        RiskCaptchaRule rule = riskCaptchaRuleService.getEnabledRuleByModule(moduleId);
        if (Objects.nonNull(rule) && RiskEnums.ChallengeType.IMAGE.getValue().equals(rule.getChallengeType())
                && !riskCaptchaRuleService.verifyImageCode(moduleId, req.getAnswer())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_CAPTCHA_CODE_ERROR);
        }
        // 切换账号场景：验证针对的也是风控归属用户（原始账号），与触发验证时一致
        riskCheckService.verifyChallenge(SecurityUtil.getOriginSimpleUser(), moduleId);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

}