package com.huake.erp.business.controller;

import com.huake.erp.business.entity.SaleQuotaEmp;
import com.huake.erp.business.service.SaleQuotaEmpService;
import com.huake.erp.business.vo.resp.SaleQuotaEmpPageRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

@Api(tags = "员工目标接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "quota/emp")
public class SaleQuotaEmpController {

    @Resource
    private SaleQuotaEmpService saleQuotaEmpService;

    @ApiOperation("新增员工目标")
    @SysLog(logType = LogEnumType.INSERT, expression = "新增员工目标")
    @PostMapping("/save")
    public BaseResult<Boolean> save(@RequestBody SaleQuotaEmp entity) {
        // 设置创建人、组织ID等基础信息
        entity.setCreateBy(SecurityUtil.getUser().getUserId());
        entity.setCreateTime(new Date());
        entity.setOrgId(SecurityUtil.getUser().getOrgId());
        entity.setTenantId(SecurityUtil.getUser().getTenantId());
        entity.setDeleteFlag(0);
        return BaseResult.ofSuccess(saleQuotaEmpService.save(entity));
    }

    @ApiOperation("修改员工目标")
    @SysLog(logType = LogEnumType.UPDATE, expression = "修改员工目标")
    @PostMapping("/update")
    public BaseResult<Boolean> update(@RequestBody SaleQuotaEmp entity) {
        entity.setUpdateBy(SecurityUtil.getUser().getUserId());
        entity.setUpdateTime(new Date());
        return BaseResult.ofSuccess(saleQuotaEmpService.updateEmpById(entity));
    }

    @ApiOperation("批量修改员工目标")
    @SysLog(logType = LogEnumType.UPDATE, expression = "批量修改员工目标")
    @PostMapping("/batch/update")
    public BaseResult<Boolean> batchUpdate(@RequestBody List<SaleQuotaEmp> saleQuotaEmps) {
        saleQuotaEmpService.batchUpdateQuotaByUserId(saleQuotaEmps);
        return BaseResult.ofSuccess();
    }

    @ApiOperation("删除员工目标")
    @SysLog(logType = LogEnumType.DEL, expression = "删除员工目标")
    @PostMapping("/delete")
    public BaseResult<Boolean> delete(@RequestBody List<Long> ids) {
        return BaseResult.ofSuccess(saleQuotaEmpService.removeByIds(ids));
    }

    @ApiOperation("查询单个员工目标")
    @GetMapping("/{id}")
    public BaseResult<SaleQuotaEmpPageRespVo> getById(@PathVariable Long id) {
        // 调用新的 service 方法
        return BaseResult.ofSuccess(saleQuotaEmpService.getByIdResp(id));
    }

    @ApiOperation("检查员工目标是否已存在")
    @GetMapping("/check")
    public BaseResult<Boolean> checkExists(@RequestParam Long userId,
                                           @RequestParam Integer year,
                                           @RequestParam(required = false) Integer month,
                                           @RequestParam Integer type) {
        return BaseResult.ofSuccess(saleQuotaEmpService.checkExists(userId, year, month, type));
    }

    @ApiOperation("根据员工ID、年份、月份查询目标数据")
    @GetMapping("/getByUser")
    public BaseResult<List<SaleQuotaEmpPageRespVo>> getByUserIdAndYearMonth(@RequestParam Long userId,
                                                                            @RequestParam(required = false) Long deptId,
                                                                            @RequestParam Integer year,
                                                                            @RequestParam(required = false) Integer month) {
        // 调用修改后的 service 方法，返回 List<SaleQuotaEmpPageRespVo>
        return BaseResult.ofSuccess(saleQuotaEmpService.getByUserIdAndYearMonth(userId, deptId, year, month));
    }

    @ApiOperation("获取业绩目标调整限制系统参数")
    @GetMapping("/getLimitParam")
    public BaseResult<List<SysParamSetting>> getLimitParam() {
        return BaseResult.ofSuccess(saleQuotaEmpService.getLimitParam());
    }
}
