package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.wms.entity.WmsInQualityInspection;
import com.huake.erp.wms.service.WmsInQualityInspectionService;
import com.huake.erp.wms.vo.req.WmsInQualityInspectionReqVo;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionProductVo;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionVo;
import com.huake.erp.wms.vo.search.WmsInQualityInspectionSearchVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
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
 * 入库检验单(WmsInQualityInspection)表控制层
 *
 * @author sunxk
 * @since 2023-04-03
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.WMS + "in/inspection")
@Api(tags = "入库检验单")
public class WmsInQualityInspectionController {

    @Resource
    private WmsInQualityInspectionService inQualityInspectionService;

    /**
     * 入库检验单分页列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "入库检验单分页列表")
    public BaseResult<Page<WmsInQualityInspection>> getPage(@RequestBody WmsInQualityInspectionSearchVo searchVo) {
        return inQualityInspectionService.getPage(searchVo);
    }

    /**
     * 制单人列表
     *
     * @return 查询结果
     */
    @PostMapping("getInspectorList")
    @ApiOperation(value = "制单人列表")
    public BaseResult<List<WmsInQualityInspection>> getInspectorList(
            @RequestBody WmsInQualityInspectionSearchVo searchVo) {
        return inQualityInspectionService.getInspectorList(searchVo);
    }

    /**
     * 源制单人列表
     *
     * @return 查询结果
     */
    @PostMapping("getSourceInspectorList")
    @ApiOperation(value = "源制单人列表")
    public BaseResult<List<WmsInQualityInspection>> getSourceInspectorList(
            @RequestBody WmsInQualityInspectionSearchVo searchVo) {
        return inQualityInspectionService.getSourceInspectorList(searchVo);
    }


    /**
     * 查询入库检验单详情
     *
     * @param inspectionId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{inspectionId}")
    @ApiOperation(value = "查询入库检验单详情")
    public BaseResult<WmsInQualityInspectionVo> queryById(@PathVariable("inspectionId") Long inspectionId) {
        return inQualityInspectionService.queryById(inspectionId);
    }

    /**
     * 查询入库检验单产品分页列表
     *
     * @param inspectionId 主键
     * @return 产品分页列表
     */
    @PostMapping("product/{inspectionId}")
    @ApiOperation(value = "查询入库检验单产品分页列表")
    public BaseResult<Page<WmsInQualityInspectionProductVo>> getInspectionProduct(
            @PathVariable("inspectionId") Long inspectionId, @RequestBody PageVO pageVO) {
        return inQualityInspectionService.getInspectionProductPage(inspectionId, pageVO);
    }


    /**
     * 编辑入库检验单
     *
     * @param inspectionReqVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit/{inspectionId}")
    @ApiOperation(value = "编辑入库检验单")
    @SysLog(value = "编辑入库检验单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@PathVariable("inspectionId") Long inspectionId,
                                   @RequestBody WmsInQualityInspectionReqVo inspectionReqVo) {
        return inQualityInspectionService.updateInQualityInspection(inspectionId, false, inspectionReqVo);
    }


    /**
     * 入库检验单提交审核
     *
     * @param inspectionReqVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "submit/{inspectionId}")
    @ApiOperation(value = "入库检验单提交审核")
    @SysLog(value = "入库检验单提交审核", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> submit(@PathVariable("inspectionId") Long inspectionId,
                                      @Validated @RequestBody WmsInQualityInspectionReqVo inspectionReqVo) {
        return inQualityInspectionService.submit(inspectionId, inspectionReqVo);
    }

    /**
     * 入库检验单取消提交
     *
     * @param inspectionId 入库检验单id
     * @return 编辑结果
     */
    @PostMapping(value = "cancel/{inspectionId}")
    @ApiOperation(value = "入库检验单取消提交")
    @SysLog(value = "入库检验单取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("inspectionId") Long inspectionId) {
        return inQualityInspectionService.cancel(inspectionId);
    }

}

