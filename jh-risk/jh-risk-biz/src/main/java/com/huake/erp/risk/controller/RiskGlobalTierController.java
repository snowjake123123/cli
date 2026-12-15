package com.huake.erp.risk.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.entity.RiskGlobalTier;
import com.huake.erp.risk.model.vo.req.RiskGlobalTierSaveVo;
import com.huake.erp.risk.service.RiskGlobalTierService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 风控-全局梯次基线控制层
 * <p>组织内单例配置：一次性读取 / 整体保存</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "risk/tier")
@Api(tags = "数据泄露风控-全局梯次基线")
public class RiskGlobalTierController {

    @Resource
    private RiskGlobalTierService riskGlobalTierService;

    /**
     * 查询全局梯次配置（未配置时返回默认草稿）
     *
     * @return 梯次配置
     */
    @GetMapping("config")
    @ApiOperation(value = "查询全局梯次配置", notes = "未配置时返回默认草稿")
    public BaseResult<RiskGlobalTier> config() {
        return riskGlobalTierService.getConfig();
    }

    /**
     * 保存全局梯次配置（整体覆盖式保存）
     *
     * @param saveVo 梯次配置
     * @return 影响行数
     */
    @PostMapping("save")
    @ApiOperation(value = "保存全局梯次配置", notes = "notifyChannels|unlockPolicy|items")
    public BaseResult<Integer> save(@Valid @RequestBody RiskGlobalTierSaveVo saveVo) {
        return riskGlobalTierService.saveConfig(saveVo);
    }

}
