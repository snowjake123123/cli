package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderImportService;
import com.huake.erp.business.vo.req.BizDomesticOrderAddReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizMarkEditVo;
import com.huake.erp.business.vo.req.BizOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderDetailVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderHistoryPriceRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountResp;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.user.entity.SysUser;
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
import javax.validation.Valid;
import java.util.List;

/**
 * 内销订单控制层
 *
 * @author jiangzc
 * @since 2023-03-03
 */
@Api(tags = "内销订单控制层")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "domestic_order")
public class BizDomesticOrderBaseController {

    @Resource
    private BizDomesticOrderBaseService baseService;

    @Resource
    private BizDomesticOrderImportService importService;

    /**
     * 内销订单 根据订单id运输方案信息
     *
     * @param id 主键id
     * @return 运输方案
     */
    @ApiOperation("内销订单-根据id获取运输方案信息")
    @GetMapping("/detail/trans/plan/{id}")
    public BaseResult<List<BizOrderTransPlanCard>> getTransPlanById(@PathVariable("id") Long id) {
        return baseService.getTransPlanById(id);
    }

    @ApiOperation("内销订单分页-漏斗【部门】")
    @PostMapping("/funnelDept")
    public BaseResult<Page<DeptIdName>> funnelDept(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.funnelDept(reqVo);
    }

    @ApiOperation("内销订单分析表部门-漏斗【部门】")
    @PostMapping("/sale/funnelDept")
    public BaseResult<List<DeptIdName>> saleFunnelDept(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.saleFunnelDept(reqVo);
    }

    /**
     * 分页查询内销订单列表
     *
     * @param reqVo 查询参数包装类
     * @return 内销订单列表
     */
    @ApiOperation("分页查询内销订单列表")
    @PostMapping("/page")
    public BaseResult<Page<BizDomesticOrderBasePageVo>> findList(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.findList(reqVo);
    }

    @ApiOperation("内销订单列表相关数量")
    @PostMapping("/page/num")
    public BaseResult<BizSaleOrderProductCountResp> findListCorrelationQuantity(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.findListCorrelationQuantity(reqVo);
    }

    /**
     * 根据内销订单id获取相关产品信息
     *
     * @param orderId 内销订单id
     * @return 产品信息列表
     */
    @ApiOperation("根据内销订单id获取相关产品信息")
    @PostMapping("/products/{id}")
    public BaseResult<Page<BizDomesticOrderProduct>> findProducts(@PathVariable("id") Long orderId,
                                                                  @RequestBody PageVO pageVO) {
        return baseService.findProducts(orderId, pageVO);
    }

    /**
     * 获取内销订单详情
     *
     * @param orderId 内销订单id
     * @return 获取内销订单对象
     */
    @ApiOperation("获取内销订单详情")
    @GetMapping("detail/{id}")
    public BaseResult<BizDomesticOrderDetailVo> detail(@PathVariable("id") Long orderId,
                                                       @RequestParam(value = "orderType", required = false) String version) {
        return baseService.detail(orderId, version);
    }

    /**
     * 创建人列表
     *
     * @return 创建人列表
     */
    @ApiOperation("创建人")
    @PostMapping("/creators")
    public BaseResult<Page<SysUser>> creators(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.creators(reqVo);
    }

    @ApiOperation("跟单人列表")
    @PostMapping("/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.follower(reqVo);
    }

    /**
     * 协作人列表
     *
     * @return 协作人列表
     */
    @ApiOperation("协作人列表")
    @PostMapping("/cooperation")
    public BaseResult<Page<SysUser>> cooperation(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.cooperation(reqVo);
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("制单人列表")
    @PostMapping("/prepared")
    public BaseResult<Page<SysUser>> prepared(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.prepared(reqVo);
    }

    /**
     * 内销订单分析表列表漏斗-漏斗【制单人】
     *
     * @return 内销订单分析表列表漏斗-制单人
     */
    @ApiOperation("内销订单分析表列表漏斗-漏斗【制单人】")
    @PostMapping("/sale/funnel/prepared")
    public BaseResult<List<SysUser>> saleFunnelPrepared(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.saleFunnelPrepared(reqVo);
    }

    /**
     * 客户分管人漏斗
     *
     * @return 客户分管人漏斗
     */
    @ApiOperation("客户分管人漏斗")
    @PostMapping("/chargeUser")
    public BaseResult<Page<SysUser>> chargeUser(@RequestBody BizDomesticOrderBaseReqVo reqVo) {
        return baseService.chargeUser(reqVo);
    }

    /**
     * 新增数据
     *
     * @param addReqVo 实例对象
     * @return 订单主键id
     */
    @ApiOperation("新增内销订单")
    @PostMapping("/insert")
    @SysLog(value = "新增内销订单", logType = LogEnumType.INSERT)
    public BaseResult<Long> add(@Valid @RequestBody BizDomesticOrderAddReqVo addReqVo) {
        return baseService.prepareAdd(addReqVo, null);
    }


    /**
     * 修改内销订单
     *
     * @param orderAddReqVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改内销订单")
    @PostMapping("/edit")
    @SysLog(value = "修改内销订单", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@Valid @RequestBody BizDomesticOrderAddReqVo orderAddReqVo) {
        return baseService.edit(orderAddReqVo);
    }

    /**
     * 删除内销订单
     *
     * @param ids 需要删除的内销订单
     * @return 删除订单数
     */
    @ApiOperation("删除内销订单")
    @PostMapping("/del")
    @SysLog(value = "删除内销订单", logType = LogEnumType.DEL)
    public BaseResult<Integer> del(@RequestBody List<Long> ids) {
        return baseService.delBatch(ids);
    }

    /**
     * 提交
     *
     * @param approvalReqVo 提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("提交")
    @PostMapping("/submit")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<? extends Object> submit(@Validated({UpdateGroup.class}) @RequestBody BizOrderApprovalReqVo approvalReqVo) {
        return baseService.submit(approvalReqVo);
    }

    /**
     * 发起审核
     *
     * @param approvalReqVo 提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("发起审核")
    @PostMapping("/approve")
    @SysLog(value = "发起审核", logType = LogEnumType.UPDATE)
    public BaseResult<? extends Object> approve(@Validated({UpdateGroup.class}) @RequestBody BizOrderApprovalReqVo approvalReqVo) {
        return baseService.approve(approvalReqVo);
    }

    /**
     * 撤销审核
     *
     * @param id 内销订单主键id
     * @return 取消结果 true-成功 false-失败
     */
    @ApiOperation("撤销审核")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "撤销审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return baseService.cancel(id);
    }

