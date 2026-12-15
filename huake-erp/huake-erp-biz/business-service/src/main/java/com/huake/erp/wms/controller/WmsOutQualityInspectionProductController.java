package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.WmsOutQualityInspectionProductService;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionProductPageVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionProductDetailVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 出库检验单产品表 服务类
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS + "/out/inspection/product")
@Api(tags = "出库检验单产品")
public class WmsOutQualityInspectionProductController {

    @Resource
    private WmsOutQualityInspectionProductService wmsOutQualityInspectionProductService;

    /**
     * 根据出库检验单id获取出库检验单产品信息
     *
     * @param pageVo 分页数据条件
     * @return 分页的出库检验单产品信息
     */
    @PostMapping("page")
    @ApiOperation(value = "出库检验单-根据出库检验单id获取出库检验单产品信息-分页")
    public BaseResult<Page<WmsOutQualityInspectionProductDetailVo>> page(
            @RequestBody WmsOutQualityInspectionProductPageVo pageVo) {
        return wmsOutQualityInspectionProductService.pageProduct(pageVo);
    }

    /**
     * 根据出库检验单id获取出库检验单产品信息
     *
     * @param inspectionId 出库检验单id
     * @return 分页的出库检验单产品信息
     */
    @PostMapping("list/{inspectionId}")
    @ApiOperation(value = "出库检验单-根据出库检验单id获取出库检验单产品信息-不分页")
    public BaseResult<List<WmsOutQualityInspectionProductDetailVo>> list(@PathVariable Long inspectionId) {
        return wmsOutQualityInspectionProductService.listProduct(inspectionId);
    }


}
