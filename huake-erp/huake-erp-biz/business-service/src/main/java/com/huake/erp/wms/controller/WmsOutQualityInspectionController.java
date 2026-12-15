package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import com.huake.erp.wms.service.WmsOutQualityInspectionService;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionBaseEditVo;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionViewSubmitReq;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionCreatorVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionDetailVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionPageRespVo;
import com.huake.erp.wms.vo.search.WmsOutQualityInspectionSearchVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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
 * 出库检验单 服务类
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS + "out/inspection")
@Api(tags = "出库检验单")
public class WmsOutQualityInspectionController {

    @Resource
    private WmsOutQualityInspectionService wmsOutQualityInspectionService;

    /**
     * 分页查询出库检验单 未完成
     *
     * @param pageVo 查询条件
     * @return 出库检验单分页信息
     */
    @PostMapping("page")
    @ApiOperation(value = "出库检验单-分页查询")
    public BaseResult<Page<WmsOutQualityInspectionPageRespVo>> page(
            @RequestBody WmsOutQualityInspectionSearchVo pageVo) {
        return wmsOutQualityInspectionService.page(pageVo);
    }

    /**
     * 根据出库检验单id获取出库检验单
     *
     * @param inspectionId 出库检验单主键id
     * @return 出库检验单详细信息
     */
    @GetMapping("/detail/{inspectionId}")
    @ApiOperation(value = "出库检验单-根据出库检验单id获取出库检验单")
    public BaseResult<WmsOutQualityInspectionDetailVo> detail(@PathVariable("inspectionId") Long inspectionId) {
        return wmsOutQualityInspectionService.detail(inspectionId);
    }

    /**
     * 获取制单人信息
     *
     * @return 制单人筛选信息
     */
    @GetMapping("/creator")
    @ApiOperation(value = "出库检验单-获取制单人信息")
    public BaseResult<List<WmsOutQualityInspectionCreatorVo>> creator() {
        return wmsOutQualityInspectionService.getCreator();
    }

    /**
     * 获取源制单人信息
     *
     * @return 源制单人筛选信息
     */
    @GetMapping("/source/producer")
    @ApiOperation(value = "出库检验单-获取源制单人信息")
    public BaseResult<List<WmsOutQualityInspectionCreatorVo>> sourceProducer() {
        return wmsOutQualityInspectionService.getSourceProducer();
    }

    /**
     * 出库检验单编辑
     *
     * @param editVo 需要编辑的数据
     * @return 是否编辑成功
     */
    @PostMapping("/edit")
    @SysLog(value = "出库检验单-出库检验单编辑", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "出库检验单-出库检验单编辑")
    public BaseResult<Object> edit(@RequestBody @Validated WmsOutQualityInspectionBaseEditVo editVo) {
        return wmsOutQualityInspectionService.edit(editVo, Boolean.FALSE);
    }

    /**
     * 提交审核
     *
     * @param editVo 需要提交的审核数据
     * @return 是否提交成功
     */
    @PostMapping("/submit")
    @SysLog(value = "出库检验单-提交出口检查单", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "出库检验单-提交出口检查单")
    public BaseResult<Object> submit(@RequestBody @Validated({ProcessSubmitGroup.class}) WmsOutQualityInspectionBaseEditVo editVo) {
        return wmsOutQualityInspectionService.submit(editVo);
    }

    /**
     * 查看页面提交
     *
     * @param editVo 需要提交的审核数据
     * @return 是否提交成功
     */
    @PostMapping("view/submit")
    @SysLog(value = "查看页面提交", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "查看页面提交")
    public BaseResult<Object> viewSubmit(@RequestBody WmsOutQualityInspectionViewSubmitReq editVo) {
        return wmsOutQualityInspectionService.viewSubmit(editVo);
    }

    /**
     * 出口检查单-取消提交
     *
     * @param inspectionId 出口订单-取消提交
     * @return 是否发起成功
     */
    @ApiOperation("出库检验单-取消提交")
    @PostMapping("/cancel/submit/{inspectionId}")
    @SysLog(value = "出库检验单-取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> processSubmit(@PathVariable("inspectionId") Long inspectionId) {
        return wmsOutQualityInspectionService.cancelSubmit(inspectionId);
    }

}
