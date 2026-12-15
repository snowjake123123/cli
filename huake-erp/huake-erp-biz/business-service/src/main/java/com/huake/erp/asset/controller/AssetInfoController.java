package com.huake.erp.asset.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.print.AssetLabelPrintService;
import com.huake.erp.asset.service.AssetInfoImportService;
import com.huake.erp.asset.service.AssetInfoService;
import com.huake.erp.asset.vo.req.AssetCategoryCheckReqVo;
import com.huake.erp.asset.vo.req.AssetInfoPageVo;
import com.huake.erp.asset.vo.req.AssetInfoReqVo;
import com.huake.erp.asset.vo.req.AssetLabelPrintReqVo;
import com.huake.erp.asset.vo.resp.AssetInfoDisposeRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoEntryRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoListResp;
import com.huake.erp.asset.vo.resp.AssetInfoPurchaseRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoReceiveRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoResp;
import com.huake.erp.asset.vo.resp.AssetInfoReturnRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoStatisticsResp;
import com.huake.erp.asset.vo.resp.AssetLabelPrintFieldResp;
import com.huake.erp.asset.vo.resp.AssetLabelPrintTemplateResp;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysDept;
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
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.groups.Default;
import java.io.IOException;
import java.util.List;

/**
 * 资产档案 控制层
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@RestController
@Api(tags = "资产档案")
@RequestMapping(ApiUrlConstant.ASSET + "info")
public class AssetInfoController {

    @Resource
    private AssetInfoService assetInfoService;
    @Resource
    private AssetInfoImportService assetInfoImportService;
    @Resource
    private AssetLabelPrintService assetLabelPrintService;

    /**
     * 资产档案分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    @ApiOperation("资产档案分页")
    @PostMapping("page")
    public BaseResult<Page<AssetInfoListResp>> getAssetPage(@RequestBody AssetInfoPageVo pageVo) {
        return assetInfoService.getAssetPage(pageVo);
    }

    /**
     * 资产档案归属分类校验（领用/归还/处置单改分类后调用）
     *
     * @param reqVo 入参
     * @return true 通过，false 存在不匹配的档案
     */
    @ApiOperation("资产档案归属分类校验")
    @PostMapping("category/check")
    public BaseResult<Boolean> checkCategory(@RequestBody AssetCategoryCheckReqVo reqVo) {
        return assetInfoService.checkCategory(reqVo);
    }

    /**
     * 统计卡（与分页同一套条件）
     *
     * @param pageVo 入参
     * @return 统计结果
     */
    @ApiOperation("资产档案统计卡")
    @PostMapping("statistics")
    public BaseResult<AssetInfoStatisticsResp> statistics(@RequestBody AssetInfoPageVo pageVo) {
        return assetInfoService.statistics(pageVo);
    }

    /**
     * 动态漏斗-使用人
     *
     * @param pageVo 入参
     * @return 候选使用人
     */
    @ApiOperation("动态漏斗-使用人")
    @PostMapping("funnel/use_user")
    public BaseResult<Page<SysUser>> funnelUseUser(@RequestBody AssetInfoPageVo pageVo) {
        return assetInfoService.funnelUseUser(pageVo);
    }

    /**
     * 动态漏斗-使用部门
     *
     * @param pageVo 入参
     * @return 候选使用部门
     */
    @ApiOperation("动态漏斗-使用部门")
    @PostMapping("funnel/use_dept")
    public BaseResult<Page<SysDept>> funnelUseDept(@RequestBody AssetInfoPageVo pageVo) {
        return assetInfoService.funnelUseDept(pageVo);
    }

    /**
     * 动态漏斗-创建人
     *
     * @param pageVo 入参
     * @return 候选创建人
     */
    @ApiOperation("动态漏斗-创建人")
    @PostMapping("funnel/creator")
    public BaseResult<Page<SysUser>> funnelCreator(@RequestBody AssetInfoPageVo pageVo) {
        return assetInfoService.funnelCreator(pageVo);
    }

    /**
     * 动态漏斗-资产分类
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    @ApiOperation("动态漏斗-资产分类")
    @PostMapping("funnel/category")
    public BaseResult<Page<DownListVo>> funnelCategory(@RequestBody AssetInfoPageVo pageVo) {
        return assetInfoService.funnelCategory(pageVo);
    }

    /**
     * 动态漏斗-存放地点
     *
     * @param pageVo 入参
     * @return 候选地点
     */
    @ApiOperation("动态漏斗-存放地点")
    @PostMapping("funnel/location")
    public BaseResult<Page<String>> funnelLocation(@RequestBody AssetInfoPageVo pageVo) {
        return assetInfoService.funnelLocation(pageVo);
    }

    /**
     * 动态漏斗-供应商（按名称去重，「空」=未填写）
     *
     * @param pageVo 入参
     * @return 候选供应商名称
     */
    @ApiOperation("动态漏斗-供应商")
    @PostMapping("funnel/supplier")
    public BaseResult<Page<String>> funnelSupplier(@RequestBody AssetInfoPageVo pageVo) {
        return assetInfoService.funnelSupplier(pageVo);
    }

    /**
     * 资产档案详情
     *
     * @param assetId 主键
     * @return 详情
     */
    @ApiOperation("资产档案详情")
    @GetMapping("{assetId}")
    public BaseResult<AssetInfoResp> getAssetDetail(@PathVariable("assetId") Long assetId) {
        return assetInfoService.getAssetDetail(assetId);
    }

    /**
     * 采购记录页签（实时回溯来源采购单，最多 1 条）
     *
     * @param assetId 主键
     * @return 采购记录
     */
    @ApiOperation("档案采购记录")
    @GetMapping("{assetId}/purchaseRecord")
    public BaseResult<List<AssetInfoPurchaseRecordResp>> purchaseRecord(@PathVariable("assetId") Long assetId) {
        return assetInfoService.purchaseRecord(assetId);
    }

    /**
     * 入库记录页签（实时回溯来源入库单，最多 1 条）
     *
     * @param assetId 主键
     * @return 入库记录
     */
    @ApiOperation("档案入库记录")
    @GetMapping("{assetId}/entryRecord")
    public BaseResult<List<AssetInfoEntryRecordResp>> entryRecord(@PathVariable("assetId") Long assetId) {
        return assetInfoService.entryRecord(assetId);
    }

    /**
     * 领用记录页签（按明细回溯领用单，可多条）
     *
     * @param assetId 主键
     * @return 领用记录
     */
    @ApiOperation("档案领用记录")
    @GetMapping("{assetId}/receiveRecord")
    public BaseResult<List<AssetInfoReceiveRecordResp>> receiveRecord(@PathVariable("assetId") Long assetId) {
        return assetInfoService.receiveRecord(assetId);
    }

    /**
     * 归还记录页签（按明细回溯归还单，可多条）
     *
     * @param assetId 主键
     * @return 归还记录
     */
    @ApiOperation("档案归还记录")
    @GetMapping("{assetId}/returnRecord")
    public BaseResult<List<AssetInfoReturnRecordResp>> returnRecord(@PathVariable("assetId") Long assetId) {
        return assetInfoService.returnRecord(assetId);
    }

    /**
     * 处置记录页签（按明细回溯处置单，可多条）
     *
     * @param assetId 主键
     * @return 处置记录
     */
    @ApiOperation("档案处置记录")
    @GetMapping("{assetId}/disposeRecord")
    public BaseResult<List<AssetInfoDisposeRecordResp>> disposeRecord(@PathVariable("assetId") Long assetId) {
        return assetInfoService.disposeRecord(assetId);
    }

    /**
     * 新增资产档案
     *
     * @param reqVo 入参
     * @return 新增后的档案
     */
    @ApiOperation("新增资产档案")
    @PostMapping("insert")
    @SysLog(value = "新增资产档案", logType = LogEnumType.INSERT)
    public BaseResult<AssetInfoResp> insertAssetInfo(@RequestBody @Validated AssetInfoReqVo reqVo) {
        return assetInfoService.insertAssetInfo(reqVo);
    }

    /**
     * 修改资产档案
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @ApiOperation("修改资产档案")
    @PostMapping("update")
    @SysLog(value = "修改资产档案", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateAssetInfo(@RequestBody @Validated({Default.class, UpdateGroup.class}) AssetInfoReqVo reqVo) {
        return assetInfoService.updateAssetInfo(reqVo);
    }

    /**
     * 删除资产档案前置校验（勾选里存在无权访问的数据、由单据生成/被单据引用的档案、
     * 或状态不是在库/已处置的档案时返回对应错误码，前端据此提示）
     *
     * @param assetIdList 主键集合
     * @return 校验结果
     */
    @ApiOperation("删除资产档案前置校验")
    @PostMapping("delete/check")
    public BaseResult<Object> checkDelete(@RequestBody List<Long> assetIdList) {
        return assetInfoService.checkDelete(assetIdList);
    }

    /**
     * 删除资产档案（由采购单/入库单生成的、被领用单/归还单/处置单引用的、状态不是在库/已处置的档案禁止删除）
     *
     * @param assetIdList 主键集合
     * @return 删除条数
     */
    @ApiOperation("删除资产档案")
    @PostMapping("delete")
    @SysLog(value = "删除资产档案", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteAssetInfo(@RequestBody List<Long> assetIdList) {
        return assetInfoService.deleteAssetInfo(assetIdList);
    }

    /**
     * 导出资产档案（固定列，请求体与列表一致）
     *
     * @param pageVo   入参
     * @param response 响应流
     */
    @ApiOperation("导出资产档案")
    @PostMapping("export")
    public void exportAssetInfo(@RequestBody AssetInfoPageVo pageVo, HttpServletResponse response) {
        assetInfoService.exportAssetInfo(pageVo, response);
    }

    /**
     * 导入资产档案（异步 + 进度轮询，成功行照常入库、失败行进失败清单）
     *
     * @param file 导入文件
     * @return 进度对象
     */
    @ApiOperation("导入资产档案")
    @PostMapping("import")
    @SysLog(value = "导入资产档案", logType = LogEnumType.INSERT)
    public BaseResult<Object> importAssetInfo(@RequestParam("file") MultipartFile file) throws IOException {
        return assetInfoImportService.importAssetInfo(file);
    }

    /**
     * 标签打印 - 获取打印字段选项
     *
     * @return 字段选项列表
     */
    @ApiOperation("标签打印 - 获取打印字段选项")
    @GetMapping("label/print/fields")
    public BaseResult<List<AssetLabelPrintFieldResp>> getLabelPrintFields() {
        return assetLabelPrintService.getLabelPrintFields();
    }

    /**
     * 标签打印 - 获取打印模板数据
     *
     * @param reqVo 入参
     * @return 模板分页
     */
    @ApiOperation("标签打印 - 获取打印模板数据")
    @PostMapping("label/print/templates")
    public BaseResult<Page<AssetLabelPrintTemplateResp>> getLabelPrintTemplates(@Validated @RequestBody AssetLabelPrintReqVo reqVo) {
        return assetLabelPrintService.getLabelPrintTemplates(reqVo);
    }

    /**
     * 标签打印 - 下载PDF/预览打印
     *
     * @param reqVo    入参
     * @param response 响应流
     */
    @ApiOperation("标签打印 - 下载PDF/预览打印")
    @PostMapping("label/print/download/pdf")
    public void downloadLabelPdf(@Validated @RequestBody AssetLabelPrintReqVo reqVo, HttpServletResponse response) {
        assetLabelPrintService.downloadLabelPdf(reqVo, response);
    }
}
