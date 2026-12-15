package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmBillingInfo;
import com.huake.erp.crm.service.CrmBillingInfoService;
import com.huake.erp.crm.vo.req.CrmBillingInfoAddVo;
import com.huake.erp.crm.vo.req.CrmBillingInfoEditVo;
import com.huake.erp.crm.vo.req.CrmBillingInfoReqVo;
import com.huake.erp.crm.vo.resp.CrmBillingInfoPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 客户开票信息控制层
 *
 * @author yuan-y
 * @since 2022-11-28
 */
@Api(tags = "客户开票信息管理")
@RestController
@RequestMapping(ApiUrlConstant.CRM + "billing/info")
public class CrmBillingInfoController {

    @Resource
    private CrmBillingInfoService crmBillingInfoService;


    /**
     * 新增客户开票信息
     *
     * @param crmBillingInfoAddVo 新增参数对象
     * @return 是否成功
     */
    @ApiOperation("新增客户开票信息")
    @PostMapping("/insert")
    @SysLog(value = "新增客户开票信息", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody CrmBillingInfoAddVo crmBillingInfoAddVo) {
        return crmBillingInfoService.save(crmBillingInfoAddVo);
    }

    /**
     * 批量删除客户开票信息
     *
     * @param idList 开票信息id集合
     * @return 是否成功
     */
    @ApiOperation("批量删除客户开票信息")
    @PostMapping("/delete")
    @SysLog(value = "批量删除客户开票信息", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return crmBillingInfoService.remove(idList);
    }

    /**
     * 批量根据客户id删除客户开票信息
     *
     * @param customerIds 客户ids
     * @return 是否成功
     */
    @ApiOperation("批量根据客户id删除客户开票信息")
    @PostMapping("/drop")
    @SysLog(value = "批量根据客户id删除客户开票信息", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteByCustomerId(@RequestBody List<Long> customerIds) {
        return crmBillingInfoService.deleteByCustomerId(customerIds);
    }

    /**
     * 修改客户开票信息
     *
     * @param id                   开票信息id
     * @param crmBillingInfoEditVo 修改参数对象
     * @return 修改后的开票信息
     */
    @ApiOperation("修改客户开票信息")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改客户开票信息", logType = LogEnumType.UPDATE)
    public BaseResult<CrmBillingInfo> update(@PathVariable("id") String id,
                                             @RequestBody CrmBillingInfoEditVo crmBillingInfoEditVo) {
        return crmBillingInfoService.update(id, crmBillingInfoEditVo);
    }

    /**
     * 根据条件分页查询客户开票信息
     *
     * @param crmBillingInfoReqVo 查询参数对象
     * @return 客户开票信息列表
     */
    @ApiOperation("根据条件分页查询客户开票信息")
    @PostMapping("/list")
    public BaseResult<Page<CrmBillingInfoPageVo>> findList(@RequestBody CrmBillingInfoReqVo crmBillingInfoReqVo) {
        return crmBillingInfoService.findList(crmBillingInfoReqVo);
    }

    /**
     * 根据条件查询全部客户开票信息
     *
     * @param crmBillingInfoReqVo 查询条件对象
     * @return 客户开票信息列表
     */
    @ApiOperation("根据条件查询全部客户开票信息")
    @PostMapping("/findAll")
    public BaseResult<List<CrmBillingInfoPageVo>> findAll(@RequestBody CrmBillingInfoReqVo crmBillingInfoReqVo) {
        return crmBillingInfoService.findAll(crmBillingInfoReqVo);
    }

    /**
     * 根据id查询客户开票信息
     *
     * @param id 客户开票信息id
     * @return 客户开票信息
     */
    @ApiOperation("根据id查询客户开票信息")
    @GetMapping("/get/{id}")
    public BaseResult<CrmBillingInfoPageVo> findById(@PathVariable("id") Long id) {
        return crmBillingInfoService.getById(id);
    }

    /**
     * 批量操作客户开票信息启用或禁用
     *
     * @return 操作是否成功
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "批量操作开票信息启用或禁用")
    @SysLog(value = "批量操作开票信息启用或禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Object> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return crmBillingInfoService.enableOrDisable(reqVo);
    }

    /**
     * 获取默认的开票信息 如果没有默认的按照时间倒序选择最新的
     *
     * @return 返回开票信息
     */
    @GetMapping("default/{customerId}")
    @ApiOperation(value = "获取默认的开票信息")
    public BaseResult<CrmBillingInfoPageVo> getDefaultBillingInfoByCustomer(
            @PathVariable("customerId") Long customerId) {
        return crmBillingInfoService.getDefaultBillingInfoByCustomer(customerId);
    }

}
