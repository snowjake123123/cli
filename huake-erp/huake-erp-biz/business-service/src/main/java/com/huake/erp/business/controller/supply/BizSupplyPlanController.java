package com.huake.erp.business.controller.supply;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.vo.req.supply.BizSupplyCoordinatorReqVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanEditVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanReqVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 供货计划单接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-04
 */
@Api(tags = "供货计划单接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "supply/plan")
public class BizSupplyPlanController {

    @Resource
    private BizSupplyPlanService supplyPlanService;

    /**
     * 分页查询
     *
     * @param reqVo 查询参数实体类
     * @return 分页列表数据
     */
    @ApiOperation("分页查询")
    @PostMapping("/page")
    public BaseResult<Page<BizSupplyPlanPageVo>> findList(@RequestBody BizSupplyPlanReqVo reqVo) {
        return supplyPlanService.findList(reqVo);
    }

    /**
     * 修改
     *
     * @param editVo 供货计划单信息
     * @return 是否成功
     */
    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    public BaseResult<Object> update(@PathVariable("id") Long id, @Validated(UpdateGroup.class) @RequestBody BizSupplyPlanEditVo editVo) {
        return supplyPlanService.edit(id, editVo);
    }

    /**
     * 查询详情
     *
     * @param id 供货计划单id
     * @return 供货计划单信息
     */
    @ApiOperation("查询详情")
    @PostMapping("/get/{id}")
    public BaseResult<BizSupplyPlanVo> findById(@PathVariable("id") Long id) {
        return supplyPlanService.findById(id);
    }

    /**
     * 审核
     *
     * @param id 供货计划单id
     * @return 是否成功
     */
    @ApiOperation("发起审核")
    @PostMapping("/approve/{id}")
    public BaseResult<Object> approve(@PathVariable("id") Long id, @Validated @RequestBody BizSupplyPlanEditVo editVo) {
        return supplyPlanService.approve(id, editVo);
    }

    /**
     * 查看页面发起审核
     *
     * @param id 供货计划单id
     * @return 是否成功
     */
    @ApiOperation("查看页面发起审核")
    @PostMapping("view/approve/{id}")
    public BaseResult<Object> viewApprove(@PathVariable Long id, @RequestParam(value = "instanceId") Long instanceId) {
        return supplyPlanService.viewApprove(id, instanceId);
    }

    /**
     * 取消审核
     *
     * @param id 供货计划单id
     * @return 是否成功
     */
    @ApiOperation("取消审核")
    @PostMapping("/cancel/{id}")
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return supplyPlanService.cancel(id);
    }

    /**
     * 提交
     *
     * @param id 供货计划单id
     * @return 是否成功
     */
    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    public BaseResult<Object> submit(@PathVariable("id") Long id, @Validated @RequestBody BizSupplyPlanEditVo editVo) {
        return supplyPlanService.submit(id, editVo);
    }

    /**
     * 查看页面提交
     *
     * @param id 供货计划单id
     * @return 是否成功
     */
    @ApiOperation("查看页面提交")
    @PostMapping("/view/submit/{id}")
    public BaseResult<Object> viewSubmit(@PathVariable Long id) {
        return supplyPlanService.viewSubmit(id);
    }

    @ApiOperation("校验是否具有提交的资格")
    @PostMapping("/submit/valid")
    public BaseResult<Object> validSubmit(@RequestBody List<Integer> stockUpList) {
        return supplyPlanService.validSubmit(stockUpList);
    }

    /**
     * 制单人漏斗
     */
    @ApiOperation("制单人漏斗")
    @PostMapping("/funnel/petitioner")
    public BaseResult<List<DownListVo>> petitionerFunnel(@RequestBody BizSupplyPlanReqVo reqVo) {
        return supplyPlanService.petitionerFunnel(reqVo);
    }

    /**
     * 创建人漏斗
     *
     * @return 创建人列表
     */
    @ApiOperation("创建人漏斗")
    @PostMapping("funnel/creator")
    public BaseResult<List<DownListVo>> funnelCreator(@RequestBody BizSupplyPlanReqVo reqVo) {
        return supplyPlanService.funnelCreator(reqVo);
    }

    @ApiOperation("跟单人列表")
    @PostMapping("/funnel/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody BizSupplyPlanReqVo reqVo) {
        return supplyPlanService.follower(reqVo);
    }

    /**
     * 协作人漏斗
     *
     * @return 协作人列表
     */
    @ApiOperation("协作人漏斗")
    @PostMapping("/funnel/cooperation")
    public BaseResult<List<DownListVo>> funnelCooperation(@RequestBody BizSupplyPlanReqVo reqVo) {
        return BaseResult.ofSuccess(supplyPlanService.funnelCooperation(reqVo));
    }

    @ApiOperation("供货计划单协调人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "供货计划单协调人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody BizSupplyCoordinatorReqVo reqVo) {
        return supplyPlanService.updateBatchCoordinator(reqVo);
    }

}
