package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsRepaymentBillBase;
import com.huake.erp.fms.service.FmsRepaymentBillService;
import com.huake.erp.fms.vo.req.FmsRepaymentBillBaseReqVo;
import com.huake.erp.fms.vo.req.FmsRepaymentBillBaseVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentBillBaseDetailVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentBillBasePageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 还款单接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-13
 */
@Api(tags = "还款单接口")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "repayment")
public class FmsRepaymentBillController {

    @Resource
    private FmsRepaymentBillService repaymentBillService;

    /**
     * 新增
     *
     * @param repaymentBillBaseVo 还款单信息
     * @return 是否成功
     */
    @ApiOperation("新增")
    @PostMapping("/insert")
    @SysLog(value = "新增还款单", logType = LogEnumType.INSERT)
    public BaseResult<FmsRepaymentBillBase> insert(@Validated @RequestBody FmsRepaymentBillBaseVo repaymentBillBaseVo) {
        return repaymentBillService.insert(repaymentBillBaseVo);
    }

    /**
     * 删除
     *
     * @param id 还款单id
     * @return 是否成功
     */
    @ApiOperation("删除")
    @PostMapping("/delete/{id}")
    @SysLog(value = "删除还款单", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@PathVariable("id") Long id) {
        return repaymentBillService.delete(id);
    }

    /**
     * 修改
     *
     * @param id                  还款单id
     * @param repaymentBillBaseVo 还款单信息
     * @return 是否成功
     */
    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改还款单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id,
                                     @Validated @RequestBody FmsRepaymentBillBaseVo repaymentBillBaseVo) {
        return repaymentBillService.edit(id, repaymentBillBaseVo);
    }

    /**
     * 列表查询
     *
     * @param reqVo 查询参数
     * @return 还款单列表
     */
    @ApiOperation("列表查询")
    @PostMapping("/list")
    public BaseResult<Page<FmsRepaymentBillBasePageVo>> findList(@RequestBody FmsRepaymentBillBaseReqVo reqVo) {
        return repaymentBillService.listRepaymentBill(reqVo);
    }

    /**
     * 查询详情
     *
     * @param id 还款单id
     * @return 还款单详情
     */
    @ApiOperation("查询详情")
    @PostMapping("/get/{id}")
    public BaseResult<FmsRepaymentBillBaseDetailVo> findById(@PathVariable("id") Long id) {
        return repaymentBillService.getRepaymentBill(id);
    }

    /**
     * 提交
     *
     * @param id                  还款单id
     * @param repaymentBillBaseVo 还款单信息
     * @return 是否成功
     */
    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交还款单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("id") Long id,
                                     @Validated @RequestBody FmsRepaymentBillBaseVo repaymentBillBaseVo) {
        return repaymentBillService.submit(id, repaymentBillBaseVo);
    }

    /**
     * 取消提交
     *
     * @param id 还款单id
     * @return 是否成功
     */
    @ApiOperation("取消提交")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消提交还款单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return repaymentBillService.cancel(id);
    }

    /**
     * 删除还款信息
     *
     * @param id 还款信息id
     * @return 是否成功
     */
    @ApiOperation("删除还款信息")
    @PostMapping("/del/repayment_info/{id}")
    @SysLog(value = "删除还款信息", logType = LogEnumType.DEL)
    public BaseResult<String> delRepaymentInfo(@PathVariable("id") Long id) {
        return repaymentBillService.delRepaymentInfo(id);
    }

}
