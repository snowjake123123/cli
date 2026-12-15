package com.huake.erp.pm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryService;
import com.huake.erp.pm.vo.req.PmOutsourcingEntryBatchEditReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingEntryReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingEntryUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingEntryDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingEntryPageRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.vo.req.WmsOrderProductSelVo;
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

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 委外入库单基础信息表(PmOutsourcingEntry)表控制层
 *
 * @author kimi
 * @since 2025-08-01
 */
@RestController
@Api(tags = "委外入库单基础信息表管理")
@RequestMapping(ApiUrlConstant.PM + "outsourcing/entry")
public class PmOutSourcingEntryController {
    /**
     * 服务对象
     */
    @Resource
    private PmOutsourcingEntryService pmOutsourcingEntryService;

    /**
     * 选单
     *
     * @return 选单列表
     */
    @GetMapping("/order/check")
    @ApiOperation("选单校验")
    public BaseResult<Object> orderCheck(@RequestParam(value = "orderId") Long orderId) {
        return pmOutsourcingEntryService.orderCheck(orderId);
    }

    /**
     * 选产品
     *
     * @param selVo 委外入库单选产品查询入参
     * @return 选产品
     */
    @PostMapping("/selectPd")
    @ApiOperation("选产品")
    public BaseResult<Page<PmOutsourcingEntryProduct>> selectPd(@RequestBody WmsOrderProductSelVo selVo) {
        return BaseResult.ofSuccess(pmOutsourcingEntryService.selectPd(selVo));
    }

    /**
     * 送检
     *
     * @param upsertVo 入参
     * @return 是否成功
     */
    @PostMapping("/inspection")
    @ApiOperation("送检")
    @SysLog(value = "送检", logType = LogEnumType.UPDATE)
    public BaseResult<Object> sendInspection(@RequestBody @Validated PmOutsourcingEntryUpsertVo upsertVo) {
        return pmOutsourcingEntryService.sendInspection(upsertVo);
    }

    /**
     * 获取是否开启质检
     *
     * @return true开启false否
     */
    @ApiOperation("获取是否开启质检")
    @PostMapping("/inQualityParams")
    public BaseResult<Boolean> getInQualityParams() {
        return BaseResult.ofSuccess(pmOutsourcingEntryService.getInQualityParams());
    }

    /**
     * 查询源制单人列表
     *
     * @return 详情
     */
    @ApiOperation("查询源制单人列表")
    @PostMapping("/sourceCreator")
    public BaseResult<List<SysUserListVo>> getSourceCreate(
            @RequestBody PmOutsourcingEntryReqVo pmOutsourcingEntryReqVo) {
        return pmOutsourcingEntryService.getSourceCreate(pmOutsourcingEntryReqVo);
    }

    /**
     * 查询制单人列表
     *
     * @return 详情
     */
    @ApiOperation("查询制单人列表")
    @PostMapping("/prepared")
    public BaseResult<List<SysUserListVo>> getPrepared(
            @RequestBody PmOutsourcingEntryReqVo pmOutsourcingEntryReqVo) {
        return pmOutsourcingEntryService.getPrepared(pmOutsourcingEntryReqVo);
    }

    @ApiOperation("查询协作人人列表")
    @PostMapping("/cooper")
    public BaseResult<List<SysUserListVo>> cooper(
            @RequestBody PmOutsourcingEntryReqVo pmOutsourcingEntryReqVo) {
        return pmOutsourcingEntryService.cooper(pmOutsourcingEntryReqVo);
    }

    @ApiOperation("查询创建人列表")
    @PostMapping("/creator")
    public BaseResult<List<SysUserListVo>> creator(
            @RequestBody PmOutsourcingEntryReqVo pmOutsourcingEntryReqVo) {
        return pmOutsourcingEntryService.creator(pmOutsourcingEntryReqVo);
    }

    /**
     * 列表查询
     *
     * @param pmOutsourcingEntryReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询委外入库单基础信息表列表")
    @SysLog(value = "查询委外入库单基础信息表列表", logType = LogEnumType.QUERY)
    public BaseResult<Page<PmOutsourcingEntryPageRespVo>> getWmsProductionEntryList(
            @RequestBody PmOutsourcingEntryReqVo pmOutsourcingEntryReqVo) {
        return pmOutsourcingEntryService.getOutsourcingEntryByList(pmOutsourcingEntryReqVo);
    }

    /**
     * 分页查询委外入库单的产品信息
     *
     * @param id 入库单id
     * @return 委外入库单产品信息分页列表
     */
    @ApiOperation("分页查询委外入库单产品信息分页列表")
    @PostMapping("/productPage/{id}")
    public BaseResult<Page<PmOutsourcingEntryProduct>> getProductPageByEntryId(
            @PathVariable("id") Long id, @RequestBody PageVO pageVO) {
        return pmOutsourcingEntryService.getProductPage(id, pageVO);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("/{id}")
    @ApiOperation(value = "查询委外入库单基础信息表详情")
    @SysLog(value = "查询委外入库单基础信息表详情", logType = LogEnumType.QUERY)
    public BaseResult<PmOutsourcingEntryDetailRespVo> getInfo(@PathVariable("id") Long id) {
        return pmOutsourcingEntryService.getInfo(id);
    }

    /**
     * 新增数据
     *
     * @param pmOutsourcingEntryReqVoVo 实体
     * @return 新增结果
     */
    @PostMapping("/add")
    @ApiOperation(value = "新增委外入库单基础信息表")
    @SysLog(value = "新增委外入库单基础信息表", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody PmOutsourcingEntryUpsertVo pmOutsourcingEntryReqVoVo) {
        return pmOutsourcingEntryService.add(pmOutsourcingEntryReqVoVo, pmOutsourcingEntryReqVoVo.getEntry().getSource());
    }

    /**
     * 编辑数据
     *
     * @param pmOutsourcingEntryReqVoVo 实体
     * @return 编辑结果
     */
    @PostMapping("edit/{id}")
    @ApiOperation(value = "修改委外入库单基础信息表")
    @SysLog(value = "修改委外入库单基础信息表", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@PathVariable("id") Long id, @Validated({UpdateGroup.class})
    @RequestBody PmOutsourcingEntryUpsertVo pmOutsourcingEntryReqVoVo) {
        return pmOutsourcingEntryService.edit(id, pmOutsourcingEntryReqVoVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("/delete")
    @ApiOperation(value = "删除委外入库单基础信息表")
    @SysLog(value = "删除委外入库单基础信息表", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> idList) {
        return pmOutsourcingEntryService.delete(idList);
    }

    /**
     * 提交委外入库单(只能单个提交审核)
     *
     * @param upsertVo 委外入库单提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("提交委外入库单")
    @PostMapping("/submit")
    @SysLog(value = "提交委外入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Validated({SubmitGroup.class, UpdateGroup.class})
                                     @RequestBody PmOutsourcingEntryUpsertVo upsertVo) {
        return pmOutsourcingEntryService.submit(upsertVo);
    }

    /**
     * 取消提交委外入库单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @ApiOperation("取消提交委外入库单")
    @PostMapping("/countermandSubmit")
    @SysLog(value = "取消提交委外入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> countermandSubmit(@RequestParam("id") Long id) {
        return pmOutsourcingEntryService.countermandSubmit(id);
    }


    @ApiOperation("委外订单协作人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "委外订单协作人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody PmOutsourcingEntryBatchEditReqVo reqVo) {
        return pmOutsourcingEntryService.updateBatchCoordinator(reqVo);
    }
}

