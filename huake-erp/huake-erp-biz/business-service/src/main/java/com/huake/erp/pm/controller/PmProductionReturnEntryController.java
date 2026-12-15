package com.huake.erp.pm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.pm.service.PmProductionReturnEntryService;
import com.huake.erp.pm.vo.req.PmProductionReturnEntryBatchEditReqVo;
import com.huake.erp.pm.vo.req.PmProductionReturnEntryReqVo;
import com.huake.erp.pm.vo.req.PmProductionReturnEntryUpsertVo;
import com.huake.erp.pm.vo.req.PmProductionReturnableBatchReqVo;
import com.huake.erp.pm.vo.resp.PmProductionReturnEntryDetailVo;
import com.huake.erp.pm.vo.resp.PmProductionReturnEntryVo;
import com.huake.erp.pm.vo.resp.PmProductionReturnableBatchRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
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
 * 生产退料入库单(PmProductionEntry)表控制层
 *
 * @author kimi
 * @since 2025-07-10
 */
@RestController
@Api(tags = "退料入库单管理")
@RequestMapping(ApiUrlConstant.PM + "return/entry")
public class PmProductionReturnEntryController {
    /**
     * 服务对象
     */
    @Resource
    private PmProductionReturnEntryService productionReturnEntryService;


    /**
     * 查询源制单人列表
     *
     * @return 源制单人列表
     */
    @ApiOperation("查询源制单人列表")
    @PostMapping("/sourceCreator")
    public BaseResult<List<SysUserListVo>> getSourceCreator(@RequestBody PmProductionReturnEntryReqVo reqVo) {
        return BaseResult.ofSuccess(productionReturnEntryService.getSourceCreator(reqVo));
    }

    /**
     * 查询制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("查询制单人列表")
    @PostMapping("/prepared")
    public BaseResult<List<SysUserListVo>> getPrepared(@RequestBody PmProductionReturnEntryReqVo wmsProductionEntry) {
        return BaseResult.ofSuccess(productionReturnEntryService.getPrepared(wmsProductionEntry));
    }

    /**
     * 查询创建人列表
     *
     * @return 创建人列表
     */
    @ApiOperation("查询创建人列表")
    @PostMapping("/creator")
    public BaseResult<List<SysUserListVo>> getCreator(@RequestBody PmProductionReturnEntryReqVo wmsProductionEntry) {
        return BaseResult.ofSuccess(productionReturnEntryService.getCreator(wmsProductionEntry));
    }

    /**
     * 查询退料人列表
     *
     * @return 退料人列表
     */
    @ApiOperation("查询退料人列表")
    @PostMapping("/returner")
    public BaseResult<List<SysUserListVo>> getReturner(@RequestBody PmProductionReturnEntryReqVo wmsProductionEntry) {
        return BaseResult.ofSuccess(productionReturnEntryService.getReturner(wmsProductionEntry));
    }

    /**
     * 查询协作人列表
     *
     * @return 协作人列表
     */
    @ApiOperation("查询协作人列表")
    @PostMapping("/cooperation")
    public BaseResult<List<SysUserListVo>> getCooperation(@RequestBody PmProductionReturnEntryReqVo wmsProductionEntry) {
        return BaseResult.ofSuccess(productionReturnEntryService.getCooperation(wmsProductionEntry));
    }

    /**
     * 查询退料部门列表
     *
     * @return 退料部门列表
     */
    @ApiOperation("查询退料部门列表")
    @PostMapping("/dept")
    public BaseResult<List<DownListVo>> getDept(@RequestBody PmProductionReturnEntryReqVo wmsProductionEntry) {
        return BaseResult.ofSuccess(productionReturnEntryService.getDept(wmsProductionEntry));
    }

    /**
     * 列表查询
     *
     * @param wmsProductionEntry 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "查询生产退料入库单列表")
    public BaseResult<Page<PmProductionReturnEntryVo>> getPage(@RequestBody PmProductionReturnEntryReqVo wmsProductionEntry) {
        return productionReturnEntryService.getPage(wmsProductionEntry);
    }


    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询生产退料入库单详情")
    public BaseResult<PmProductionReturnEntryDetailVo> getDetail(@PathVariable("id") Long id) {
        return productionReturnEntryService.getDetail(id);
    }

    /**
     * 查询退料可选的原实际出库批次列表。
     *
     * @param request 查询参数
     * @return 可退批次列表
     */
    @PostMapping("/returnable-batches/list")
    @ApiOperation("查询退料可选的原实际出库批次列表")
    public BaseResult<List<PmProductionReturnableBatchRespVo>> returnableBatchList(
            @Valid @RequestBody PmProductionReturnableBatchReqVo request) {
        return productionReturnEntryService.returnableBatchList(request);
    }

    /**
     * 新增数据
     *
     * @param wmsProductionEntryVo 实体
     * @return 新增结果
     */
    @PostMapping("/add")
    @ApiOperation(value = "新增生产退料入库单")
    @SysLog(value = "新增生产退料入库单", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody PmProductionReturnEntryUpsertVo wmsProductionEntryVo) {
        return productionReturnEntryService.insert(wmsProductionEntryVo);
    }

    /**
     * 编辑数据
     *
     * @param wmsProductionEntryVo 实体
     * @return 编辑结果
     */
    @PostMapping("edit/{id}")
    @ApiOperation(value = "修改生产退料入库单")
    @SysLog(value = "修改生产退料入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@PathVariable("id") Long id, @Validated({UpdateGroup.class}) @RequestBody PmProductionReturnEntryUpsertVo wmsProductionEntryVo) {
        return productionReturnEntryService.edit(id, wmsProductionEntryVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("/delete")
    @ApiOperation(value = "删除生产退料入库单")
    @SysLog(value = "删除生产退料入库单", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> idList) {
        return productionReturnEntryService.delete(idList);
    }

    /**
     * 提交生产退料入库单(只能单个提交审核)
     *
     * @param upsertVo 生产退料入库单提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("提交生产退料入库单")
    @PostMapping("/submit")
    @SysLog(value = "提交生产退料入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Validated({SubmitGroup.class, UpdateGroup.class})
                                     @RequestBody PmProductionReturnEntryUpsertVo upsertVo) {
        return productionReturnEntryService.submit(upsertVo);
    }

    /**
     * 取消提交生产退料入库单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @ApiOperation("取消提交生产退料入库单")
    @PostMapping("/countermandSubmit")
    @SysLog(value = "取消提交生产退料入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> countermandSubmit(@RequestParam("id") Long id) {
        return productionReturnEntryService.countermandSubmit(id);
    }

    @ApiOperation("生产退料入库单变更协作人")
    @PostMapping("/update/coordinator")
    @SysLog(value = "生产退料入库单变更协作人", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@Validated @RequestBody PmProductionReturnEntryBatchEditReqVo reqVo) {
        return productionReturnEntryService.updateBatchCoordinator(reqVo);
    }

}

