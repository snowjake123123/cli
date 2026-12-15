package com.huake.erp.crm.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmUserCustomerThreshold;
import com.huake.erp.crm.service.CrmUserCustomerThresholdService;
import com.huake.erp.crm.vo.req.CrmThresholdBatchVo;
import com.huake.erp.crm.vo.req.CrmThresholdSelVo;
import com.huake.erp.crm.vo.resp.CrmUserCustomerThresholdEditVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 用户库容(CrmUserCustomerThreshold)表控制层
 *
 * @author kimi
 * @since 2023-10-27
 */
@RestController
@Api(tags = "全部客户-用户库容管理")
@RequestMapping(ApiUrlConstant.CRM + "crmUserCustomerThreshold")
public class CrmUserCustomerThresholdController {
    /**
     * 服务对象
     */
    @Resource
    private CrmUserCustomerThresholdService crmUserCustomerThresholdService;

    /**
     * “我及下属”筛选tab接口开发
     *
     * @return 是否成功
     */
    @GetMapping("subordinates")
    @ApiOperation(value = "“我及下属”筛选tab接口开发", notes = "batchVo")
    public BaseResult<List<SysUserListVo>> getSubordinates() {
        return crmUserCustomerThresholdService.getSubordinates();
    }

    /**
     * 批量库容设置
     *
     * @param batchVo 用户批量库容
     * @return 是否成功
     */
    @PostMapping("setThresholdBatch")
    @ApiOperation(value = "批量库容设置", notes = "batchVo")
    public BaseResult<Object> setThresholdBatch(@RequestBody @Valid
                                                CrmThresholdBatchVo batchVo) {
        return crmUserCustomerThresholdService.setThresholdBatch(batchVo);
    }

    /**
     * 保存库容设置
     *
     * @param thresholds 用户批量库容
     * @return 是否成功
     */

    @PostMapping("saveUserThreshold")
    @ApiOperation(value = "保存库容设置", notes = "thresholds")
    public BaseResult<Object> saveUserThreshold(@NotEmpty(message = "保存库容请求参数不可为空")
                                                @Valid
                                                @RequestBody List<CrmUserCustomerThreshold> thresholds) {
        return crmUserCustomerThresholdService.saveUserThreshold(thresholds);
    }

    /**
     * 判断用户是否可以进入编辑库容页面
     *
     * @return 返回结果
     */
    @ApiOperation(value = "判断用户是否可以进入编辑库容页面", notes = "capacityReqVo")
    @GetMapping("is/edit")
    public BaseResult<CrmUserCustomerThresholdEditVo> isEdit() {
        return crmUserCustomerThresholdService.isEdit();
    }

    /**
     * 用户库容列表
     *
     * @param thresholdSelVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "用户库容列表", notes = "capacityReqVo")
    public BaseResult<List<CrmUserCustomerThreshold>> selectThresholdList(@Valid @RequestBody CrmThresholdSelVo thresholdSelVo) {
        thresholdSelVo.setTenantId(SecurityUtil.getUser().getTenantId());
        thresholdSelVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(crmUserCustomerThresholdService.selectThresholdList(thresholdSelVo));

    }
}

