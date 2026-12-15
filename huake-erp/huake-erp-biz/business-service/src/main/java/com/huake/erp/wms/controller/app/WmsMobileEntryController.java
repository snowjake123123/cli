package com.huake.erp.wms.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.vo.req.WmsEntryBaseReqVo;
import com.huake.erp.wms.vo.req.WmsEntryBaseUpsertVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryInfoVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryPageVo;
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
 * 手机端入库
 *
 * @author kimi
 * @since 2024-02-19
 **/
@RestController
@RequestMapping(ApiUrlConstant.WMS_APP + "entry")
@Api(tags = "手机端入库")
public class WmsMobileEntryController {
    @Resource
    private WmsEntryBaseService service;

    /**
     * 入库单分页列表
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "入库单分页列表")
    public BaseResult<Page<WmsEntryPageVo>> getAppPage(@RequestBody WmsEntryBaseReqVo reqVo) {
        return service.getAppPage(reqVo);
    }

    /**
     * 入库单详情
     *
     * @param id 筛选条件
     * @return 查询结果
     */
    @PostMapping("detail/{id}")
    @ApiOperation(value = "入库单详情")
    public BaseResult<WmsEntryInfoVo> getAppDetailProduct(@PathVariable("id") Long id) {
        return service.getInfo(id);
    }

    /**
     * 入库产品信息详情
     *
     * @param id 筛选条件
     * @return 查询结果
     */
    @PostMapping("detailProduct/{id}")
    @ApiOperation(value = "入库产品信息详情")
    public BaseResult<WmsEntryProduct> getAppDetail(@PathVariable("id") Long id) {
        return service.getProductDetail(id);
    }

    /**
     * 编辑入库单
     *
     * @param upsertVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑入库单")
    @SysLog(value = "编辑入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody WmsEntryBaseUpsertVo upsertVo) {
        return service.edit(upsertVo);
    }

    @PostMapping(value = "editProduct")
    @ApiOperation(value = "保存入库单产品")
    @SysLog(value = "保存入库单产品", logType = LogEnumType.UPDATE)
    public BaseResult<Object> editProduct(@RequestBody WmsEntryProduct product) {
        return service.updateProduct(product);
    }

    /**
     * 入库单提交审核
     *
     * @param upsertVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "submit")
    @ApiOperation(value = "入库单提交审核")
    @SysLog(value = "入库单提交审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody WmsEntryBaseUpsertVo upsertVo) {
        return service.submit(upsertVo);
    }

    /**
     * 送检
     *
     * @param upsertVo 入参
     * @return 是否成功
     */
    @PostMapping("/sendInspection")
    @ApiOperation("送检")
    @SysLog(value = "送检", logType = LogEnumType.UPDATE)
    public BaseResult<Object> sendInspection(@RequestBody @Validated WmsEntryBaseUpsertVo upsertVo) {
        return service.sendInspection(upsertVo);
    }
}
