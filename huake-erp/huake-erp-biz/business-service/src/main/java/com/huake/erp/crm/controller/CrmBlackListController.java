package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.annotation.CrmOperationLog;
import com.huake.erp.crm.service.CrmBlackListService;
import com.huake.erp.crm.vo.req.CrmBlackListMoveReqVo;
import com.huake.erp.crm.vo.req.CrmBlackListShieldingReqVo;
import com.huake.erp.crm.vo.req.CrmBlacklistQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmBlackListPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * @author jiangzc
 * @since 2022-11-30
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "blackList")
@Api(tags = "客户黑名单管理")
public class CrmBlackListController {

    @Resource
    private CrmBlackListService crmBlackListService;

    /**
     * 根据条件分页查询黑名单列表
     *
     * @param crmBlackListReqVo 查询参数对象
     * @return 黑名单列表
     */
    @PostMapping("/list")
    @ApiOperation("黑名单列表")
    public BaseResult<Page<CrmBlackListPageVo>> getBlackList(@RequestBody CrmBlacklistQueryReqVo crmBlackListReqVo) {
        return crmBlackListService.getBlackList(crmBlackListReqVo);
    }

    /**
     * 拉黑
     *
     * @param crmBlackListShieldingReqVo 拉黑实体
     * @return 编辑结果
     */
    @PostMapping(value = "shielding")
    @ApiOperation(value = "拉黑客户", notes = "CrmBlackListShieldingReqVo")
    @SysLog(value = "拉黑客户", logType = LogEnumType.INSERT)
    @CrmOperationLog(operateType = OperateTypeEnum.MOVE_BLACKLIST)
    public BaseResult<Integer> shielding(@Valid @RequestBody CrmBlackListShieldingReqVo crmBlackListShieldingReqVo) {
        return crmBlackListService.shielding(crmBlackListShieldingReqVo);
    }

    /**
     * 黑名单迁移至公海
     *
     * @param crmBlackListMoveReqVo 客户移动实体
     * @return 编辑结果
     */
    @PostMapping(value = "move")
    @ApiOperation(value = "黑名单迁移至公海", notes = "crmBlackListMoveReqVo")
    @SysLog(value = "黑名单迁移至公海", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.MOVE_OPEN_POOL)
    public BaseResult<Integer> move(@Valid @RequestBody CrmBlackListMoveReqVo crmBlackListMoveReqVo) {
        return crmBlackListService.move(crmBlackListMoveReqVo);
    }

    /**
     * 黑名单迁移至客户池
     *
     * @param crmBlackListMoveReqVo 客户移动实体
     * @return 编辑结果
     */
    @PostMapping(value = "move/customer/pool")
    @ApiOperation(value = "黑名单迁移至客户池", notes = "crmBlackListMoveReqVo")
    @SysLog(value = "黑名单迁移至客户池", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.MOVE_CUSTOMER_POOL)
    public BaseResult<Integer> moveCustomerPoll(@Valid @RequestBody CrmBlackListMoveReqVo crmBlackListMoveReqVo) {
        return crmBlackListService.move(crmBlackListMoveReqVo);
    }

}
