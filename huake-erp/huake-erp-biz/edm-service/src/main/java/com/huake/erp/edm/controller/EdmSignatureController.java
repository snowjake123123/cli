package com.huake.erp.edm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.service.EdmSignatureService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmSignature;
import com.huake.erp.model.edm.vo.EdmSignaturePageVo;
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

@RestController
@RequestMapping(ApiUrlConstant.EDM_MAIL + "/edmSignature")
@Api(tags = "签名管理")
public class EdmSignatureController {
    @Resource
    private EdmSignatureService edmSignatureService;

    @PostMapping("insert")
    @ApiOperation("添加签名")
    @SysLog(value = "添加签名", logType = LogEnumType.INSERT)
    public BaseResult<EdmSignature> insert(@RequestBody @Validated EdmSignature edmSignature) {
        return edmSignatureService.insert(edmSignature);
    }

    @GetMapping("/{id}")
    @ApiOperation("获取签名详情")
    public BaseResult<EdmSignature> getById(@PathVariable Long id) {
        return edmSignatureService.getEdmSignatureById(id);
    }

    @PostMapping("update")
    @ApiOperation("更新签名")
    @SysLog(value = "更新签名", logType = LogEnumType.UPDATE)
    public BaseResult<EdmSignature> update(@RequestBody @Validated EdmSignature edmSignature) {
        return edmSignatureService.updateEdmSignatureById(edmSignature);
    }

    @PostMapping("delete")
    @ApiOperation("删除签名")
    @SysLog(value = "删除签名", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return edmSignatureService.deleteByIds(ids);
    }

    @PostMapping("page")
    @ApiOperation("分页获取签名列表")
    public BaseResult<Page<EdmSignature>> page(@RequestBody EdmSignaturePageVo edmSignaturePageVo) {
        Page<EdmSignature> page = edmSignatureService.getPage(edmSignaturePageVo);
        return BaseResult.ofSuccess(page);
    }

    @PostMapping("list")
    @ApiOperation("获取签名列表")
    public BaseResult<List<EdmSignature>> list() {
        return BaseResult.ofSuccess(edmSignatureService.listByUserId());
    }
}