    /**
     * 批量作废内销订单
     *
     * @param ids 订单id列表
     * @return 作废订单数
     */
    @ApiOperation("批量作废内销订单")
    @PostMapping("/nullify")
    @SysLog(value = "批量作废内销订单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> nullify(@RequestBody List<Long> ids) {
        return baseService.nullify(ids);
    }

    /**
     * 批量取消作废内销订单
     *
     * @param ids 订单id列表
     * @return 已过期的订单编码集合
     */
    @ApiOperation("批量取消作废内销订单")
    @PostMapping("/remove_nullify")
    @SysLog(value = "批量取消作废内销订单", logType = LogEnumType.UPDATE)
    public BaseResult<List<String>> removeNullify(@RequestBody List<Long> ids) {
        return baseService.removeNullify(ids);
    }

    /**
     * 内销订单-产品历史价查询
     *
     * @param id 产品历史价查询条件
     * @return 产品历史价
     */
    @ApiOperation("内销订单-产品历史价查询")
    @PostMapping("/history/price")
    public BaseResult<Page<BizDomesticOrderHistoryPriceRespVo>> getHistoryProductPrice(@RequestParam("id") Long id, @RequestBody PageVO pageVO) {
        return baseService.getHistoryProductPrice(id, pageVO);
    }


    /**
     * 唛头信息调整
     *
     * @param bizMarkEditVo 唛头信息修改
     * @return 是否更新成功
     */
    @ApiOperation("修改唛头信息")
    @PostMapping("/edit/mark")
    public BaseResult<Object> editMark(@RequestBody @Validated BizMarkEditVo bizMarkEditVo) {
        return baseService.editMark(bizMarkEditVo);
    }


    /**
     * 运输信息更新
     *
     * @return 是否更新成功
     */
    @ApiOperation("修改运输方案信息")
    @PostMapping("/edit/trans/plan")
    public BaseResult<Object> editTransPlan(@RequestBody @Validated BizOrderTransPlanEditVo transPlanEditVo) {
        return baseService.editTransPlan(transPlanEditVo);
    }

    /**
     * 内销订单导入
     *
     * @param file 文件
     * @return 导入结果
     */
    @ApiOperation("内销订单导入")
    @PostMapping("import")
    @SysLog(value = "内销订单导入", logType = LogEnumType.INSERT)
    public BaseResult<Object> excelImport(@RequestParam("file") MultipartFile file, HttpServletResponse response) {
        return importService.excelImport(file, response);
    }

    @ApiOperation("标记直发")
    @PostMapping("/mark/direct/shipment/{id}")
    @SysLog(value = "标记直发", logType = LogEnumType.UPDATE)
    public BaseResult<Object> markedDirectShipments(@PathVariable("id") Long id) {
        return baseService.markedDirectShipments(id);
    }

    @ApiOperation("取消标记直发")
    @PostMapping("/unflag/direct/shipment/{id}")
    @SysLog(value = "取消标记直发", logType = LogEnumType.UPDATE)
    public BaseResult<Object> unflagDirectShipments(@PathVariable("id") Long id) {
        return baseService.unflagDirectShipments(id);
    }

    @ApiOperation("内销订单协作人修改")
    @PostMapping("/update/coordinator")
    @SysLog(value = "内销订单协作人修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody BizDomesticOrderCoordinatorReqVo reqVo) {
        return baseService.updateBatchCoordinator(reqVo);
    }

    @PostMapping("/uploadFile")
    @ApiOperation(value = "内销订单-上传附件")
    @SysLog(value = "内销订单-上传附件", logType = LogEnumType.INSERT)
    public BaseResult<List<BizFileResp>> uploadFile(@RequestBody List<BizFileReq> fileReq) {
        return baseService.uploadFile(fileReq);
    }

    @PostMapping("/deleteFile")
    @ApiOperation(value = "内销订单-删除附件")
    @SysLog(value = "内销订单-删除附件", logType = LogEnumType.DEL)
    public BaseResult<String> deleteFile(@RequestBody List<BizFileReq> fileReq) {
        return baseService.deleteFile(fileReq);
    }
}
