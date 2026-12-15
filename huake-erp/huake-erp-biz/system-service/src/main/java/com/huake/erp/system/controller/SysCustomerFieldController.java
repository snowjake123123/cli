package com.huake.erp.system.controller;


import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysOrgCustomField;
import com.huake.erp.model.system.vo.resp.SysCustomFieldModuleVo;
import com.huake.erp.system.service.SysOrgCustomFieldService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 自定义字段 管理
 *
 * @author wangkai
 * @since 2023-06-28
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "custom_field")
@Api(tags = "自定义字段 管理")
public class SysCustomerFieldController {
    @Resource
    private SysOrgCustomFieldService sysOrgCustomFieldService;


    @PostMapping("{billId}")
    @ApiOperation(value = "自定义字段-查询")
    public BaseResult<List<SysCustomFieldModuleVo>> listField(@PathVariable("billId") Long billId) {
        return BaseResult.ofSuccess(sysOrgCustomFieldService.listFields(billId));
    }

    @PostMapping("save")
    @ApiOperation(value = "自定义字段-保存")
    @SysLog(value = "自定义字段-保存", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> saveField(@RequestBody SysOrgCustomField field) {
        return BaseResult.ofSuccess(sysOrgCustomFieldService.saveField(field));
    }

    @PostMapping("delete/{id}")
    @ApiOperation(value = "自定义字段-删除")
    @SysLog(value = "自定义字段-删除", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteField(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(sysOrgCustomFieldService.deleteField(id));
    }
}

