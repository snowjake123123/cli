package com.huake.erp.system.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import com.huake.erp.system.vo.resp.OrgBaseCurrencyCandidateVo;
import com.huake.erp.system.vo.resp.OrgBaseCurrencyStateVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 组织本位币设置控制层（GGXM-2285）。
 * 保留原有读取端点；本位币修改通过独立的切换计划接口受理。
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "org/baseCurrency")
@Api(tags = "组织本位币设置")
public class OrgBaseCurrencyController {

    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;

    /**
     * 查询当前组织本位币配置状态。
     *
     * @return 当前本位币 + 中文名 + 切换执行窗口冻结状态
     */
    @GetMapping("state")
    @ApiOperation(value = "查询当前组织本位币配置状态")
    public BaseResult<OrgBaseCurrencyStateVo> getState() {
        return BaseResult.ofSuccess(orgBaseCurrencyService.getBaseCurrencyWithLockState());
    }

    /**
     * 查询本位币候选币别（启用 + 汇率可用，含当前本位币）。
     *
     * @return 候选币别列表
     */
    @GetMapping("candidates")
    @ApiOperation(value = "查询本位币候选币别")
    public BaseResult<List<OrgBaseCurrencyCandidateVo>> listCandidates() {
        return BaseResult.ofSuccess(orgBaseCurrencyService.listCandidateCurrencies());
    }
}
