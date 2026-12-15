package com.huake.erp.business.controller;

import com.huake.erp.business.service.currency.BaseCurrencySwitchService;
import com.huake.erp.business.vo.req.OrgBaseCurrencySwitchCancelReqVo;
import com.huake.erp.business.vo.req.OrgBaseCurrencySwitchSaveReqVo;
import com.huake.erp.business.vo.resp.OrgBaseCurrencySwitchPendingRespVo;
import com.huake.erp.business.vo.resp.OrgBaseCurrencySwitchPrecheckRespVo;
import com.huake.erp.business.vo.resp.OrgBaseCurrencySwitchRecordRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 当前组织本位币切换计划管理，权限与组织范围在服务端统一校验。
 *
 * @author 杨海生
 * @since 2026-10-19
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "org/baseCurrency")
@Api(tags = "本位币切换计划")
public class OrgBaseCurrencySwitchController {

    @Resource
    private BaseCurrencySwitchService switchService;

    /**
     * 查询业务单据限制预检，完整金额和汇率预检仍在后台执行。
     *
     * @return 当前组织限制结果
     */
    @PostMapping("precheck")
    @ApiOperation("预检本位币切换业务单据限制")
    public BaseResult<OrgBaseCurrencySwitchPrecheckRespVo> precheck() {
        return BaseResult.ofSuccess(switchService.precheck());
    }

    /**
     * 查询当前组织待执行计划，其他状态返回空。
     *
     * @return 待执行信息或空
     */
    @PostMapping("pending")
    @ApiOperation("查询待执行本位币切换信息")
    public BaseResult<OrgBaseCurrencySwitchPendingRespVo> pending() {
        return BaseResult.ofSuccess(switchService.pending());
    }

    /**
     * 保存切换计划，返回成功表示计划已提交，后台执行结果以批次为准。
     *
     * @param request 设置请求
     * @return 切换记录 ID
     */
    @PostMapping("save")
    @ApiOperation("保存本位币切换计划")
    @SysLog(value = "保存本位币切换计划", logType = LogEnumType.UPDATE)
    public BaseResult<Long> save(@Validated @RequestBody OrgBaseCurrencySwitchSaveReqVo request) {
        return BaseResult.ofSuccess(switchService.savePlan(request));
    }

    /**
     * 取消待执行计划，已经取消的记录幂等成功。
     *
     * @param request 切换记录 ID
     * @return 操作成功
     */
    @PostMapping("cancel")
    @ApiOperation("取消待执行本位币切换计划")
    @SysLog(value = "取消本位币切换计划", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> cancel(@Validated @RequestBody OrgBaseCurrencySwitchCancelReqVo request) {
        switchService.cancelPlan(request.getSwitchId());
        return BaseResult.ofSuccess(true);
    }

    /**
     * 全量返回当前组织待执行、已完成及失败相关记录，不分页不筛选。
     *
     * @return 切换记录集合
     */
    @PostMapping("records")
    @ApiOperation("查询待执行、已完成及失败本位币切换记录")
    public BaseResult<List<OrgBaseCurrencySwitchRecordRespVo>> records() {
        return BaseResult.ofSuccess(switchService.records());
    }
}
