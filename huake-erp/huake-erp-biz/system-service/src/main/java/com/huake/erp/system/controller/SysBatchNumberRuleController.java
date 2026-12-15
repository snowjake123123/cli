package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysBatchNumberRule;
import com.huake.erp.model.system.vo.req.SysBatchNumberRuleAddVo;
import com.huake.erp.model.system.vo.req.SysBatchNumberRuleReqVo;
import com.huake.erp.model.system.vo.req.SysBatchNumberRuleUpdateVo;
import com.huake.erp.model.system.vo.resp.SysBatchNumberRuleVo;
import com.huake.erp.system.service.SysBatchNumberRuleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.util.CollectionUtils;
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
 * @author jiangzc
 * @since 2022-11-25
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "batchNumberRule")
@Api(tags = "批号规则管理")
public class SysBatchNumberRuleController {

    @Resource
    private SysBatchNumberRuleService sysBatchNumberRuleService;

    /**
     * 批号规则分页列表查询
     *
     * @param batchNumberRuleReqVo 筛选条件
     * @return SysBatchNumberRuleVo 结果集
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "批号规则分页查询", notes = "batchNumberRuleReqVo|pageNum|pageSize")
    public BaseResult<Page<SysBatchNumberRuleVo>> queryByPage(@RequestBody SysBatchNumberRuleReqVo batchNumberRuleReqVo) {
        return sysBatchNumberRuleService.batchNumberRuleList(batchNumberRuleReqVo);
    }

    /**
     * 查询批号规则详情
     *
     * @param batchId 主键
     * @return 单条数据
     */
    @GetMapping("{batchId}")
    @ApiOperation(value = "查询批号规则详情", notes = "batchId")
    public BaseResult<SysBatchNumberRule> queryById(@PathVariable("batchId") Long batchId) {
        return sysBatchNumberRuleService.getBatchInfoById(batchId);
    }


    /**
     * 新增数据
     *
     * @param batchNumberRuleAddVo 实体
     * @return 新生成数据个数
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增批号规则", notes = "batchNumberRuleAddVo")
    @SysLog(value = "新增批号规则", logType = LogEnumType.INSERT)
    public BaseResult<Integer> add(@Valid @RequestBody SysBatchNumberRuleAddVo batchNumberRuleAddVo) {
        return sysBatchNumberRuleService.insertBatchNumberRule(batchNumberRuleAddVo);
    }


    /**
     * 批量删除数据
     *
     * @param ids 批量id列表
     * @return 删除成功个数
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "批量删除批号规则", notes = "ids")
    @SysLog(value = "批量删除批号规则", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteById(@RequestBody List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return BaseResult.ofFail(AdminErrorCode.SELECTED_BATCH_NUMBER_DATA_FOR_DELETION_IS_INCORRECT);
        }
        return sysBatchNumberRuleService.deleteBatchNumberRules(ids);
    }

    /**
     * 编辑数据
     *
     * @param batchNumberRuleUpdateVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "update")
    @ApiOperation(value = "修改批号规则", notes = "batchNumberRuleUpdateVo")
    @SysLog(value = "修改批号规则", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@Valid @RequestBody SysBatchNumberRuleUpdateVo batchNumberRuleUpdateVo) {
        return sysBatchNumberRuleService.updateBatchNumberInfo(batchNumberRuleUpdateVo);
    }

    /**
     * 启用和禁用
     *
     * @return 操作是否成功
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "启用或禁用批号规则", notes = "reqVo")
    @SysLog(value = "启用或禁用批号规则", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(reqVo.getStatus()))) {
            return BaseResult.ofFail(AdminErrorCode.THE_STATUS_YOU_SELECTED_IS_OUT_OF_RANGE);
        }

        if (CollectionUtils.isEmpty(reqVo.getIdList())) {
            return BaseResult.ofFail(AdminErrorCode.PLEASE_ENTER_THE_CORRECT_BATCH_NUMBER_RULE);
        }
        return sysBatchNumberRuleService.enableOrDisable(reqVo);
    }

    /**
     * 启用和禁用
     *
     * @return 操作是否成功
     */
    @GetMapping(value = "/enable/rule")
    @ApiOperation(value = "查询启用的批号规则")
    public BaseResult<SysBatchNumberRule> enableRule() {
        return sysBatchNumberRuleService.enableRule();
    }
}
