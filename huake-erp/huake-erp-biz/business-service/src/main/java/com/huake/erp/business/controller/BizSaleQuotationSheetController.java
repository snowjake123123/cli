package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.service.BizQuotaGenerationSaleOrderService;
import com.huake.erp.business.service.BizSaleQuotationSheetService;
import com.huake.erp.business.vo.req.BizSaleQuotationCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizSaleQuotationSheetReqVo;
import com.huake.erp.business.vo.req.BizSaleQuotationSheetVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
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
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 销售报价单信息控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Api(tags = "销售报价单信息控制层")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "quotation")
public class BizSaleQuotationSheetController {

    @Resource
    private BizSaleQuotationSheetService quotationSheetService;
    @Resource
    private BizQuotaGenerationSaleOrderService quotaGenerationSaleOrderService;

    /**
     * 生成销售订单临时数据
     *
     * @param id 报价单id
     * @return 出口订单id
     */
    @ApiOperation("生成销售订单临时数据")
    @PostMapping("/temp_sale_order/{id}")
    @SysLog(value = "生成销售订单临时数据", logType = LogEnumType.INSERT)
    public BaseResult<Object> getTempSaleOrder(@PathVariable("id") Long id) {
        return quotaGenerationSaleOrderService.getTempSaleOrder(id);
    }

    /**
     * 判断报价单是否可以继续生成销售订单
     *
     * @param id 报价单id
     * @return true：可以继续生成；false：不可以继续生成
     */
    @ApiOperation(value = "判断报价单是否可以继续生成销售订单",
            notes = "返回true表示报价单为已完成且历史关联销售订单全部已作废，可以继续生成；返回false表示报价单不是已完成状态，或存在非作废关联销售订单")
    @GetMapping("/can_generate_sale_order/{id}")
    public BaseResult<Boolean> canGenerateSaleOrder(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(quotationSheetService.canGenerateSaleOrder(id));
    }

    /**
     * 新增销售报价单信息
     *
     * @param quotationSheetVo 销售报价单信息对象
     * @return 是否成功
     */
    @ApiOperation("新增销售报价单信息")
    @PostMapping("/insert")
    @SysLog(value = "新增销售报价单信息", logType = LogEnumType.INSERT)
    public BaseResult<Long> insert(@Validated @RequestBody BizSaleQuotationSheetVo quotationSheetVo) {
        return quotationSheetService.save(quotationSheetVo);
    }

    /**
     * 删除报价单（逻辑删除，可批量）
     *
     * @param ids 报价单id集合
     * @return 是否成功
     */
    @ApiOperation("删除报价单（逻辑删除，可批量）")
    @PostMapping("/delete")
    @SysLog(value = "删除报价单", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> ids) {
        return quotationSheetService.remove(ids);
    }

