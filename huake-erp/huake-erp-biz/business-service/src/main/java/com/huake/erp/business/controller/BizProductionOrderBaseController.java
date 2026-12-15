package com.huake.erp.business.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.service.BizOutsourcingDownstreamGenerateService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizProductionOrderGenerateService;
import com.huake.erp.business.service.BizPurchaseDownstreamGenerateService;
import com.huake.erp.business.vo.req.BizProductionOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizProductionOrderBatchEditReqVo;
import com.huake.erp.business.vo.req.BizProductionOrderPageReqVo;
import com.huake.erp.business.vo.req.BizProductionOrderUpdateVo;
import com.huake.erp.business.vo.req.BizProductionOrderWarehouseReqVo;
import com.huake.erp.business.vo.resp.BizProductionOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizProductionOrderDetailRespVo;
import com.huake.erp.file.vo.resp.FileFunnelVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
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
 * 生产任务单-基础信息(BizProductionOrderBase)表控制层
 *
 * @author jiangzc
 * @since 2023-04-04
 */

@RestController
@Api(tags = "生产任务单")
@RequestMapping(ApiUrlConstant.BIZ + "production")
public class BizProductionOrderBaseController {

    @Resource
    private BizProductionOrderBaseService bizProductionOrderBaseService;
    @Resource
    private BizProductionOrderGenerateService bizProductionOrderGenerateService;
    @Resource
    private BizPurchaseDownstreamGenerateService purchaseDownstreamGenerateService;
    @Resource
    private BizOutsourcingDownstreamGenerateService outsourcingDownstreamGenerateService;

    @PostMapping("/generate/purchase/{id}")
    @ApiOperation(value = "生产订单生成采购订单")
    @SysLog(value = "生产订单生成采购订单", logType = LogEnumType.INSERT)
    public BaseResult<List<Long>> generatePurchase(@PathVariable("id") Long id) {
        return purchaseDownstreamGenerateService.generateFromProduction(id);
    }

    @PostMapping("/generate/outsourcing/{id}")
    @ApiOperation(value = "生产订单生成委外订单")
    @SysLog(value = "生产订单生成委外订单", logType = LogEnumType.INSERT)
    public BaseResult<List<Long>> generateOutsourcing(@PathVariable("id") Long id) {
        return outsourcingDownstreamGenerateService.generateFromProduction(id);
    }

    /**
     * 列表查询
     *
     * @param bizProductionOrderBase 筛选条件
     * @return 查询结果
     */
    @PostMapping("/list")
    @ApiOperation(value = "查询生产任务单列表")
    public BaseResult<Page<BizProductionOrderBasePageVo>> getBizProductionOrderList(
            @RequestBody BizProductionOrderPageReqVo bizProductionOrderBase) {
        return bizProductionOrderBaseService.getBizProductionOrderList(bizProductionOrderBase);
    }

    /**
     * 查询生产任务单制单人
     *
     * @param bizProductionOrderBase 筛选条件
     * @return 查询结果
     */
    @PostMapping("/prepared")
    @ApiOperation(value = "查询生产任务单制单人")
    public BaseResult<List<SysUserListVo>> getPrepared(
            @RequestBody BizProductionOrderPageReqVo bizProductionOrderBase) {
        return bizProductionOrderBaseService.getPrepared(bizProductionOrderBase);
    }

    /**
     * 查询生产任务单协作人
     *
     * @param bizProductionOrderBase 筛选条件
     * @return 查询结果
     */
    @PostMapping("/cooperation")
    @ApiOperation(value = "查询生产任务单协作人")
    public BaseResult<List<SysUserListVo>> cooperation(
            @RequestBody BizProductionOrderPageReqVo bizProductionOrderBase) {
        return bizProductionOrderBaseService.cooperation(bizProductionOrderBase);
    }

    /**
     * 查询生产任务单创建人
     *
     * @param bizProductionOrderBase 筛选条件
     * @return 查询结果
     */
    @PostMapping("/creator")
    @ApiOperation(value = "查询生产任务单创建人")
    public BaseResult<List<SysUserListVo>> creator(
            @RequestBody BizProductionOrderPageReqVo bizProductionOrderBase) {
        return bizProductionOrderBaseService.creator(bizProductionOrderBase);
    }

    @PostMapping("/sale/prepared")
    @ApiOperation(value = "查询生产任务单销售单制单人")
    public BaseResult<List<SysUserListVo>> salePrepared(@RequestBody BizProductionOrderPageReqVo reqVo) {
        return bizProductionOrderBaseService.getSalePrepared(reqVo);
    }

    @PostMapping("/sale/type")
    @ApiOperation(value = "查询生产任务单销售单制单人")
    public BaseResult<List<FileFunnelVo>> saleType(@RequestBody BizProductionOrderPageReqVo reqVo) {
        return bizProductionOrderBaseService.saleType(reqVo);
    }

    @PostMapping("/dept")
    @ApiOperation(value = "查询生产任务单生产部门")
    public BaseResult<List<SysDept>> getDept(@RequestBody BizProductionOrderPageReqVo reqVo) {
        return bizProductionOrderBaseService.getDept(reqVo);
    }

