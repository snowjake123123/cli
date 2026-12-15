package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.annotation.CrmOperationLog;
import com.huake.erp.crm.service.CrmCustomerPoolService;
import com.huake.erp.crm.vo.req.CrmCustomerPoolMoveReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerPoolQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerPoolPageVo;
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
 * @since 2022-12-27
 */
@RestController
@Api(tags = "静默客户控制层")
@RequestMapping(ApiUrlConstant.CRM + "customerPool")
public class CrmCustomerPoolController {

    @Resource
    private CrmCustomerPoolService crmCustomerPoolService;

    /**
     * 静默客户列表
     *
     * @param crmCustomerPoolQueryReqVo 入参
     * @return 静默客户列表
     */
    @PostMapping("/list")
    @ApiOperation("静默客户列表")
    public BaseResult<Page<CrmCustomerPoolPageVo>> getCustomerPoolList(
            @RequestBody CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo) {
        return crmCustomerPoolService.getCustomerPoolList(crmCustomerPoolQueryReqVo);
    }

    /**
     * 客户迁移至公海或黑名单
     *
     * @param crmCustomerPoolMoveReqVo 客户移动实体
     * @return 编辑结果
     */
    @PostMapping(value = "/move")
    @ApiOperation(value = "客户迁移至公海", notes = "CrmCustomerPoolMoveReqVo")
    @SysLog(value = "客户迁移至公海", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.MOVE_OPEN_POOL)
    public BaseResult<Integer> move(@Valid @RequestBody CrmCustomerPoolMoveReqVo crmCustomerPoolMoveReqVo) {
        return crmCustomerPoolService.move(crmCustomerPoolMoveReqVo);
    }

    /**
     * 静默客户迁移至或黑名单
     *
     * @param crmCustomerPoolMoveReqVo 客户移动实体
     * @return 编辑结果
     */
    @PostMapping(value = "/move/blacklist")
    @ApiOperation(value = "静默客户迁移至黑名单", notes = "CrmOpenPoolMoveReqVo")
    @SysLog(value = "静默客户迁移至黑名单", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.MOVE_BLACKLIST)
    public BaseResult<Integer> moveBlackList(@Valid @RequestBody CrmCustomerPoolMoveReqVo crmCustomerPoolMoveReqVo) {
        return crmCustomerPoolService.move(crmCustomerPoolMoveReqVo);
    }

}
