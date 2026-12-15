package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.annotation.CrmOperationLog;
import com.huake.erp.crm.service.CrmConflictService;
import com.huake.erp.crm.vo.req.CrmConflictDifferentiatedReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
import com.huake.erp.crm.vo.req.CustomerMergeVo;
import com.huake.erp.crm.vo.resp.CrmConflictDifferentiatedRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerConflictPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 客户冲突控制器
 *
 * @author heyangyang
 * @since 2022-12-30
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "conflict")
@Api(tags = "客户冲突查询")
public class CrmConflictController {

    @Resource
    private CrmConflictService crmConflictService;


    /**
     * 客户冲突分页查询
     *
     * @param crmConflictDifferentiatedReqVo 客户冲突分页查询条件
     * @return 客户冲突数据查询
     */
    @ApiOperation("客户冲突分页查询")
    @PostMapping({"/page", "/search"})
    public BaseResult<Page<CrmCustomerConflictPageVo>> conflictPage(
            @RequestBody CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo) {
        return crmConflictService.conflictPage(crmConflictDifferentiatedReqVo);
    }

    /**
     * 冲突数据查询
     *
     * @param crmConflictDifferentiatedReqVo 冲突数据查询条件
     * @return 冲突数据
     */
    @ApiOperation("客户冲突数据查询")
    @GetMapping("/differentiated/date")
    public BaseResult<CrmConflictDifferentiatedRespVo> getDifferentiatedDate(
            CrmConflictDifferentiatedReqVo crmConflictDifferentiatedReqVo) {
        return crmConflictService.getDifferentiatedDate(crmConflictDifferentiatedReqVo);
    }

    /**
     * 合并客户
     *
     * @param customerMerge 合并客户信息
     * @return 合并客户
     */
    @ApiOperation("合并客户")
    @PostMapping("/merge")
    @SysLog(value = "合并客户", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.MERGE)
    public BaseResult<Object> mergeCustomer(@RequestBody @Validated CustomerMergeVo customerMerge) {
        return crmConflictService.mergeCustomer(customerMerge);
    }

    /**
     * 客户冲突分页查询
     *
     * @param crmConflictDifferentiatedReqVo 客户冲突分页查询条件
     * @return 客户冲突数据查询
     */
    @ApiOperation("客户合并分页查询")
    @PostMapping("/merge/page")
    public BaseResult<Page<CrmCustomerConflictPageVo>> mergePage(
            @RequestBody CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo) {
        return crmConflictService.mergePage(crmConflictDifferentiatedReqVo);
    }

    /**
     * 处理合并客户邮箱记录(临时修复数据用)
     *
     * @param customerMergeVo 查询条件
     * @return 返回可选范围内部门信息
     */
    @PostMapping(value = "handleMergeCrmMail")
    @ApiOperation("处理合并客户邮箱记录")
    public BaseResult<Object> handleMergeCrmMail(@RequestBody CustomerMergeVo customerMergeVo) {
        return crmConflictService.handleMergeCrmMail(customerMergeVo);
    }
}
