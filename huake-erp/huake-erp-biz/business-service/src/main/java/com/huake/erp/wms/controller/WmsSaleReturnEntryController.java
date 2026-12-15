package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.service.WmsSaleReturnEntryService;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryBatchEditReqVo;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryReqVo;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryUpsertVo;
import com.huake.erp.wms.vo.resp.entry.WmsSaleReturnEntryInfoVo;
import com.huake.erp.wms.vo.resp.entry.WmsSaleReturnEntryPageVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 退货入库单控制层
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Api(tags = "退货入库单")
@RestController
@RequestMapping(ApiUrlConstant.WMS + "sale/return/entry")
@Slf4j
public class WmsSaleReturnEntryController {

    @Resource
    private WmsSaleReturnEntryService baseService;


    /**
     * 送检
     *
     * @param upsertVo 入参
     * @return 是否成功
     */
    @PostMapping("/sendInspection")
    @ApiOperation("送检")
    @SysLog(value = "送检", logType = LogEnumType.UPDATE)
    public BaseResult<Object> sendInspection(@RequestBody @Validated WmsSaleReturnEntryUpsertVo upsertVo) {
        return baseService.sendInspection(upsertVo);
    }


    /**
     * 获取是否开启质检
     *
     * @return true开启false否
     */
    @ApiOperation("获取是否开启质检")
    @PostMapping("/getInQualityParams")
    public BaseResult<Boolean> getInQualityParams() {
        return BaseResult.ofSuccess(baseService.getInQualityParams());
    }

    /**
     * 查询源制单人列表
     *
     * @return 详情
     */
    @ApiOperation("查询源制单人列表")
    @PostMapping("/sourceCreator")
    public BaseResult<Page<SysUserListVo>> getSourceCreate(
            @RequestBody WmsSaleReturnEntryReqVo reqVo) {
        return baseService.getSourceCreate(reqVo);
    }

    /**
     * 查询制单人列表
     *
     * @return 详情
     */
    @ApiOperation("查询制单人列表")
    @PostMapping("/prepared")
    public BaseResult<Page<SysUserListVo>> getPrepared(
            @RequestBody WmsSaleReturnEntryReqVo reqVo) {
        return baseService.getPrepared(reqVo);
    }

    @ApiOperation("查询协作人人列表")
    @PostMapping("/cooper")
    public BaseResult<Page<SysUserListVo>> cooper(
            @RequestBody WmsSaleReturnEntryReqVo reqVo) {
        return baseService.cooper(reqVo);
    }

    @ApiOperation("查询创建人列表")
    @PostMapping("/creator")
    public BaseResult<Page<SysUserListVo>> creator(
            @RequestBody WmsSaleReturnEntryReqVo reqVo) {
        return baseService.creator(reqVo);
    }

    @ApiOperation("分页查询退货入库单列表")
    @PostMapping("/page")
    public BaseResult<Page<WmsSaleReturnEntryPageVo>> page(@RequestBody WmsSaleReturnEntryReqVo reqVo) {
        return baseService.getPage(reqVo);
    }

    @ApiOperation("分页查询退货入库单列表(无数据权限)")
    @PostMapping("/pageNoPermission")
    public BaseResult<Page<WmsSaleReturnEntryPageVo>> pageNoPermission(@RequestBody WmsSaleReturnEntryReqVo reqVo) {
        return baseService.getPageNoPermission(reqVo);
    }

    /**
     * 分页查询退货入库单的产品信息
     *
     * @param id 退货入库单id
     * @return 退货入库单产品信息分页列表
     */
    @ApiOperation("分页查询退货入库单产品信息分页列表")
    @PostMapping("/productPage")
    public BaseResult<Page<WmsSaleReturnEntryProduct>> getProductPageByEntryId(@RequestParam("id") Long id, @RequestBody PageVO pageVO) {
        return baseService.getProductPage(id, pageVO);
    }

    /**
     * 获取退货入库单详情
     *
     * @param id 退货入库单id
     * @return 获取退货入库单对象
     */
    @ApiOperation("获取退货入库单详情")
    @GetMapping("detail/{id}")
    public BaseResult<WmsSaleReturnEntryInfoVo> detail(@PathVariable("id") Long id) {
        return baseService.getInfo(id);
    }

    /**
     * 修改退货入库单
     *
     * @param upsertVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改退货入库单")
    @PostMapping("/edit")
    @SysLog(value = "修改退货入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@Validated({UpdateGroup.class}) @RequestBody
                                     WmsSaleReturnEntryUpsertVo upsertVo) {
        return baseService.edit(upsertVo);
    }

    /**
     * 提交退货入库单(只能单个提交审核)
     *
     * @param upsertVo 退货入库单提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("提交退货入库单")
    @PostMapping("/submit")
    @SysLog(value = "提交退货入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Validated({SubmitGroup.class, UpdateGroup.class})
                                     @RequestBody WmsSaleReturnEntryUpsertVo upsertVo) {
        return baseService.submit(upsertVo);
    }

    /**
     * 取消提交退货入库单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @ApiOperation("取消提交退货入库单")
    @PostMapping("/countermandSubmit")
    @SysLog(value = "取消提交退货入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> countermandSubmit(@RequestParam("id") Long id) {
        return baseService.countermandSubmit(id);
    }

    @ApiOperation("协作人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "协作人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody WmsSaleReturnEntryBatchEditReqVo reqVo) {
        return baseService.updateBatchCoordinator(reqVo);
    }
}
