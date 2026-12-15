package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.entity.WmsInventoryCheckPdDetails;
import com.huake.erp.wms.service.WmsTakeStockBillService;
import com.huake.erp.wms.service.WmsTakeStockResultImportExportService;
import com.huake.erp.wms.vo.req.WmsCheckPdDetailsReqVo;
import com.huake.erp.wms.vo.req.WmsInventoryCheckBillReqVo;
import com.huake.erp.wms.vo.req.WmsInventoryCheckPdDetailsVo;
import com.huake.erp.wms.vo.resp.WmsCheckProductPageRespVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckBillPageVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckBillRespVo;
import com.huake.erp.wms.vo.resp.WmsProfitLossRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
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
 * 库存盘点单信息接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-05
 */
@Api(tags = "库存盘点单信息接口")
@RestController
@RequestMapping(ApiUrlConstant.WMS + "take_stock")
public class WmsTakeStockBillController {

    @Resource
    private WmsTakeStockBillService billService;
    @Resource
    private WmsTakeStockResultImportExportService importExportService;

    @PostMapping("/result/import")
    @SysLog(value = "盘点结果导入", logType = LogEnumType.UPDATE)
    @ApiOperation("盘点结果导入")
    public BaseResult<Object> resultImport(@RequestParam("file") MultipartFile file,
                                           @RequestParam("id") Long id) {
        return importExportService.resultImport(file, id);
    }

    @PostMapping("/result/export")
    @SysLog(value = "盘点结果导出", logType = LogEnumType.QUERY)
    @ApiOperation("盘点结果导出")
    public void resultExport(@RequestParam("id") Long id, HttpServletResponse response) {
        importExportService.resultExport(id, response);
    }

    /**
     * 库存盘点单列表（分页）
     *
     * @param reqVo 查询参数实体类
     * @return 盘点单列表
     */
    @ApiOperation("库存盘点单列表（分页）")
    @PostMapping("/list")
    public BaseResult<Page<WmsInventoryCheckBillPageVo>> findList(@RequestBody WmsInventoryCheckBillReqVo reqVo) {
        return billService.findList(reqVo);
    }

    /**
     * 库存盘点单详情
     *
     * @param id 盘点单id
     * @return 盘点单详情
     */
    @ApiOperation("库存盘点单详情")
    @PostMapping("/get/{id}")
    public BaseResult<WmsInventoryCheckBillRespVo> findById(@PathVariable("id") Long id) {
        return billService.findById(id);
    }

    /**
     * 根据仓库id和产品id查询该仓库下对应仓位的产品信息
     *
     * @param reqVo 查询参数
     * @return 对应仓位的产品信息
     */
    @ApiOperation("盘点单产品详情按钮")
    @PostMapping("/product/details")
    public BaseResult<List<WmsInventoryCheckPdDetails>> checkPdDetails(@RequestBody WmsCheckPdDetailsReqVo reqVo) {
        return billService.checkPdDetails(reqVo);
    }

    /**
     * 开始盘点（锁定出入库单和调拨单的提交）
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @ApiOperation("开始盘点（锁定出入库单和调拨单的提交）")
    @PostMapping("/start/{id}")
    @SysLog(value = "开始盘点（锁定出入库单和调拨单的提交）", logType = LogEnumType.UPDATE)
    public BaseResult<WmsInventoryCheckBillRespVo> startCount(@PathVariable("id") Long id) {
        return billService.startCount(id);
    }

    /**
     * 保存盘点结果详情
     *
     * @param detailsVo 详情参数实体类
     * @return 是否成功
     */
    @ApiOperation("保存盘点结果详情")
    @PostMapping("/check/result")
    @SysLog(value = "保存盘点结果详情", logType = LogEnumType.UPDATE)
    public BaseResult<Object> takeStockDetails(@Validated @RequestBody WmsInventoryCheckPdDetailsVo detailsVo) {
        return billService.takeStockDetails(detailsVo);
    }

    /**
     * 盘点单提交
     *
     * @param checkBillBase 盘点单基础信息
     * @return 是否成功
     */
    @ApiOperation("盘点单提交")
    @PostMapping("/submit")
    @SysLog(value = "盘点单提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody WmsInventoryCheckBillBase checkBillBase) {
        return billService.submit(checkBillBase);
    }

    /**
     * 终止盘点（释放锁）
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @ApiOperation("终止盘点")
    @PostMapping("/end/{id}")
    @SysLog(value = "终止盘点", logType = LogEnumType.UPDATE)
    public BaseResult<Object> endCount(@PathVariable("id") Long id) {
        return billService.endCount(id);
    }

    /**
     * 根据计划单id查询计划盘点产品列表
     *
     * @param id 盘点单id
     * @return 产品列表
     */
    @ApiOperation("产品信息查看按钮")
    @PostMapping("/product/view/{id}")
    public BaseResult<Page<WmsCheckProductPageRespVo>> findPdsByPlanId(@PathVariable("id") Long id,
                                                                       @RequestBody PageVO pageVO) {
        return billService.findPdsByPlanId(id, pageVO);
    }

    /**
     * 结束盘点
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @ApiOperation("结束盘点")
    @PostMapping("/close/{id}")
    @SysLog(value = "结束盘点", logType = LogEnumType.UPDATE)
    public BaseResult<Object> closeCount(@PathVariable("id") Long id) {
        return billService.closeCount(id);
    }

    /**
     * 释放产品信息详情按钮锁
     *
     * @param reqVo 产品信息id
     * @return 是否成功
     */
    @ApiOperation("释放产品信息详情按钮锁")
    @PostMapping("/unlock/detail")
    @SysLog(value = "释放产品信息详情按钮锁", logType = LogEnumType.UPDATE)
    public BaseResult<Object> unLockPdDetails(@RequestBody WmsCheckPdDetailsReqVo reqVo) {
        return billService.unLockPdDetails(reqVo);
    }

    /**
     * 重新开始盘点
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @ApiOperation("重新开始盘点")
    @PostMapping("/restart/{id}")
    @SysLog(value = "重新开始盘点", logType = LogEnumType.UPDATE)
    public BaseResult<Object> restartCount(@PathVariable("id") Long id) {
        return billService.restartCount(id);
    }

    /**
     * 根据盘点单id查询生成的其他出入库查询
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @ApiOperation("根据盘点单id查询生成的其他出入库查询")
    @PostMapping("/list/other_warehouse/{id}")
    public BaseResult<WmsProfitLossRespVo> listOtherWarehouseReceipts(@PathVariable("id") Long id,
                                                                      @RequestBody PageVO page) {
        return billService.listOtherWarehouseReceipts(id, page);
    }

    /**
     * 取消提交
     *
     * @param id 盘点单id
     * @return 是否成功
     */
    @ApiOperation("取消提交")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> unSubmit(@PathVariable("id") Long id) {
        return billService.unSubmit(id);
    }

    /**
     * 开始盘点按钮权限判断
     *
     * @return 是否可以操作
     */
    @ApiOperation("开始盘点按钮权限判断")
    @PostMapping("/start/authority/{id}")
    public BaseResult<Object> startPermissionJudgment(@PathVariable("id") Long id) {
        return billService.startPermissionJudgment(id);
    }

}
