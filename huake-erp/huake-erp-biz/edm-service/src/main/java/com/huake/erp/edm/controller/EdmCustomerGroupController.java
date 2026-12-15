package com.huake.erp.edm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.service.EdmCustomerGroupService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmCustomerGroup;
import com.huake.erp.model.edm.vo.EdmCustomerGroupMergeVo;
import com.huake.erp.model.edm.vo.EdmCustomerGroupPageVo;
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
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping(ApiUrlConstant.EDM_MAIL + "/edmCustomerGroup")
@Api(tags = "客户群组管理")
public class EdmCustomerGroupController {
    @Resource
    private EdmCustomerGroupService edmCustomerGroupService;

    @PostMapping("insert")
    @ApiOperation("添加客户群组")
    @SysLog(value = "添加客户群组", logType = LogEnumType.INSERT)
    public BaseResult<EdmCustomerGroup> insert(@RequestBody @Validated EdmCustomerGroup edmCustomerGroupVo) {
        return edmCustomerGroupService.insert(edmCustomerGroupVo);
    }

    @GetMapping("/{id}")
    @ApiOperation("获取客户群组详情")
    public BaseResult<EdmCustomerGroup> getById(@PathVariable Long id) {
        return edmCustomerGroupService.getEdmCustomerGroupById(id);
    }

    @PostMapping("update")
    @ApiOperation("更新客户群组")
    @SysLog(value = "更新客户群组", logType = LogEnumType.UPDATE)
    public BaseResult<EdmCustomerGroup> update(@RequestBody @Validated EdmCustomerGroup edmCustomerGroup) {
        return edmCustomerGroupService.updateEdmCustomerGroupById(edmCustomerGroup);
    }

    @PostMapping("delete")
    @ApiOperation("删除客户群组")
    @SysLog(value = "删除客户群组", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return edmCustomerGroupService.deleteByIds(ids);
    }

    @PostMapping("page")
    @ApiOperation("分页获取客户群组列表")
    public BaseResult<Page<EdmCustomerGroup>> page(@RequestBody EdmCustomerGroupPageVo edmCustomerGroupPageVo) {
        return BaseResult.ofSuccess(edmCustomerGroupService.getPage(edmCustomerGroupPageVo));
    }

    @PostMapping("getCustomerMailByGroupIds")
    @ApiOperation("通过客群ID获取客户邮箱")
    public BaseResult<Set<String>> getCustomerMailByGroupId(@RequestBody List<Long> groupIds) {
        return BaseResult.ofSuccess(edmCustomerGroupService.getCustomerMailByGroupIds(groupIds));
    }

    @PostMapping("merge")
    @ApiOperation("群组合并")
    @SysLog(value = "合并客户", logType = LogEnumType.UPDATE)
    public BaseResult<EdmCustomerGroup> merge(@RequestBody @Validated EdmCustomerGroupMergeVo groupMergeVo) {
        return BaseResult.ofSuccess(edmCustomerGroupService.merge(groupMergeVo));
    }
}