    /**
     * 修改报价单信息
     *
     * @param id               报价单id
     * @param quotationSheetVo 修改参数对象
     * @return 是否成功
     */
    @ApiOperation("修改报价单信息")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改报价单信息", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@PathVariable("id") Long id,
                                   @RequestBody BizSaleQuotationSheetVo quotationSheetVo) {
        return quotationSheetService.edit(id, quotationSheetVo);
    }

    /**
     * 列表
     *
     * @param sheetReqVo 条件参数对象
     * @return 报价单列表
     */
    @ApiOperation("列表")
    @PostMapping("/list")
    public BaseResult<Page<BizSaleQuotationSheetPageVo>> findList(@RequestBody BizSaleQuotationSheetReqVo sheetReqVo) {
        return quotationSheetService.findList(sheetReqVo);
    }

    /**
     * 未完成列表
     *
     * @param sheetReqVo 条件参数对象
     * @return 报价单列表
     */
    @ApiOperation("未完成列表")
    @PostMapping("/list/todo")
    public BaseResult<Page<BizSaleQuotationSheetPageVo>> findTodoList(
            @RequestBody BizSaleQuotationSheetReqVo sheetReqVo) {
        sheetReqVo.setAccomplishFlag(NumberConstants.ONE);
        return quotationSheetService.findList(sheetReqVo);
    }

    /**
     * 已完成列表
     *
     * @param sheetReqVo 条件参数对象
     * @return 报价单列表
     */
    @ApiOperation("已完成列表")
    @PostMapping("/list/done")
    public BaseResult<Page<BizSaleQuotationSheetPageVo>> findDoneList(
            @RequestBody BizSaleQuotationSheetReqVo sheetReqVo) {
        sheetReqVo.setAccomplishFlag(NumberConstants.ZERO);
        return quotationSheetService.findList(sheetReqVo);
    }

    /**
     * 报价人列表
     *
     * @return 报价人列表
     */
    @ApiOperation("报价人")
    @PostMapping("/quitters")
    public BaseResult<Page<DownListVo>> quitters(@RequestBody BizSaleQuotationSheetReqVo sheetReqVo) {
        return quotationSheetService.quitters(sheetReqVo);
    }

    /**
     * 报价部门列表
     *
     * @return 报价部门列表
     */
    @ApiOperation("报价部门列表")
    @PostMapping("/dept")
    public BaseResult<Page<DeptIdName>> getDept(@RequestBody BizSaleQuotationSheetReqVo sheetReqVo) {
        return quotationSheetService.getDept(sheetReqVo);
    }

    /**
     * 根据id获取报价单详情
     *
     * @param id 报价单id
     * @return 报价单详情
     */
    @ApiOperation("根据id获取报价单详情")
    @GetMapping("/get/{id}")
    public BaseResult<BizSaleQuotationSheetRespVo> getById(@PathVariable("id") Long id) {
        return quotationSheetService.findById(id);
    }

    /**
     * 批量操作（作废）
     *
     * @param ids 报价单ids
     * @return 是否成功
     */
    @ApiOperation("批量操作（作废）")
    @PostMapping("/cancellation")
    @SysLog(value = "批量操作（作废）", logType = LogEnumType.UPDATE)
    public BaseResult<String> cancellation(@RequestBody List<Long> ids) {
        return quotationSheetService.cancellation(ids);
    }

    /**
     * 批量操作（取消作废）
     *
     * @param ids 报价单ids
     * @return 是否成功
     */
    @ApiOperation("批量操作（取消作废）")
    @PostMapping("/regain")
    @SysLog(value = "批量操作（取消作废）", logType = LogEnumType.UPDATE)
    public BaseResult<String> regain(@RequestBody List<Long> ids) {
        return quotationSheetService.regain(ids);
    }

    /**
     * 根据报价单id的集合获取报价单基本信息
     *
     * @param ids 报价单id集合
     * @return 报价单基本信息集合
     */
    @ApiOperation("根据报价单id的集合获取报价单基本信息")
    @PostMapping("/get/list")
    public BaseResult<List<BizSaleQuotationSheetBase>> findByIds(@RequestBody List<Long> ids) {
        return quotationSheetService.findByIds(ids);
    }

    /**
     * 生成出口订单
     *
     * @param ids 报价单id
     * @return 出口订单id
     */
    @ApiOperation("生成出口订单（仅支持单个操作）")
    @PostMapping("/generate_export_order")
    @SysLog(value = "生成出口订单", logType = LogEnumType.INSERT)
    public BaseResult<String> generateExportOrder(@RequestBody List<Long> ids) {
        return quotationSheetService.generateExportOrder(ids);
    }

    /**
     * 发起审核
     *
     * @param id 报价单id
     * @return 是否成功
     */
    @ApiOperation("审核")
    @PostMapping("/approval/{id}")
    @SysLog(value = "发起审核", logType = LogEnumType.UPDATE)
    public BaseResult<? extends Object> approval(@PathVariable("id") Long id, @Validated @RequestBody BizSaleQuotationSheetVo quotationSheetVo) {
        return quotationSheetService.approval(id, quotationSheetVo);
    }

    /**
     * 取消审核
     *
     * @param id 报价单id
     * @return 是否成功
     */
    @ApiOperation("取消审核")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelApproval(@PathVariable("id") Long id) {
        return quotationSheetService.cancelApproval(id);
    }

    /**
     * 提交
     *
     * @param id 报价单id
     * @return 是否成功
     */
    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<? extends Object> submit(@PathVariable("id") Long id,
                                               @Validated @RequestBody BizSaleQuotationSheetVo quotationSheetVo) {
        return quotationSheetService.submit(id, quotationSheetVo);
    }

    /**
     * 提交校验产品信息
     *
     * @param pdInfos 报价单 报价产品主键ID集合
     * @return 是否成功
     */
    @ApiOperation("提交校验产品信息")
    @PostMapping("/submit/check/product")
    public BaseResult<String> submitCheckProduct(@RequestBody List<DownListVo> pdInfos) {
        return quotationSheetService.submitCheckProduct(pdInfos);
    }

    /**
     * 导入
     *
     * @param file 导入文件
     * @return 是否成功
     */
    @ApiOperation("导入")
    @PostMapping("/import")
    @SysLog(value = "导入", logType = LogEnumType.INSERT)
    public BaseResult<Object> toChannel(@RequestParam(value = "file") MultipartFile file,
                                        HttpServletResponse response) {
        return quotationSheetService.toChannel(file, response);
    }

    /**
     * 创建人漏斗
     *
     * @return 创建人列表
     */
    @ApiOperation("创建人漏斗")
    @PostMapping("funnel/creator")
    public BaseResult<Page<DownListVo>> funnelCreator(@RequestBody BizSaleQuotationSheetReqVo sheetReqVo) {
        return quotationSheetService.funnelCreator(sheetReqVo);
    }

    /**
     * 协作人漏斗
     *
     * @return 协作人列表
     */
    @ApiOperation("协作人漏斗")
    @PostMapping("/funnel/cooperation")
    public BaseResult<Page<DownListVo>> funnelCooperation(@RequestBody BizSaleQuotationSheetReqVo sheetReqVo) {
        return quotationSheetService.funnelCooperation(sheetReqVo);
    }

    /**
     * 客户分管人漏斗
     *
     * @return 客户分管人列表
     */
    @ApiOperation("客户分管人漏斗")
    @PostMapping("/funnel/customerManager")
    public BaseResult<Page<DownListVo>> funnelCustomerManager(@RequestBody BizSaleQuotationSheetReqVo sheetReqVo) {
        return quotationSheetService.funnelCustomerManager(sheetReqVo);
    }

    @ApiOperation("销售报价单协调人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "销售报价单协调人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody BizSaleQuotationCoordinatorReqVo reqVo) {
        return quotationSheetService.updateBatchCoordinator(reqVo);
    }

}
