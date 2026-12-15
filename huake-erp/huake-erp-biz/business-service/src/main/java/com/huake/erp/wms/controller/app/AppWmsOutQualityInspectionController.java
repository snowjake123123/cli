package com.huake.erp.wms.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.AppWmsOutQualityInspectionService;
import com.huake.erp.wms.vo.req.AppWmsOutQualityInspectionBaseEditVo;
import com.huake.erp.wms.vo.req.AppWmsOutQualityInspectionProductEditVo;
import com.huake.erp.wms.vo.resp.quality.AppWmsOutQualityInspectionDetailVo;
import com.huake.erp.wms.vo.resp.quality.AppWmsOutQualityInspectionPageRespVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionProductDetailVo;
import com.huake.erp.wms.vo.search.AppWmsOutQualityInspectionSearchVo;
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

/**
 * @author jiangzc
 * @since 2024-01-30
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS_APP + "out/inspection")
@Api(tags = "手机端-出库检验单")
public class AppWmsOutQualityInspectionController {

    @Resource
    private AppWmsOutQualityInspectionService appWmsOutQualityInspectionService;


    /**
     * 分页查询出库检验单
     *
     * @param pageVo 查询条件
     * @return 出库检验单分页信息
     */
    @PostMapping("page")
    @ApiOperation(value = "出库检验单-分页查询")
    public BaseResult<Page<AppWmsOutQualityInspectionPageRespVo>> appPage(@RequestBody AppWmsOutQualityInspectionSearchVo pageVo) {
        return appWmsOutQualityInspectionService.appPage(pageVo);
    }

    /**
     * 根据出库检验单id获取出库检验单
     *
     * @param inspectionId 出库检验单主键id
     * @return 出库检验单详细信息
     */
    @GetMapping("/detail/{inspectionId}")
    @ApiOperation(value = "出库检验单-根据出库检验单id获取出库检验单")
    public BaseResult<AppWmsOutQualityInspectionDetailVo> detail(@PathVariable("inspectionId") Long inspectionId) {
        return appWmsOutQualityInspectionService.detail(inspectionId);
    }

    /**
     * 出库检验单产品信息编辑
     *
     * @param id 产品信息详情
     * @return 是否编辑成功
     */
    @GetMapping("/product/detail/{id}")
    @ApiOperation(value = "出库检验单-产品信息详情")
    public BaseResult<WmsOutQualityInspectionProductDetailVo> productDetail(@PathVariable("id") Long id) {
        return appWmsOutQualityInspectionService.productDetail(id);
    }

    /**
     * 出库检验单编辑
     *
     * @param editVo 需要编辑的数据
     * @return 是否编辑成功
     */
    @PostMapping("/product/edit")
    @SysLog(value = "出库检验单-产品信息编辑", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "出库检验单-产品信息编辑")
    @Deprecated(since = "2.0", forRemoval = true)
    public BaseResult<Object> editProduct(@RequestBody @Validated AppWmsOutQualityInspectionProductEditVo editVo) {
        return appWmsOutQualityInspectionService.editProduct(editVo);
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
    public BaseResult<Object> edit(@RequestBody @Validated AppWmsOutQualityInspectionBaseEditVo editVo) {
        return appWmsOutQualityInspectionService.edit(editVo);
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
    public BaseResult<Object> submit(@RequestBody @Validated AppWmsOutQualityInspectionBaseEditVo editVo) {
        return appWmsOutQualityInspectionService.submit(editVo);
    }

}
