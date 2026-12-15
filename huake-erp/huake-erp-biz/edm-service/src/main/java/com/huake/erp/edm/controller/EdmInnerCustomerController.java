package com.huake.erp.edm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.vo.req.EdmInnerCustomerAdvancePageVo;
import com.huake.erp.crm.vo.resp.CrmBanCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.edm.service.EdmInnerCustomerService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmInnerCustomer;
import com.huake.erp.model.edm.vo.EdmInnerCustomerGroupVo;
import com.huake.erp.model.edm.vo.EdmInnerCustomerPageVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping(ApiUrlConstant.EDM_MAIL + "/edmInnerCustomer")
@Api(tags = "内部客户管理")
public class EdmInnerCustomerController {
    @Resource
    private EdmInnerCustomerService edmInnerCustomerService;

    @PostMapping("insert")
    @ApiOperation(value = "添加内部客户", hidden = true)
    public BaseResult<EdmInnerCustomer> insert(@RequestBody EdmInnerCustomer edmInnerCustomer) {
        return edmInnerCustomerService.insert(edmInnerCustomer);
    }

    @GetMapping("/{id}")
    @ApiOperation("获取内部客群详情")
    public BaseResult<EdmInnerCustomer> getById(@PathVariable Long id) {
        return edmInnerCustomerService.getEdmInnerCustomerById(id);
    }

    @PostMapping("update")
    @ApiOperation(value = "更新内部客户", hidden = true)
    public BaseResult<EdmInnerCustomer> update(@RequestBody EdmInnerCustomer edmInnerCustomer) {
        return edmInnerCustomerService.updateEdmInnerCustomerById(edmInnerCustomer);
    }

    @PostMapping("delete")
    @ApiOperation("删除内部客户")
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return edmInnerCustomerService.deleteByIds(ids);
    }

    @PostMapping("page")
    @ApiOperation("分页获取内部客户列表")
    public BaseResult<Page<CrmCustomerListVo>> page(@RequestBody EdmInnerCustomerAdvancePageVo edmInnerCustomerAdvancePageVo) {
        return BaseResult.ofSuccess(edmInnerCustomerService.innerCustomerPage(edmInnerCustomerAdvancePageVo));
    }

    @PostMapping("updatePage")
    @ApiOperation("重新添加获取内部客户列表")
    public BaseResult<Page<CrmCustomerListVo>> updatePage(@RequestBody EdmInnerCustomerAdvancePageVo edmInnerCustomerAdvancePageVo) {
        return BaseResult.ofSuccess(edmInnerCustomerService.updatePage(edmInnerCustomerAdvancePageVo));
    }

    @PostMapping("pageByGroupId")
    @ApiOperation("通过客群id获取内部客户列表")
    public BaseResult<Page<EdmInnerCustomer>> pageByGroupId(@RequestBody EdmInnerCustomerPageVo edmInnerCustomerPageVo) {
        return BaseResult.ofSuccess(edmInnerCustomerService.pageByGroupId(edmInnerCustomerPageVo));
    }

    @PostMapping("insertInnerCustomerGroup")
    @ApiOperation("添加内部客户群组")
    @SysLog(value = "添加内部客户群组", logType = LogEnumType.INSERT)
    public BaseResult insertInnerCustomerGroup(@RequestBody EdmInnerCustomerGroupVo edmInnerCustomerGroupVo) {
        return edmInnerCustomerService.insertInnerCustomerGroup(edmInnerCustomerGroupVo);
    }

    @PostMapping("updateInnerCustomerGroup")
    @ApiOperation("修改内部客户群组")
    @SysLog(value = "修改内部客户群组", logType = LogEnumType.UPDATE)
    public BaseResult updateInnerCustomerGroup(@RequestBody EdmInnerCustomerGroupVo edmInnerCustomerGroupVo) {
        return edmInnerCustomerService.updateInnerCustomerGroup(edmInnerCustomerGroupVo);
    }

    @PostMapping("getBanCustomers")
    @ApiOperation("获取屏蔽客户")
    public BaseResult<Page<CrmBanCustomerListVo>> getBanCustomers(@RequestBody EdmInnerCustomerAdvancePageVo edmInnerCustomerAdvancePageVo) {
        return BaseResult.ofSuccess(edmInnerCustomerService.getBanCustomers(edmInnerCustomerAdvancePageVo));
    }
}
