package com.huake.erp.crm.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmUserCustomerExceptionSettingService;
import com.huake.erp.crm.vo.req.CrmExceptionSettingReqVo;
import com.huake.erp.crm.vo.req.CrmThresholdSelVo;
import com.huake.erp.crm.vo.resp.CrmUserCustomerExceptionSettingVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-06-26
 */

@RestController
@Api(tags = "全部客户-例外设置")
@RequestMapping(ApiUrlConstant.CRM + "customer/exceptionSetting")
public class CrmUserCustomerExceptionSettingController {

    @Resource
    private CrmUserCustomerExceptionSettingService exceptionSettingService;

    /**
     * 用户例外设置列表
     *
     * @param thresholdSelVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "用户例外设置列表", notes = "capacityReqVo")
    public BaseResult<List<CrmUserCustomerExceptionSettingVo>> selectExceptionSettingList(@Valid @RequestBody CrmThresholdSelVo thresholdSelVo) {
        thresholdSelVo.setTenantId(SecurityUtil.getUser().getTenantId());
        thresholdSelVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(exceptionSettingService.selectExceptionSettingList(thresholdSelVo));

    }

    /**
     * 用户例外设置
     *
     * @param reqVo 客户例外设置请求参数实体类
     * @return 是否成功
     */
    @PostMapping("update")
    @ApiOperation(value = "批量修改例外设置", notes = "batchVo")
    public BaseResult<Object> updateSettings(@RequestBody @Valid CrmExceptionSettingReqVo reqVo) {
        return exceptionSettingService.updateSettings(reqVo);
    }
}
