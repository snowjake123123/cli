package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.service.FmsBorrowMoneyBillService;
import com.huake.erp.fms.vo.req.FmsBorrowMoneyBillBaseReqVo;
import com.huake.erp.fms.vo.req.FmsBorrowMoneyBillBaseVo;
import com.huake.erp.fms.vo.resp.FmsBorrowMoneyBillBaseDetailVo;
import com.huake.erp.fms.vo.resp.FmsBorrowMoneyBillBasePageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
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
 * 借款单接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-12
 */
@Api(tags = "借款单接口")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "borrow_money")
public class FmsBorrowMoneyBillController {

    @Resource
    private FmsBorrowMoneyBillService borrowMoneyBillService;

    /**
     * 新增
     *
     * @param borrowMoneyBillBaseVo 借款单信息
     * @return 是否成功
     */
    @ApiOperation("新增")
    @PostMapping("/insert")
    @SysLog(value = "新增借款单", logType = LogEnumType.INSERT)
    public BaseResult<Long> insert(@Validated @RequestBody FmsBorrowMoneyBillBaseVo borrowMoneyBillBaseVo) {
        return borrowMoneyBillService.insert(borrowMoneyBillBaseVo);
    }

    /**
     * 删除
     *
     * @return 是否成功
     */
    @ApiOperation("删除")
    @PostMapping("/delete/{id}")
    @SysLog(value = "删除借款单", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@PathVariable("id") Long id) {
        return borrowMoneyBillService.delete(id);
    }

    /**
     * 修改
     *
     * @param borrowMoneyBillBaseVo 借款单信息
     * @return 是否成功
     */
    @ApiOperation("修改")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改借款单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id,
                                     @Validated @RequestBody FmsBorrowMoneyBillBaseVo borrowMoneyBillBaseVo) {
        return borrowMoneyBillService.edit(id, borrowMoneyBillBaseVo);
    }

    /**
     * 查询列表
     *
     * @param reqVo 查询参数
     * @return 借款单列表
     */
    @ApiOperation("查询列表")
    @PostMapping("/list")
    public BaseResult<Page<FmsBorrowMoneyBillBasePageVo>> findList(@RequestBody FmsBorrowMoneyBillBaseReqVo reqVo) {
        return borrowMoneyBillService.listBorrowMoneyBill(reqVo);
    }

    /**
     * 查询详情
     *
     * @param id 借款单id
     * @return 借款单详情
     */
    @ApiOperation("查询详情")
    @PostMapping("/get/{id}")
    public BaseResult<FmsBorrowMoneyBillBaseDetailVo> findById(@PathVariable("id") Long id) {
        return borrowMoneyBillService.getBorrowMoneyBill(id);
    }

    /**
     * 提交
     *
     * @param id                    借款单id
     * @param borrowMoneyBillBaseVo 借款单信息
     * @return 是否成功
     */
    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交借款单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("id") Long id,
                                     @Validated @RequestBody FmsBorrowMoneyBillBaseVo borrowMoneyBillBaseVo) {
        return borrowMoneyBillService.submit(id, borrowMoneyBillBaseVo);
    }

    /**
     * 取消提交
     *
     * @param id 借款单id
     * @return 是否成功
     */
    @ApiOperation("取消提交")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消提交借款单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return borrowMoneyBillService.cancel(id);
    }

    /**
     * 查询当前登陆人且借款余额大于零的借款单
     *
     * @return 借款单列表
     */
    @ApiOperation("查询当前登陆人且借款余额大于零的借款单")
    @PostMapping("/list_approve")
    public BaseResult<Page<FmsBorrowMoneyBillBasePageVo>> findByApprove(@RequestBody PageVO pageVO) {
        return borrowMoneyBillService.listBorrowMoneyBillByApprove(pageVO);
    }

}
