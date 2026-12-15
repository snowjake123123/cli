package com.huake.erp.pm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.pm.service.PmOutsourcingIssueFunnelService;
import com.huake.erp.pm.service.PmOutsourcingIssueProcessService;
import com.huake.erp.pm.service.PmOutsourcingIssueService;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueBillWarehouseReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueUpsertVo;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueWarehouseReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssuePageRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingWarehouseRespVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiModelProperty;
import io.swagger.annotations.ApiOperation;
import org.simpleframework.xml.core.Validate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
* 委外发料单-基础信息 服务类
*
* @author heyangyang
* @since 2025-08-20
*/
@RestController
@Api(tags = "委外发料单管理")
@RequestMapping(ApiUrlConstant.PM + "outsourcing/issue")
public class PmOutsourcingIssueController {

    @Resource
    private PmOutsourcingIssueService pmOutsourcingIssueService;
    @Resource
    private PmOutsourcingIssueProcessService pmOutsourcingIssueProcessService;
    @Resource
    private PmOutsourcingIssueFunnelService pmOutsourcingIssueFunnelService;

    @ApiOperation("委外发料单-分页查询")
    @PostMapping("/page")
    @ApiModelProperty("委外发料单-分页查询")
    public BaseResult<Page<PmOutsourcingIssuePageRespVo>> page(@RequestBody PmOutsourcingIssueReqVo reqVo) {
        return pmOutsourcingIssueService.page(reqVo);
    }

    @ApiOperation("委外发料单-新增")
    @PostMapping("insert")
    @SysLog(value = "委外发料单-新增", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(@RequestBody @Validate PmOutsourcingIssueUpsertVo reqVo) {
        return pmOutsourcingIssueService.insert(reqVo);
    }

    @ApiOperation("委外发料单-详情数据获取")
    @PostMapping("detail/{issueId}")
    public BaseResult<PmOutsourcingIssueDetailRespVo> getDetail(@PathVariable Long issueId) {
        return pmOutsourcingIssueService.getDetail(issueId);
    }

    @ApiOperation("委外发料单-编辑")
    @PostMapping("edit")
    @SysLog(value = "委外发料单-编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@RequestBody @Validate PmOutsourcingIssueUpsertVo reqVo) {
        return pmOutsourcingIssueService.edit(reqVo);
    }

    @ApiOperation("删除委外发料单")
    @PostMapping("/delete")
    @SysLog(value = "删除委外发料单", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return pmOutsourcingIssueService.delete(ids);
    }

    @ApiOperation("提交委外发料单")
    @PostMapping("/submit")
    @SysLog(value = "提交委外发料单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> submit(@Validated @RequestBody PmOutsourcingIssueUpsertVo reqVo) {
        return pmOutsourcingIssueProcessService.submit(reqVo);
    }

    @ApiOperation("取消委外发料单")
    @PostMapping("/cancel/{issueId}")
    @SysLog(value = "取消委外发料单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("issueId") Long issueId) {
        return pmOutsourcingIssueProcessService.cancelSubmit(issueId);
    }

    @ApiOperation("委外发料单协作人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "委外发料单协作人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody PmOutsourcingIssueCoordinatorReqVo reqVo) {
        return pmOutsourcingIssueService.updateBatchCoordinator(reqVo);
    }

    /**
     * 查询委外发料物料在上游委外订单中的已分配仓库和仓位。
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的明细行。</p>
     *
     * @param reqVo 查询条件（委外发料单 ID + 物料行 ID）
     * @return 已分配仓库和仓位明细
     */
    @ApiOperation("查看产品仓库仓位信息")
    @PostMapping("warehouse")
    public BaseResult<PmOutsourcingWarehouseRespVo> queryPdInfoFromPosition(
            @Validated @RequestBody PmOutsourcingIssueWarehouseReqVo reqVo) {
        return pmOutsourcingIssueService.queryPdInfoFromPosition(reqVo.getIssueId(), reqVo.getMaterialId());
    }

    /**
     * 查询产品仓库仓位信息(下游单据使用)
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 同一 SKU 多条物料行的分配明细合并为一个页签。</p>
     *
     * @param reqVo 查询条件（下游单据订单 ID + 产品 ID）
     * @return 已分配仓库和仓位明细
     */
    @ApiOperation("查看产品仓库仓位信息(下游单据使用)")
    @PostMapping("warehouse/bill")
    public BaseResult<PmOutsourcingWarehouseRespVo> queryPdInfoPosition(
            @Validated @RequestBody PmOutsourcingIssueBillWarehouseReqVo reqVo) {
        return pmOutsourcingIssueService.queryPdInfoPosition(reqVo.getBillId(), reqVo.getSkuPdId());
    }

    @ApiOperation("制单人漏斗筛选")
    @PostMapping("/funnel/prepared")
    public BaseResult<List<SysUser>> funnelPrepared(@RequestBody PmOutsourcingIssueReqVo reqVo) {
        return pmOutsourcingIssueFunnelService.funnelPrepared(reqVo);
    }

    @ApiOperation("协作人漏斗")
    @PostMapping("/funnel/cooperation")
    public BaseResult<List<SysUser>> funnelCooperation(@RequestBody PmOutsourcingIssueReqVo reqVo) {
        return pmOutsourcingIssueFunnelService.funnelCooperation(reqVo);
    }

    @ApiOperation("委外制单人漏斗")
    @PostMapping("/funnel/source/prepared")
    public BaseResult<List<SysUser>> funnelSourcePrepared(@RequestBody PmOutsourcingIssueReqVo reqVo) {
        return pmOutsourcingIssueFunnelService.funnelSourcePrepared(reqVo);
    }

    @ApiOperation("委外部门漏斗")
    @PostMapping("/funnel/department")
    public BaseResult<List<SysDept>> funnelDepartment(@RequestBody PmOutsourcingIssueReqVo reqVo) {
        return pmOutsourcingIssueFunnelService.funnelDepartment(reqVo);
    }

    @ApiOperation("销售制单人漏斗")
    @PostMapping("/funnel/sale/prepared")
    public BaseResult<List<SysUser>> funnelSalePrepared(@RequestBody PmOutsourcingIssueReqVo reqVo) {
        return pmOutsourcingIssueFunnelService.funnelSalePrepared(reqVo);
    }

    @ApiOperation("创建人漏斗")
    @PostMapping("/funnel/creator")
    public BaseResult<List<SysUser>> funnelCreator(@RequestBody PmOutsourcingIssueReqVo reqVo) {
        return pmOutsourcingIssueFunnelService.funnelCreator(reqVo);
    }



}
