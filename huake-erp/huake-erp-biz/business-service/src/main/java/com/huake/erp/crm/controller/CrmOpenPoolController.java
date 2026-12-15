package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.annotation.CrmOperationLog;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.vo.req.CrmCustomerModifyFieldVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolAllotReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolMoveReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolReceiveReqVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolPageVo;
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
 * @since 2022-12-23
 */
@RestController
@Api(tags = "公海池")
@RequestMapping(ApiUrlConstant.CRM + "openPool")
public class CrmOpenPoolController {

    @Resource
    private CrmOpenPoolService crmOpenPoolService;

    /**
     * 公海池列表
     *
     * @param crmOpenPoolReqVo 公海池列表入参
     * @return 分裂列表
     */
    @PostMapping("/list")
    @ApiOperation("公海池列表")
    public BaseResult<Page<CrmOpenPoolPageVo>> getOpenPoolList(@RequestBody CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return BaseResult.ofSuccess(crmOpenPoolService.getOpenPoolList(crmOpenPoolReqVo));
    }

    /**
     * 领取客户
     *
     * @param crmOpenPoolReqVo 公海池领取操作入参
     * @return 领取数量
     */
    @PostMapping("/receive")
    @ApiOperation("领取客户")
    @SysLog(value = "领取客户", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.RECEIVE)
    public BaseResult<Object> receiveCustomer(@Valid @RequestBody CrmOpenPoolReceiveReqVo crmOpenPoolReqVo) {
        return crmOpenPoolService.receiveCustomer(crmOpenPoolReqVo);
    }

    /**
     * 分配客户
     *
     * @param crmOpenPoolAllotReqVo 公海池分配操作入参
     * @return 分配数量
     */
    @PostMapping("/allot")
    @ApiOperation("分配客户,入参修改")
    @SysLog(value = "分配客户", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.ALLOT)
    public BaseResult<Object> allotCustomer(@Valid @RequestBody CrmOpenPoolAllotReqVo crmOpenPoolAllotReqVo) {
        return crmOpenPoolService.allotCustomer(crmOpenPoolAllotReqVo.getIds(), crmOpenPoolAllotReqVo);
    }

    /**
     * 分配客户
     *
     * @param crmOpenPoolAllotReqVo 公海池分配操作入参
     * @return 分配数量
     */
    @PostMapping("/batch/allot")
    @ApiOperation("批量分配客户")
    @SysLog(value = "批量分配客户", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.ALLOT)
    public BaseResult<Object> batchAllotCustomer(@RequestBody CrmOpenPoolAllotReqVo crmOpenPoolAllotReqVo) {
        return crmOpenPoolService.batchAllotCustomer(crmOpenPoolAllotReqVo);
    }

    /**
     * 公海池迁移至或黑名单
     *
     * @param moveReqVo 客户移动实体
     * @return 编辑结果
     */
    @PostMapping(value = "/move/blacklist")
    @ApiOperation(value = "公海池迁移至黑名单", notes = "CrmOpenPoolMoveReqVo")
    @SysLog(value = "公海池迁移至黑名单", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.MOVE_BLACKLIST)
    public BaseResult<Integer> moveBlackList(@Valid @RequestBody CrmOpenPoolMoveReqVo moveReqVo) {
        return crmOpenPoolService.move(moveReqVo);
    }

    /**
     * 公海池迁移至客户池
     *
     * @param moveReqVo 客户移动实体
     * @return 编辑结果
     */
    @PostMapping(value = "move/customer/pool")
    @ApiOperation(value = "公海池迁移至客户池", notes = "crmBlackListMoveReqVo")
    @SysLog(value = "公海池迁移至客户池", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.MOVE_CUSTOMER_POOL)
    public BaseResult<Integer> moveCustomerPoll(@Valid @RequestBody CrmOpenPoolMoveReqVo moveReqVo) {
        return crmOpenPoolService.move(moveReqVo);
    }

    /**
     * 公海客户是否可以查看详情
     *
     * @return 是否可以查看详情
     */
    @PostMapping(value = "view/detail")
    @ApiOperation(value = "公海客户是否可以查看详情")
    public BaseResult<Boolean> viewDetail() {
        return crmOpenPoolService.viewDetail();
    }

    /**
     * 批量字段修改
     *
     * @param crmCustomerModifyField 批量修改的数据
     * @return 批量修改的数据条数
     */
    @ApiOperation("字段修改")
    @PostMapping("/modify/field")
    @SysLog(value = "字段修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> modifyField(@RequestBody CrmCustomerModifyFieldVo crmCustomerModifyField) {
        return crmOpenPoolService.modifyField(crmCustomerModifyField);
    }

    @ApiOperation("查询公海客户数量")
    @PostMapping("/batch/edit/count")
    public BaseResult<Long> batchEditCount(@RequestBody CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return crmOpenPoolService.batchEditCount(crmOpenPoolReqVo);
    }

    @ApiOperation("获取开启公海客户邮件跟进参数")
    @PostMapping("/getEnableMailFollowParam")
    public BaseResult<Object> getEnableMailFollowParam() {
        return crmOpenPoolService.getEnableMailFollowParam();
    }
}
