package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSaleOrderOwnerPageVo;
import com.huake.erp.business.vo.req.BizSaleOrderOwnerProductAndCostReqVo;
import com.huake.erp.business.vo.resp.BizSaleOrderOwnerPageRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAndCostRespVo;
import com.huake.erp.fms.service.FmsInvoicingApplicationService;
import com.huake.erp.fms.vo.req.FmsInvoicingApplicationPageReqVo;
import com.huake.erp.fms.vo.req.FmsInvoicingApplicationUpsertVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationCreatorVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationDeptVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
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

/**
 * 开票申请单 服务类
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@RestController
@Api(tags = "开票申请")
@RequestMapping(ApiUrlConstant.FMS + "invoicing/application")
public class FmsInvoicingApplicationController {

    @Resource
    private FmsInvoicingApplicationService fmsInvoicingApplicationService;

    /**
     * 开票申请-分页
     *
     * @param reqVo 请求数据
     * @return 开票申请数据
     */
    @PostMapping("page")
    @ApiOperation(value = "开票申请-分页")
    public BaseResult<Page<FmsInvoicingApplicationPageRespVo>> page(
            @RequestBody FmsInvoicingApplicationPageReqVo reqVo) {
        return fmsInvoicingApplicationService.page(reqVo);
    }
    /**
     * 开票申请 - 获取制单人信息
     */
    @PostMapping("/creator")
    @ApiOperation(value = "开票申请 - 获取制单人信息")
    public BaseResult<Page<FmsInvoicingApplicationCreatorVo>> creator(@RequestBody FmsInvoicingApplicationPageReqVo reqVo) {
        return fmsInvoicingApplicationService.creator(reqVo);
    }

    /**
     * 开票申请 - 获取部门信息
     */
    @PostMapping("/dept")
    @ApiOperation(value = "开票申请 - 获取部门信息")
    public BaseResult<Page<FmsInvoicingApplicationDeptVo>> dept(@RequestBody FmsInvoicingApplicationPageReqVo reqVo) {
        return fmsInvoicingApplicationService.dept(reqVo);
    }

    /**
     * 开票申请-获取详情
     *
     * @param applicationId 开票主键id
     * @return 开票申请信息
     */
    @GetMapping("/detail/{applicationId}")
    @ApiOperation(value = "开票申请-获取详情")
    public BaseResult<FmsInvoicingApplicationDetailVo> detail(@PathVariable("applicationId") Long applicationId) {
        return fmsInvoicingApplicationService.detail(applicationId);
    }

    /**
     * 开票申请 - 新增
     *
     * @param upsertVo 新增开票信息入参
     * @return 是否成功
     */
    @PostMapping("/insert")
    @SysLog(value = "开票申请-新增", logType = LogEnumType.INSERT)
    @ApiOperation(value = "开票申请-新增")
    public BaseResult<Object> insert(@RequestBody @Validated FmsInvoicingApplicationUpsertVo upsertVo) {
        return fmsInvoicingApplicationService.insert(upsertVo);
    }


    /**
     * 开票申请-编辑
     *
     * @param upsertVo 编辑开票信息入参
     * @return 开票申请信息
     */
    @PostMapping("/edit")
    @SysLog(value = "开票申请-编辑", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "开票申请-编辑")
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody
                                   FmsInvoicingApplicationUpsertVo upsertVo) {
        return fmsInvoicingApplicationService.edit(upsertVo, Boolean.FALSE);
    }

    /**
     * 开票申请-删除操作
     *
     * @param idList 主键集合
     * @return 返回删除的数量
     */
    @ApiOperation("开票申请-删除操作")
    @PostMapping("/delete")
    @SysLog(value = "开票申请-删除操作", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return fmsInvoicingApplicationService.delete(idList);
    }



    /**
     * 开票申请-提交
     *
     * @param upsertVo 提交开票信息入参
     * @return 开票申请信息
     */
    @PostMapping("/submit")
    @SysLog(value = "开票申请-提交", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "开票申请-提交")
    public BaseResult<Object> submit(@Validated({ProcessSubmitGroup.class}) @RequestBody
                                     FmsInvoicingApplicationUpsertVo upsertVo) {
        return fmsInvoicingApplicationService.submit(upsertVo);
    }

    /**
     * 开票申请-取消提交
     *
     * @param applicationId 开票申请id
     * @return 开票申请信息
     */
    @PostMapping("/cancel/submit/{applicationId}")
    @SysLog(value = "开票申请-取消提交", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "开票申请-取消提交")
    public BaseResult<Object> cancelSubmit(@PathVariable("applicationId") Long applicationId) {
        return fmsInvoicingApplicationService.cancelSubmit(applicationId);
    }

    /**
     * 开票申请-撤回
     *
     * @param applicationId 撤回
     * @return 开票申请信息
     */
    @PostMapping("/revocation/check/{applicationId}")
    @ApiOperation(value = "撤回校验")
    public BaseResult<Object> revocationCheck(@PathVariable("applicationId") Long applicationId) {
        return fmsInvoicingApplicationService.revocationCheck(applicationId);
    }


    /**
     * 开票申请-撤回
     *
     * @param applicationId 撤回
     * @return 开票申请信息
     */
    @PostMapping("/revocation/{applicationId}")
    @SysLog(value = "撤回", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "撤回")
    public BaseResult<Object> revocation(@PathVariable("applicationId") Long applicationId) {
        return fmsInvoicingApplicationService.revocation(applicationId);
    }

    /**
     * 开票申请获取销售订单
     *
     * @param pageVo 检索条件
     * @return 内销订单所需数据
     */
    @ApiOperation("开票申请获取销售订单")
    @PostMapping("/order")
    public BaseResult<Page<BizSaleOrderOwnerPageRespVo>> pageOwnerSaleOrder(@RequestBody BizSaleOrderOwnerPageVo pageVo) {
        return fmsInvoicingApplicationService.pageOwnerSaleOrder(pageVo);
    }

    /**
     * 开票申请获取销售订单
     *
     * @param pageVo 检索条件
     * @return 内销订单所需数据
     */
    @ApiOperation("根据销售订单获取产品和费用信息")
    @PostMapping("/order/detail")
    public BaseResult<BizSaleOrderProductAndCostRespVo> getSaleOrderProductAndCostInfo(@RequestBody BizSaleOrderOwnerProductAndCostReqVo pageVo) {
        return fmsInvoicingApplicationService.getSaleOrderProductAndCostInfo(pageVo);
    }
}
