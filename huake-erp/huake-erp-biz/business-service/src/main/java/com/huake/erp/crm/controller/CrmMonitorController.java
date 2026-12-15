package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmMonitorService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerHandoverVo;
import com.huake.erp.crm.vo.req.CrmCustomerModifyFieldVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 监管客户控制类
 *
 * @author heyangyang
 * @since 2024-05-21
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "custom/base")
@Api(tags = "监管客户管理")
public class CrmMonitorController {

    @Resource
    private CrmMonitorService crmMonitorService;

    /**
     * 监管客户列表
     *
     * @param pageSel 查询条件
     * @return BaseResult 列表数据
     */
    @PostMapping("monitor/page")
    @ApiOperation("监管客户列表")
    public BaseResult<Page<CrmCustomerListVo>> getMonitorCustomerList(@RequestBody CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        return crmMonitorService.page(pageSel);
    }

    /**
     * 获取监管客户部门信息
     *
     * @param reqVo 查询条件
     * @return 返回可选范围内部门信息
     */
    @PostMapping(value = "monitor/dept")
    @ApiOperation("获取监管客户部门信息")
    public BaseResult<List<SysDept>> monitorDept(@RequestBody CrmCustomerBaseDynamicDataPageSelVo reqVo) {
        return crmMonitorService.monitorDept(reqVo);
    }

    /**
     * 批量字段修改
     *
     * @param crmCustomerModifyField 批量修改的数据
     * @return 批量修改的数据条数
     */
    @ApiOperation("字段修改")
    @PostMapping("/monitor/modify/field")
    @SysLog(value = "字段修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> modifyField(@RequestBody CrmCustomerModifyFieldVo crmCustomerModifyField) {
        return crmMonitorService.modifyField(crmCustomerModifyField);
    }

    @ApiOperation("查询监管客户批量修改数量")
    @PostMapping("/monitor/batch/edit/count")
    public BaseResult<Long> batchEditCount(@RequestBody CrmCustomerBaseDynamicDataPageSelVo pageSelVo) {
        return crmMonitorService.batchEditCount(pageSelVo);
    }

    /**
     * 批量交接分管人
     *
     * @param crmCustomerHandoverVo 交接分管人参数
     * @return 个数
     */
    @ApiOperation("批量交接分管人")
    @PostMapping("/monitor/batch/change/person/charge")
    @SysLog(value = "批量交接分管人", logType = LogEnumType.UPDATE)
    public BaseResult<Object> batchChangePersonCharge(@RequestBody CrmCustomerHandoverVo crmCustomerHandoverVo) {
        return crmMonitorService.batchChangePersonCharge(crmCustomerHandoverVo);
    }
}
