package com.huake.erp.crm.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.annotation.CrmOperationLog;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerBrowsingHistoryService;
import com.huake.erp.crm.service.app.CrmCustomerBaseAppService;
import com.huake.erp.crm.vo.req.CrmReleaseReqVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerNormalAppPageReqVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerUpdateAppVo;
import com.huake.erp.crm.vo.req.app.EmailFrequentContactsReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerVo;
import com.huake.erp.crm.vo.resp.app.CustomerDetailAppVo;
import com.huake.erp.crm.vo.resp.app.CustomerIncorporatePageRespVo;
import com.huake.erp.crm.vo.resp.app.CustomerNormalAppPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * app 客户获取数据
 *
 * @author heyangyang
 * @since 2024-01-23
 */

@RestController
@RequestMapping(ApiUrlConstant.CRM_APP)
@Api(tags = "移动端客户获取数据")
public class CrmCustomerAppController {

    @Resource
    private CrmCustomerBaseAppService crmCustomerBaseAppService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmCustomerBrowsingHistoryService crmCustomerBrowsingHistoryService;

    /**
     * 是否可以访问客户详情
     *
     * @param customerId 客户id
     * @return 是否可以访问客户详情
     */
    @ApiOperation("是否可以访问客户详情")
    @GetMapping("customer/browsing/access/{customerId}")
    @SysLog(value = "是否可以访问客户详情", logType = LogEnumType.UPDATE)
    public BaseResult<Object> access(@PathVariable("customerId") Long customerId) {
        return crmCustomerBrowsingHistoryService.access(customerId);
    }

    /**
     * 详情权限校验
     *
     * @param id 客户档案id
     * @return 是否成功
     */
    @ApiOperation("详情权限校验")
    @PostMapping("custom/base/auth/check/detail/{id}")
    public BaseResult<CrmCustomerVo> detailPermissionCheck(@PathVariable("id") Long id) {
        return crmCustomerBaseService.detailPermissionCheck(id, null, null);
    }

    /**
     * 客户归并
     *
     * @param reqVo 请求参数
     * @return 返回结果
     */
    @PostMapping("/incorporate/list")
    @ApiOperation("客户归并数据获取")
    public BaseResult<Page<CustomerIncorporatePageRespVo>> pageIncorporateCustomer(
            @RequestBody EmailFrequentContactsReqVo reqVo) {
        return crmCustomerBaseAppService.pageIncorporateCustomer(reqVo);
    }

    /**
     * 移动端单客户列表数据返回
     *
     * @param pageReqVo 请求参数
     * @return 返回结果
     */
    @PostMapping("/page")
    @ApiOperation("移动端单客户列表数据返回")
    public BaseResult<Page<CustomerNormalAppPageRespVo>> page(@RequestBody CrmCustomerNormalAppPageReqVo pageReqVo) {
        return crmCustomerBaseAppService.page(pageReqVo);
    }

    /**
     * 根据id获取客户信息
     *
     * @param id 客户id
     * @return 客户信息
     */
    @ApiOperation("根据客户id获取客户信息")
    @GetMapping({"/detail/{id}"})
    public BaseResult<CustomerDetailAppVo> getBaseById(@PathVariable("id") Long id) {
        return crmCustomerBaseAppService.getCustomerBaseById(id);
    }


    /**
     * 新增客户信息
     *
     * @param upsertVo 客户信息
     * @return 新增客户信息的个数
     */
    @ApiOperation("新增客户基础信息")
    @PostMapping("insert")
    @SysLog(value = "新增客户基础信息", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody @Validated CrmCustomerUpdateAppVo upsertVo) {
        return crmCustomerBaseAppService.insert(upsertVo);
    }


    /**
     * 修改客户信息
     *
     * @param updateAppVo 请求参数
     * @return 返回结果
     */
    @PostMapping("update")
    @ApiOperation("修改客户信息")
    public BaseResult<Object> updateCustomer(@Validated @RequestBody CrmCustomerUpdateAppVo updateAppVo) {
        return crmCustomerBaseAppService.updateCustomer(updateAppVo, updateAppVo.getCrmEditDataVo());
    }

    /**
     * 释放客户
     *
     * @param crmReleaseReqVo 客户释放对象
     * @return 更新的数量
     */
    @PostMapping({"release", "/follow/up/release", "/unsettled/release", "/closed/release",
            "/importance/release",
            "/team/release", "/team/follow/up/release", "/team/unsettled/release", "/team/closed/release",
            "/team/importance/release",
            "/whole/release", "/whole/follow/up/release", "/whole/unsettled/release", "/whole/closed/release",
            "/whole/importance/release",
            "/dynamic/release", "/dynamic/follow/up/release", "/dynamic/unsettled/release",
            "/dynamic/closed/release", "/dynamic/importance/release"})
    @ApiOperation("释放客户")
    @SysLog(value = "释放客户", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.RELEASE)
    public BaseResult<Integer> release(@Validated @RequestBody CrmReleaseReqVo crmReleaseReqVo) {
        return crmCustomerBaseAppService.release(crmReleaseReqVo.getCustomerIds(), crmReleaseReqVo);
    }

}