    /**
     * 根据生产任务单id分页获取相关产品信息列表
     *
     * @param id     生产任务单id
     * @param pageVO 分页参数
     * @return 产品信息列表
     */
    @ApiOperation("根据生产任务单id获取相关产品信息列表")
    @PostMapping("/products/{id}")
    public BaseResult<Page<BizProductionOrderProduct>> findProductByOrderId(@PathVariable("id") Long id,
                                                                            @RequestBody PageVO pageVO) {
        return bizProductionOrderBaseService.findProductByOrderId(id, pageVO);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询生产任务单详情")
    public BaseResult<BizProductionOrderDetailRespVo> getBizProductionOrderBaseById(@PathVariable Long id) {
        return bizProductionOrderBaseService.getBizProductionOrderBaseById(id);
    }


    /**
     * 编辑数据
     *
     * @param bizProductionOrderBaseVo 实体
     * @return 编辑结果
     */
    @PostMapping("/insert")
    @ApiOperation(value = "新增生产任务单")
    @SysLog(value = "新增生产任务单", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(@RequestBody BizProductionOrderUpdateVo bizProductionOrderBaseVo) {
        return bizProductionOrderBaseService.insert(bizProductionOrderBaseVo);
    }


    /**
     * 编辑数据
     *
     * @param bizProductionOrderBaseVo 实体
     * @return 编辑结果
     */
    @PostMapping("/update")
    @ApiOperation(value = "修改生产任务单")
    @SysLog(value = "修改生产任务单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> update(@RequestBody @Validated({UpdateGroup.class}) BizProductionOrderUpdateVo bizProductionOrderBaseVo) {
        return bizProductionOrderBaseService.update(bizProductionOrderBaseVo, null);
    }


    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("/delete")
    @ApiOperation(value = "删除生产任务单")
    @SysLog(value = "删除生产任务单", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> idList) {
        return bizProductionOrderBaseService.delete(idList);
    }

    /**
     * 提交审核
     *
     * @param approvalReqVo 实体
     * @return 提交成功
     */
    @PostMapping("/submit")
    @ApiOperation(value = "生产任务单-提交审核")
    @SysLog(value = "生产任务单-提交审核", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> submit(@Validated @RequestBody BizProductionOrderApprovalReqVo approvalReqVo) {
        return bizProductionOrderBaseService.submit(approvalReqVo);
    }

    /**
     * 发起审核
     *
     * @param approvalReqVo 实体
     * @return 提交成功
     */
    @PostMapping("/approve")
    @ApiOperation(value = "生产任务单-发起审核")
    @SysLog(value = "生产任务单-发起审核", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> approve(@Validated @RequestBody BizProductionOrderApprovalReqVo approvalReqVo) {
        return bizProductionOrderBaseService.approve(approvalReqVo);
    }

    /**
     * 取消审核
     *
     * @param id 生产任务单主键id
     * @return true or false
     */
    @PostMapping("/cancel/{id}")
    @ApiOperation(value = "取消审核生产任务单")
    @SysLog(value = "取消审核生产任务单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return bizProductionOrderBaseService.cancel(id);
    }


    /**
     * 生产任务单导入
     *
     * @param file 文件
     * @return 导入结果
     */
    @ApiOperation("生产任务单导入")
    @PostMapping("import")
    public BaseResult<Object> excelImport(@RequestParam("file") MultipartFile file, HttpServletResponse response) {
        return bizProductionOrderBaseService.excelImport(file, response);
    }

    /**
     * 批量修改生产任务单协作人
     *
     * @param reqVo 批量修改生产任务单协作人
     */
    @PostMapping("/batchEditCoop")
    @ApiOperation(value = "批量修改生产任务单协作人")
    @SysLog(value = "批量修改生产任务单协作人", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> batchEditCoop(@Validated @RequestBody BizProductionOrderBatchEditReqVo reqVo) {
        return bizProductionOrderBaseService.batchEditCoop(reqVo);
    }

    @ApiOperation(value = "生产任务单-是否满足生成生产领料单")
    @PostMapping("/generate/requisition/{id}")
    public BaseResult<BizProductionOrderDetailRespVo> generateRequisition(@PathVariable("id") Long id) {
        return bizProductionOrderGenerateService.generateRequisition(id);
    }

    @ApiOperation(value = "生产任务单-是否满足生成退料入库单")
    @PostMapping("/generate/return/{id}")
    public BaseResult<Object> generateReturn(@PathVariable("id") Long id) {
        return bizProductionOrderGenerateService.checkGenerateReturn(id);
    }

    @ApiOperation(value = "选生产任务单")
    @PostMapping("/select/order")
    public BaseResult<List<BizProductionOrderBase>> selectOrder(@RequestBody BizProductionOrderPageReqVo reqVo) {
        return bizProductionOrderGenerateService.selectOrder(reqVo);
    }

    /**
     * 查看产品仓库仓位信息
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的明细行。</p>
     *
     * @param reqVo 查询条件（生产任务单 ID + 物料行 ID）
     * @return 仓库仓位信息
     */
    @ApiOperation("查看产品仓库仓位信息")
    @PostMapping("warehouse")
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(
            @Validated @RequestBody BizProductionOrderWarehouseReqVo reqVo) {
        return bizProductionOrderBaseService.queryPdInfoFromPosition(reqVo.getId(), reqVo.getMaterialId());
    }


    @ApiOperation(value = "生产订单是否可以生成采购订单")
    @PostMapping("/check/generate/purchase/{id}")
    public BaseResult<Boolean> checkGeneratePurchase(@PathVariable("id") Long id) {
        return bizProductionOrderGenerateService.checkGeneratePurchase(id);
    }

    @ApiOperation(value = "生产订单是否可以生成委外订单")
    @PostMapping("/check/generate/outsourcing/{id}")
    public BaseResult<Boolean> checkGenerateOutsourcing(@PathVariable("id") Long id) {
        return bizProductionOrderGenerateService.checkGenerateOutsourcing(id);
    }

}


