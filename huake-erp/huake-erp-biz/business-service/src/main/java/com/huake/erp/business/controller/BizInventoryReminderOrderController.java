package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesListPageVo;
import com.huake.erp.business.service.BizInventoryReminderOrderService;
import com.huake.erp.business.vo.req.BizInventoryReminderOrderBatchEditReqVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderDetailVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageReqVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizInventoryReminderOrderSaveVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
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

import javax.annotation.Resource;
import java.util.List;

/**
 * 入库提醒单控制层
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Api(tags = "入库提醒单控制层")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inventory/reminder")
public class BizInventoryReminderOrderController {

    @Resource
    private BizInventoryReminderOrderService noticeOrderService;

    @Resource
    private BpCarrierArchivesService carrierArchivesService;

    /**
     * 分页查询入库提醒单列表
     *
     * @param reqVo 查询参数包装类
     * @return 入库提醒单列表
     */
    @ApiOperation("分页查询入库提醒单列表")
    @PostMapping("/page")
    public BaseResult<Page<BizInventoryReminderOrderPageRespVo>> findList(@RequestBody
                                                                          BizInventoryReminderOrderPageReqVo reqVo) {
        return noticeOrderService.findList(reqVo);
    }

    /**
     * 创建人列表
     *
     * @return 创建人列表
     */
    @ApiOperation("创建人列表")
    @PostMapping("/creators")
    public BaseResult<List<SysUser>> creators(@RequestBody BizInventoryReminderOrderPageReqVo reqVo) {
        return noticeOrderService.creators(reqVo);
    }

    /**
     * 供货商分管人列表
     *
     * @return 供货商分管人列表
     */
    @ApiOperation("供货商分管人列表")
    @PostMapping("/supplierChargeUser")
    public BaseResult<List<SysUser>> supplierChargeUser(@RequestBody BizInventoryReminderOrderPageReqVo reqVo) {
        return noticeOrderService.supplierChargeUser(reqVo);
    }

    /**
     * 制单人列表 prepare
     *
     * @return 制单人 列表
     */
    @ApiOperation("制单人列表")
    @PostMapping("/prepare")
    public BaseResult<List<SysUser>> prepare(@RequestBody BizInventoryReminderOrderPageReqVo reqVo) {
        return noticeOrderService.prepare(reqVo);
    }

    /**
     * 协作人列表
     *
     * @return 制单人 列表
     */
    @ApiOperation("协作人列表")
    @PostMapping("/cooperation")
    public BaseResult<List<SysUser>> cooperation(@RequestBody BizInventoryReminderOrderPageReqVo reqVo) {
        return noticeOrderService.cooperation(reqVo);
    }

    @ApiOperation("跟单人列表")
    @PostMapping("/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody BizInventoryReminderOrderPageReqVo reqVo) {
        return noticeOrderService.follower(reqVo);
    }
    /**
     * 接收人列表
     *
     * @return 接收人列表
     */
    @ApiOperation("接收人列表")
    @PostMapping("/recipients")
    public BaseResult<List<SysUser>> recipients(@RequestBody BizInventoryReminderOrderPageReqVo reqVo) {
        return noticeOrderService.recipients(reqVo);
    }

    /**
     * 获取入库提醒单详情
     *
     * @param noticeId 入库提醒单id
     * @return 获取入库提醒单对象
     */
    @ApiOperation("获取入库提醒单详情")
    @GetMapping("detail/{id}")
    public BaseResult<BizInventoryReminderOrderDetailVo> detail(@PathVariable("id") Long noticeId) {
        return noticeOrderService.detail(noticeId);
    }

    /**
     * 保存入库提醒单
     *
     * @param saveVo 实例对象
     * @return 是否成功
     */
    @ApiOperation("保存入库提醒单")
    @PostMapping("/save")
    @SysLog(value = "保存入库提醒单", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> save(@Validated @RequestBody BizInventoryReminderOrderSaveVo saveVo) {
        return noticeOrderService.upsert(saveVo);
    }

    /**
     * 提交入库提醒单(只能单个提交)
     *
     * @param approvalReqVo 提交入参对象
     * @return 是否成功
     */
    @ApiOperation("提交入库提醒单")
    @PostMapping("/submit")
    @SysLog(value = "提交入库提醒单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Validated @RequestBody BizInventoryReminderOrderSaveVo approvalReqVo) {
        return noticeOrderService.submit(approvalReqVo);
    }

    /**
     * 删除入库提醒单
     *
     * @param ids ids
     * @return 是否成功
     */
    @ApiOperation("删除入库提醒单")
    @PostMapping("/delete")
    @SysLog(value = "删除入库提醒单", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> ids) {
        return noticeOrderService.delete(ids);
    }

    /**
     * 生成入库提醒
     *
     * @param id
     * @return 结果
     */
    @ApiOperation("生成入库提醒单临时数据")
    @GetMapping("generateNotice")
    public BaseResult<BizInventoryReminderOrderDetailVo> generateNotice(@RequestParam Long id) {
        return noticeOrderService.generateNotice(id);
    }

    /**
     * 分页查询承运商列表
     *
     * @param bpCarrierArchivesReqVo 查询参数对象
     * @return 承运商列表
     */
    @ApiOperation("分页查询承运商列表")
    @PostMapping("/findList")
    public BaseResult<Page<BpCarrierArchivesListPageVo>> findList(
            @RequestBody BpCarrierArchivesReqVo bpCarrierArchivesReqVo) {
        bpCarrierArchivesReqVo.setCategoryId(NumberConstants.LONG_ZERO);
        bpCarrierArchivesReqVo.setOnlyMySelf(Boolean.FALSE);
        bpCarrierArchivesReqVo.setKeywordCarrier(bpCarrierArchivesReqVo.getKeyword());
        return carrierArchivesService.findList(bpCarrierArchivesReqVo);
    }

    /**
     * 采购订单生成入库提醒的校验
     *
     * @param id 文件
     * @return 结果
     */
    @ApiOperation("采购订单生成入库提醒的校验")
    @GetMapping("/checkNotice")
    public BaseResult<Boolean> checkNotice(@RequestParam Long id) {
        return noticeOrderService.checkNotice(id);
    }

    /**
     * 下次发布版本就能删除了，只是为了处理老数据 使用
     */
    @ApiOperation("下次发布版本就能删除了，只是为了处理老数据 使用")
    @GetMapping("/dataSyn")
    public BaseResult<Boolean> dataSyn() {
        return noticeOrderService.dataSyn();
    }

    /**
     * 批量修改入库提醒单协作人/制单人
     *
     * @param reqVo 批量修改入库提醒单协作人/制单人
     */
    @PostMapping("/batchEditCoop")
    @ApiOperation(value = "批量修改入库提醒单协作人")
    @SysLog(value = "批量修改入库提醒单协作人", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> batchEditCoop(@Validated @RequestBody BizInventoryReminderOrderBatchEditReqVo reqVo) {
        return noticeOrderService.batchEditCoop(reqVo);

    }

}
