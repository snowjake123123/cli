package com.huake.erp.crm.controller.app;

import com.huake.erp.crm.service.app.CrmCustomerBaseFunnelAppService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysDictData;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 动态数据权限 漏斗数据筛选
 *
 * @author heyangyang
 * @since 2023-12-21
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM_APP)
@Api(tags = "移动端动态数据权限漏斗数据筛选")
public class CrmCustomerBaseFunnelAppController {

    @Resource
    private CrmCustomerBaseFunnelAppService crmCustomerBaseFunnelAppService;

    /**
     * 获取我的客户
     *
     * @return 我的客户
     */
    @ApiOperation("我的客户")
    @GetMapping("/my/customer")
    public BaseResult<Integer> myCustomer() {
        return crmCustomerBaseFunnelAppService.myCustomer();
    }

    /**
     * 获取公海池客户来源
     *
     * @return 公海池客户来源
     */
    @GetMapping("/open/pool/customer/source")
    @ApiOperation("公海池客户来源")
    public BaseResult<List<SysAuxiliaryPageVo>> openPoolCustomerSource() {
        return crmCustomerBaseFunnelAppService.openPoolCustomerSource();
    }

    /**
     * 获取公海池客户部门
     *
     * @return 获取公海池客户部门
     */
    @GetMapping("/open/pool/customer/department")
    @ApiOperation("公海池客户部门")
    public BaseResult<List<SysDept>> customerDepartment() {
        return crmCustomerBaseFunnelAppService.openPoolCustomerDepartment();
    }

    /**
     * 获取公海池客户成交状态
     *
     * @return 客户成交状态
     */
    @GetMapping("/open/pool/deal/status")
    @ApiOperation("公海池客户成交状态")
    public BaseResult<List<SysDictData>> dealStatus() {
        return crmCustomerBaseFunnelAppService.openPoolDealStatus();
    }

    /**
     * 获取公海池客户跟进状态
     *
     * @return 客户类型
     */
    @GetMapping("/open/pool/trace/status")
    @ApiOperation("公海池客户跟进状态")
    public BaseResult<List<String>> traceStatus() {
        return crmCustomerBaseFunnelAppService.openPoolTraceStatus();
    }

    /**
     * 获取公海池客户业务类型
     */
    @GetMapping("/open/pool/business/type")
    @ApiOperation("公海池客户业务类型")
    public BaseResult<List<SysBaseDataPageVo>> businessType() {
        return crmCustomerBaseFunnelAppService.openPoolBusinessType();
    }

}
