package com.huake.erp.pm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.service.PmOutsourcingPackingBaseService;
import com.huake.erp.pm.vo.req.PmOutsourcingGenerateReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingInitDataReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingPageReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingUpsertVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingWarehouseReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcePackingPageVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingDetailGenerateRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingWarehouseRespVo;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiModelProperty;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-21
 */
@RestController
@Api(tags = "委外拣配单管理")
@RequestMapping(ApiUrlConstant.PM + "outsourcing/packing")
public class FmOutsourcingPackingBaseController {

    @Resource
    private PmOutsourcingPackingBaseService pmOutsourcePackingBaseService;


    @ApiOperation("获取是否开启质检")
    @PostMapping("/getOutQualityParams")
    public BaseResult<Boolean> getOutQualityParams() {
        return BaseResult.ofSuccess(pmOutsourcePackingBaseService.getOutQualityParams());
    }

    @ApiOperation("获取分页列表")
    @PostMapping("page")
    public BaseResult<Page<PmOutsourcePackingPageVo>> page(@RequestBody PmOutsourcingPackingPageReqVo req) {
        return pmOutsourcePackingBaseService.getPage(req);
    }

    @ApiOperation("委外拣配单-制单人漏斗筛选")
    @PostMapping("/funnel/prepared")
    public BaseResult<List<SysUser>> funnelPrepared(@RequestBody PmOutsourcingPackingPageReqVo reqVo) {
        return pmOutsourcePackingBaseService.funnelPrepared(reqVo);
    }

    @ApiOperation("委外拣配单-协作人漏斗筛选")
    @PostMapping("/funnel/coordinator")
    public BaseResult<List<SysUser>> funnelCoordinator(@RequestBody PmOutsourcingPackingPageReqVo reqVo) {
        return pmOutsourcePackingBaseService.funnelCoordinator(reqVo);
    }

    @ApiOperation("发料单制单人漏斗筛选")
    @PostMapping("/funnel/source/prepared")
    public BaseResult<List<SysUser>> funnelSourcePrepared(@RequestBody PmOutsourcingPackingPageReqVo reqVo) {
        return pmOutsourcePackingBaseService.funnelSourcePrepared(reqVo);
    }


    @ApiOperation("委外拣配单-承运商漏斗筛选")
    @PostMapping("/funnel/outsourcing/department")
    public BaseResult<List<BpCarrierArchivesBase>> funnelOutsourcingCarrier(@RequestBody PmOutsourcingPackingPageReqVo reqVo) {
        return pmOutsourcePackingBaseService.funnelOutsourcingCarrier(reqVo);
    }


    @ApiOperation("委外拣配单-创建人漏斗筛选")
    @PostMapping("/funnel/creator")
    public BaseResult<List<SysUser>> funnelCreator(@RequestBody PmOutsourcingPackingPageReqVo reqVo) {
        return pmOutsourcePackingBaseService.funnelCreator(reqVo);
    }

    @ApiOperation("委外订单-详情")
    @GetMapping("detail/{orderId}")
    public BaseResult<PmOutsourcingPackingDetailRespVo> detail(@PathVariable("orderId") Long orderId) {
        return pmOutsourcePackingBaseService.detail(orderId);
    }

    /**
     * 查询委外拣配单产品已保存的仓库仓位批次分配。
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的明细行。</p>
     *
     * @param reqVo 查询条件
     * @return 只读仓库仓位批次明细
     */
    @ApiOperation("委外拣配单查看产品仓库仓位批次")
    @PostMapping("warehouse")
    public BaseResult<PmOutsourcingWarehouseRespVo> queryWarehouse(
            @Validated @RequestBody PmOutsourcingPackingWarehouseReqVo reqVo) {
        return pmOutsourcePackingBaseService.queryPdInfoFromPosition(reqVo.getPackingId(), reqVo.getMaterialId());
    }

    @ApiOperation("委外发料单-筛选列表")
    @PostMapping("/issueSelectList")
    @ApiModelProperty("委外发料单-筛选列表")
    public BaseResult<Page<PmOutsourcingIssue>> issueSelectList(@RequestBody PageVO reqVo) {
        return pmOutsourcePackingBaseService.issueSelectList(reqVo);
    }

    @ApiOperation("初始化信息")
    @PostMapping("init")
    public BaseResult<PmOutsourcingPackingDetailRespVo> initData(@RequestBody PmOutsourcingPackingInitDataReqVo reqVo) {
        return pmOutsourcePackingBaseService.initData(reqVo);
    }

    @ApiOperation("新增委外拣配单")
    @PostMapping("add")
    @SysLog(value = "新增委外拣配单", logType = LogEnumType.INSERT)
    public BaseResult<Long> insert(@RequestBody PmOutsourcingPackingUpsertVo updateReq) {
        return pmOutsourcePackingBaseService.insert(updateReq);
    }

    @ApiOperation("修改委外包装单")
    @PostMapping("update")
    @SysLog(value = "修改委外包装单", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@RequestBody PmOutsourcingPackingUpsertVo updateReq) {
        return pmOutsourcePackingBaseService.update(updateReq);
    }

    @ApiOperation("提交")
    @PostMapping("submit")
    @SysLog(value = "提交委外包装单", logType = LogEnumType.UPDATE)
    public BaseResult<Long> submit(@RequestBody PmOutsourcingPackingUpsertVo updateReq) {
        return pmOutsourcePackingBaseService.submit(updateReq);
    }

    @ApiOperation("取消提交")
    @PostMapping("/cancel/{orderId}")
    @SysLog(value = "取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("orderId") Long orderId) {
        return pmOutsourcePackingBaseService.cancelSubmit(orderId);
    }

    @ApiOperation("删除委外拣配单")
    @PostMapping("/check/delete")
    @SysLog(value = "删除委外拣配单", logType = LogEnumType.DEL)
    public BaseResult<Object> checkDelete(@RequestBody List<Long> ids) {
        return pmOutsourcePackingBaseService.checkDelete(ids);
    }

    @ApiOperation("删除委外拣配单")
    @PostMapping("/delete")
    @SysLog(value = "删除委外拣配单", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return pmOutsourcePackingBaseService.delete(ids);
    }

    @ApiOperation("送检")
    @PostMapping("inspection")
    @SysLog(value = "送检", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> inspection(@RequestBody List<Long> idList) {
        return pmOutsourcePackingBaseService.inspection(idList);
    }

    @PostMapping("/order")
    @ApiOperation("选单")
    public BaseResult<Page<PmOutsourcingPackingBase>> order(@RequestBody PageVO pageVO) {
        return pmOutsourcePackingBaseService.selectOrder(pageVO);
    }

    @ApiOperation("生成出库单校验")
    @PostMapping("generate/check/outbound")
    public BaseResult<PmOutsourcingPackingDetailGenerateRespVo> generateOutBoundCheck(@RequestBody PmOutsourcingGenerateReqVo reqVo) {
        return pmOutsourcePackingBaseService.generateOutBoundCheck(reqVo);
    }

    @ApiOperation("委外发料单协作人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "委外发料单协作人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody PmOutsourcingPackingCoordinatorReqVo reqVo) {
        return pmOutsourcePackingBaseService.updateBatchCoordinator(reqVo);
    }
}
