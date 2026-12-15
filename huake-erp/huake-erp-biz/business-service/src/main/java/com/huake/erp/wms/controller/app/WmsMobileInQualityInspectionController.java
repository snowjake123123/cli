package com.huake.erp.wms.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.WmsInQualityInspectionService;
import com.huake.erp.wms.vo.req.WmsAppInQualityInspectionDetailReqVo;
import com.huake.erp.wms.vo.resp.quality.WmsAppInQualityInspectionDetailRespVo;
import com.huake.erp.wms.vo.resp.quality.WmsAppInQualityInspectionPageRespVo;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionProductVo;
import com.huake.erp.wms.vo.search.WmsInQualityInspectionAppSearchVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 手机端入库检验
 *
 * @author kimi
 * @since 2024-02-19
 **/
@RestController
@RequestMapping(ApiUrlConstant.WMS_APP + "in/inspection")
@Api(tags = "手机端入库检验")
public class WmsMobileInQualityInspectionController {
    @Resource
    private WmsInQualityInspectionService service;

    /**
     * 入库检验单分页列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "入库检验单分页列表")
    public BaseResult<Page<WmsAppInQualityInspectionPageRespVo>> getAppPage(@RequestBody WmsInQualityInspectionAppSearchVo searchVo) {
        return service.getAppPage(searchVo);
    }

    /**
     * 入库检验单分页列表
     *
     * @param id 筛选条件
     * @return 查询结果
     */
    @PostMapping("detailProduct/{id}")
    @ApiOperation(value = "入库检验单产品信息详情")
    public BaseResult<WmsInQualityInspectionProductVo> getAppDetailProduct(@PathVariable("id") Long id) {
        return service.getAppDetailProduct(id);
    }

    /**
     * 入库检验单分页列表
     *
     * @param id 筛选条件
     * @return 查询结果
     */
    @PostMapping("detail/{id}")
    @ApiOperation(value = "入库检验单详情")
    public BaseResult<WmsAppInQualityInspectionDetailRespVo> getAppDetail(@PathVariable("id") Long id) {
        return service.getAppDetail(id);
    }

    /**
     * 编辑入库检验单
     *
     * @param inspectionVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit/{inspectionId}")
    @ApiOperation(value = "编辑入库检验单")
    @SysLog(value = "编辑入库检验单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@PathVariable("inspectionId") Long inspectionId,
                                   @RequestBody WmsAppInQualityInspectionDetailReqVo inspectionVo) {
        return service.updateApp(inspectionId, false, inspectionVo);
    }

    @PostMapping(value = "editProduct")
    @ApiOperation(value = "保存入库检验单产品")
    @SysLog(value = "保存入库检验单产品", logType = LogEnumType.UPDATE)
    public BaseResult<Object> editProduct(@RequestBody WmsInQualityInspectionProductVo product) {
        return service.updateProduct(product);
    }

    /**
     * 入库检验单提交审核
     *
     * @param inspectionVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "submit/{inspectionId}")
    @ApiOperation(value = "入库检验单提交审核")
    @SysLog(value = "入库检验单提交审核", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> submit(@PathVariable("inspectionId") Long inspectionId,
                                      @Validated @RequestBody WmsAppInQualityInspectionDetailReqVo inspectionVo) {
        return service.submitApp(inspectionId, inspectionVo);
    }
}
