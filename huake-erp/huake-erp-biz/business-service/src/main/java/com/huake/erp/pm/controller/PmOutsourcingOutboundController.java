package com.huake.erp.pm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.service.PmOutsourcingOutboundFunnelService;
import com.huake.erp.pm.service.PmOutsourcingOutboundProcessService;
import com.huake.erp.pm.service.PmOutsourcingOutboundService;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundPageReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundUpsertVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundWarehouseReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundDrawerVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundPageRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingWarehouseRespVo;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.simpleframework.xml.core.Validate;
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
 * 委外出库单-基础信息 服务类
 *
 * @author heyangyang
 * @since 2025-08-23
 */
@RestController
@Api(tags = "委外出库单管理")
@RequestMapping(ApiUrlConstant.PM + "outsourcing/outbound")
public class PmOutsourcingOutboundController {

    @Resource
    private PmOutsourcingOutboundService pmOutsourcingOutboundService;
    @Resource
    private PmOutsourcingOutboundProcessService pmOutsourcingOutboundProcessService;
    @Resource
    private PmOutsourcingOutboundFunnelService pmOutsourcingOutboundFunnelService;

    /**
     * 出库单生成物流结算单(开发用)
     *
     * @param billId 出库单id
     */
    @ApiOperation("出库单生成物流结算单(开发用)")
    @PostMapping("/outboundToSettlementByTest/{billId}")
    @SysLog(value = "出库单生成物流结算单(开发用)", logType = LogEnumType.UPDATE)
    public BaseResult<Object> outboundToSettlementByTest(@PathVariable("billId") Long billId) {
        return pmOutsourcingOutboundProcessService.outboundToSettlementTest(billId);
    }

    /**
     * 委外出库单分页列表查询(无数据权限)
     *
     * @param pageVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("pageNoPermission")
    @ApiOperation(value = "委外出库单分页列表查询(无数据权限)")
    public BaseResult<Page<PmOutsourcingOutbound>> getPageNoPermission(
            @RequestBody PmOutsourcingOutboundPageReqVo pageVO) {
        return this.pmOutsourcingOutboundService.getOutboundPageNoPermission(pageVO);
    }

    @ApiOperation("委外出库单-分页查询")
    @PostMapping("/page")
    public BaseResult<Page<PmOutsourcingOutboundPageRespVo>> page(@RequestBody PmOutsourcingOutboundPageReqVo pmOutsourcingOutboundPageReqVo) {
        return pmOutsourcingOutboundService.page(pmOutsourcingOutboundPageReqVo);
    }

    @ApiOperation("委外出库单-新增")
    @PostMapping("insert")
    @SysLog(value = "委外出库单-新增", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(@RequestBody @Validate PmOutsourcingOutboundUpsertVo reqVo) {
        return pmOutsourcingOutboundService.insert(reqVo);
    }

    @ApiOperation("委外出库单-详情数据获取")
    @PostMapping("detail/{outboundId}")
    public BaseResult<PmOutsourcingOutboundDetailRespVo> getDetail(@PathVariable Long outboundId) {
        return pmOutsourcingOutboundService.getDetail(outboundId);
    }

    /**
     * 查询委外出库单产品已保存的仓库仓位批次分配。
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的明细行。</p>
     *
     * @param reqVo 查询条件
     * @return 只读仓库仓位批次明细
     */
    @ApiOperation("委外出库单查看产品仓库仓位批次")
    @PostMapping("warehouse")
    public BaseResult<PmOutsourcingWarehouseRespVo> queryWarehouse(
            @Validated @RequestBody PmOutsourcingOutboundWarehouseReqVo reqVo) {
        return pmOutsourcingOutboundService.queryPdInfoFromPosition(reqVo.getOutboundId(), reqVo.getMaterialId());
    }

    @ApiOperation("委外出库单-编辑")
    @PostMapping("edit")
    @SysLog(value = "委外出库单-编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@RequestBody @Validate PmOutsourcingOutboundUpsertVo reqVo) {
        return pmOutsourcingOutboundService.edit(reqVo);
    }

    @ApiOperation("删除委外出库单")
    @PostMapping("/delete")
    @SysLog(value = "删除委外出库单", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> outboundIdList) {
        return pmOutsourcingOutboundService.delete(outboundIdList);
    }

    @ApiOperation("提交委外出库单")
    @PostMapping("/submit")
    @SysLog(value = "提交委外出库单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> submit(@RequestBody @Validate PmOutsourcingOutboundUpsertVo reqVo) {
        return pmOutsourcingOutboundProcessService.submit(reqVo);
    }

    @ApiOperation("取消委外出库单")
    @PostMapping("/cancel/{outboundId}")
    @SysLog(value = "取消委外出库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("outboundId") Long outboundId) {
        return pmOutsourcingOutboundProcessService.cancelSubmit(outboundId);
    }

    @ApiOperation("委外出库单协作人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "委外出库单协作人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody PmOutsourcingOutboundCoordinatorReqVo reqVo) {
        return pmOutsourcingOutboundService.updateBatchCoordinator(reqVo);
    }

    @ApiOperation("切换委外拣配获取委外出库单的运输方案信息")
    @GetMapping("/detail/trans/plan/{orderId}")
    public BaseResult<List<BizOrderTransPlanCard>> getTransPlanById(@PathVariable("orderId") Long orderId) {
        return pmOutsourcingOutboundService.getTransPlanById(orderId);
    }

    @GetMapping("drawer")
    @ApiOperation(value = "委外出库单的产品抽屉数据获取")
    public BaseResult<PmOutsourcingOutboundDrawerVo> getOutboundPdList(Long outboundId, Long materialId) {
        return this.pmOutsourcingOutboundService.getOutboundPdList(outboundId, materialId);
    }

    @ApiOperation("制单人漏斗筛选")
    @PostMapping("/funnel/prepared")
    public BaseResult<List<SysUser>> funnelPrepared(@RequestBody PmOutsourcingOutboundPageReqVo reqVo) {
        return pmOutsourcingOutboundFunnelService.funnelPrepared(reqVo);
    }

    @ApiOperation("协作人漏斗")
    @PostMapping("/funnel/cooperation")
    public BaseResult<List<SysUser>> funnelCooperation(@RequestBody PmOutsourcingOutboundPageReqVo reqVo) {
        return pmOutsourcingOutboundFunnelService.funnelCooperation(reqVo);
    }

    @ApiOperation("委外拣配制单人漏斗")
    @PostMapping("/funnel/source/prepared")
    public BaseResult<List<SysUser>> funnelSourcePrepared(@RequestBody PmOutsourcingOutboundPageReqVo reqVo) {
        return pmOutsourcingOutboundFunnelService.funnelSourcePrepared(reqVo);
    }

    @ApiOperation("销售制单人漏斗")
    @PostMapping("/funnel/sale/prepared")
    public BaseResult<List<SysUser>> funnelSalePrepared(@RequestBody PmOutsourcingOutboundPageReqVo reqVo) {
        return pmOutsourcingOutboundFunnelService.funnelSalePrepared(reqVo);
    }

    @ApiOperation("创建人漏斗")
    @PostMapping("/funnel/creator")
    public BaseResult<List<SysUser>> funnelCreator(@RequestBody PmOutsourcingOutboundPageReqVo reqVo) {
        return pmOutsourcingOutboundFunnelService.funnelCreator(reqVo);
    }

}
