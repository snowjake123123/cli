package com.huake.erp.system.controller.rule;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.vo.req.SysCodeRuleAddVo;
import com.huake.erp.model.system.vo.req.SysCodeRuleQueryVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 编码规则管理模块
 *
 * @author jiangzc
 * @since 2022-11-22
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "codeRule")
@Api(tags = "编码规则管理")
public class SysCodeRuleController {

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    /**
     * 编码规则分页列表查询
     *
     * @param queryVo 入参
     * @return 结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "编码规则分页查询")
    public BaseResult<Page<SysCodeRuleBill>> queryByPage(@Valid @RequestBody SysCodeRuleQueryVo queryVo) {
        return codeRuleBillService.codeRuleList(queryVo);
    }


    /**
     * 查询编码规则详情
     *
     * @param billId 主键
     * @return 单条数据
     */
    @GetMapping("{billId}")
    @ApiOperation(value = "查询编码规则详情", notes = "billId")
    public BaseResult<SysCodeRuleBill> queryById(@PathVariable("billId") Long billId) {
        return codeRuleBillService.getDetail(billId);
    }

    /**
     * 新增数据
     *
     * @param codeRuleAddVo 实体
     * @return 是否成功
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增编码规则", notes = "codeRuleAddVo")
    @SysLog(value = "新增编码规则", logType = LogEnumType.INSERT)
    public BaseResult<Integer> add(@Validated @RequestBody SysCodeRuleAddVo codeRuleAddVo) {
        return codeRuleBillService.insert(codeRuleAddVo);
    }

    /**
     * 批量删除数据
     *
     * @param ids 批量id列表
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "批量删除编码规则", notes = "ids")
    @SysLog(value = "批量删除编码规则", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteById(@RequestBody List<Long> ids) {
        return codeRuleBillService.delCodeRule(ids);
    }


    /**
     * 编辑数据
     *
     * @param codeRuleUpdateVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "update")
    @ApiOperation(value = "修改编码规则", notes = "codeRuleUpdateVo")
    @SysLog(value = "修改编码规则", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@Validated({UpdateGroup.class}) @RequestBody SysCodeRuleAddVo codeRuleUpdateVo) {
        return codeRuleBillService.updateCodeRule(codeRuleUpdateVo);
    }

    /**
     * 启用禁用
     *
     * @param reqVo 启用禁用参数
     * @return 结果
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "启用禁用编码规则", notes = "reqVo")
    @SysLog(value = "启用禁用编码规则", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Validated @RequestBody EnableOrDisableReqVo reqVo) {
        return codeRuleBillService.enableOrDisable(reqVo);
    }


    /**
     * 获取编码规则
     *
     * @param menuId 菜单ID
     * @return 编辑结果
     */
    @PostMapping(value = "v2/available_num")
    @ApiOperation(value = "获取编码规则", notes = "menuId")
    public BaseResult<String> getCodeByMenuId(@RequestParam Long menuId) {
        throw new ServiceException(AdminErrorCode.E16676);
    }

    /**
     * 校验单据编码是否存在
     *
     * @param billType 单据类型
     * @param billCode 单据编码
     * @return 是否存在
     */
    @PostMapping(value = "validCodeRepeat")
    @ApiOperation(value = "校验单据编码是否存在")
    public BaseResult<Boolean> validCodeRepeat(@RequestParam(name = "billType") Integer billType,
                                               @RequestParam(name = "billCode") String billCode) {
        SecurityUserInfo user = SecurityUtil.getUser();
        codeRuleBillService.validCodeRepeat(billType, billCode, user.getTenantId(), user.getOrgId());
        return BaseResult.ofSuccess();
    }


    /**
     * 设置编码规则分段key 临时一次性接口
     *
     * @return 设置结果
     */
    @PostMapping(value = "setUniqueSegmentKey")
    @ApiOperation(value = "设置编码规则分段key")
    public BaseResult<Boolean> setUniqueSegmentKey() {
        return BaseResult.ofSuccess(codeRuleBillService.setUniqueSegmentKey());
    }


}
