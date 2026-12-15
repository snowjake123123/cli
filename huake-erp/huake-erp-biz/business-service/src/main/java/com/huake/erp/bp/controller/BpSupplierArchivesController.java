package com.huake.erp.bp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpArchiveCompletionRateService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.service.BpSupplierExportService;
import com.huake.erp.bp.service.BpSupplierImportService;
import com.huake.erp.bp.vo.req.BpBatchEditReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesInfoVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesUsedBySkuReqVo;
import com.huake.erp.bp.vo.req.BpSupplierEditDataVo;
import com.huake.erp.bp.vo.req.BpSupplierInfoReqVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesAllListVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesExtRespVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BusinessPartnerInsertRespVo;
import com.huake.erp.business.vo.req.inq.InqSupplierInquiryRecordReqVo;
import com.huake.erp.business.vo.resp.inq.InqSupplierInquiryRecordVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.req.PdSupplierReqVo;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.cache.annotation.CacheEvict;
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
import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * 供货商档案信息控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Api(tags = "供货商档案信息控制层")
@RestController
@RequestMapping(ApiUrlConstant.BP + "supplier/archives")
public class BpSupplierArchivesController {

    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private BpSupplierImportService supplierImportService;
    @Resource
    private BpSupplierExportService supplierExportService;
    @Resource
    private BpArchiveCompletionRateService completionRateService;
    @Resource
    private PdInfoSkuService skuService;

    @ApiOperation("供货商档案详情--询价记录(新)")
    @PostMapping("/inquiry_record/{supplierId}")
    public BaseResult<Page<InqSupplierInquiryRecordVo>> saleInquiryRecord(@PathVariable("supplierId") Long supplierId,
                                                                          @RequestBody InqSupplierInquiryRecordReqVo recordReqVo) {
        return supplierArchivesService.getInquiryRecord(supplierId, recordReqVo);
    }
    /**
     * 列表查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("pd/page")
    @ApiOperation(value = "关联产品分页")
    public BaseResult<Page<PdSkuPageVo>> getPdSupplierList(@RequestBody PdSupplierReqVo reqVo) {
        return BaseResult.ofSuccess(skuService.getPdSkuPage(reqVo));
    }

    @ApiOperation("自动设置完善率（全量）")
    @PostMapping("/auto/set/perfection/rate")
    public BaseResult<Object> completionRate() {
        completionRateService.supplierArchiveCompletionRate();
        return BaseResult.ofSuccess();
    }

    /**
     * 新增供货商档案信息
     *
     * @param bpSupplierArchivesInfoVo 供货商档案信息实体类
     * @return 是否成功
     */
    @ApiOperation("新增供货商档案信息")
    @PostMapping("/insert")
    @SysLog(value = "新增供货商档案信息", logType = LogEnumType.INSERT)
    public BaseResult<BusinessPartnerInsertRespVo> insert(
            @Validated @RequestBody BpSupplierArchivesInfoVo bpSupplierArchivesInfoVo) {
        return supplierArchivesService.save(bpSupplierArchivesInfoVo);
    }

    /**
     * 删除供货商档案信息(进入回收站)
     *
     * @param ids 供货商档案id
     * @return 是否成功
     */
    @ApiOperation("删除供货商档案信息")
    @PostMapping("/delete")
    @SysLog(value = "删除供货商档案信息", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@RequestBody List<Long> ids) {
        return supplierArchivesService.remove(ids);
    }

    /**
     * 修改供货商档案信息
     *
     * @param bpSupplierArchivesInfoVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改供货商档案信息")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改供货商档案信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id,
                                     @RequestBody BpSupplierArchivesInfoVo bpSupplierArchivesInfoVo) {
        BpSupplierEditDataVo editDataVo = bpSupplierArchivesInfoVo.getBpSupplierEditDataVo();
        editDataVo.setCountryPair(KeyValuePair.of(bpSupplierArchivesInfoVo.getSupplierArchivesDetailsVo().getCountryId(),
                bpSupplierArchivesInfoVo.getSupplierArchivesDetailsVo().getCountryName()));
        editDataVo.setPaymentTermsPair(KeyValuePair.of(bpSupplierArchivesInfoVo.getSupplierArchivesDetailsVo().getPaymentClause(), editDataVo.getPaymentTerms()));
        editDataVo.setOperateTypePair(KeyValuePair.of(bpSupplierArchivesInfoVo.getSupplierArchivesBaseVo().getOperateType(), editDataVo.getOperateTypeName()));
        return supplierArchivesService.edit(id, editDataVo,
                bpSupplierArchivesInfoVo);
    }

    /**
     * 分页查询供货商列表
     *
     * @param bpSupplierArchivesReqVo 查询参数对象
     * @return 供货商列表
     */
    @ApiOperation("分页查询供货商列表")
    @PostMapping("/list")
    public BaseResult<Page<BpSupplierArchivesListPageVo>> findList(
            @RequestBody BpSupplierArchivesReqVo bpSupplierArchivesReqVo) {
        return supplierArchivesService.findList(bpSupplierArchivesReqVo);
    }

    /**
     * 分页查询供货商列表
     *
     * @param bpSupplierArchivesReqVo 查询参数对象
     * @return 供货商列表
     */
    @ApiOperation("分页查询供货商列表-需要根据已被sku使用的类型来区分使用")
    @PostMapping("/list/used_by/sku")
    public BaseResult<Page<BpSupplierArchivesListPageVo>> findListUsedBySku(
            @RequestBody BpSupplierArchivesUsedBySkuReqVo bpSupplierArchivesReqVo) {
        return supplierArchivesService.findListUsedBySku(bpSupplierArchivesReqVo);
    }

    /**
     * 查询生产厂家
     */
    @ApiOperation("查询生产厂家")
    @GetMapping("/manufacturer")
    public BaseResult<BpSupplierArchivesBase> findManufacturer() {
        return supplierArchivesService.findManufacturer();
    }

    /**
     * 查询全部供货商列表
     *
     * @param bpSupplierArchivesReqVo 查询参数对象
     * @return 所有供货商列表
     */
    @ApiOperation("查询全部供货商列表")
    @PostMapping("/all")
    public BaseResult<List<BpSupplierArchivesListPageVo>> findAll(
            @RequestBody BpSupplierArchivesReqVo bpSupplierArchivesReqVo) {
        return supplierArchivesService.findAll(bpSupplierArchivesReqVo);
    }

    /**
     * 根据id查询供货商信息
     *
     * @param id 供货商id
     * @return 供货商信息
     */
    @ApiOperation("根据id查询供货商信息")
    @GetMapping("/get/{id}")
    public BaseResult<BpSupplierArchivesExtRespVo> findById(@PathVariable("id") Long id) {
        return supplierArchivesService.getById(id);
    }

    /**
     * 分页查询供货商及相关联系人
     *
     * @return 全部供货商
     */
    @ApiOperation("分页查询供货商及相关联系人")
    @PostMapping("/get/page")
    public BaseResult<Page<BpSupplierArchivesAllListVo>> findSupplierAndContact(
            @RequestBody BpSupplierArchivesReqVo reqVo) {
        return supplierArchivesService.findSupplierAndContact(reqVo);
    }

    /**
     * 供货商转采购订单
     *
     * @param reqVo 供货商转采购参数实体类
     * @return 是否成功
     */
    @ApiOperation("供货商转采购订单")
    @PostMapping("/add/purchase")
    @SysLog(value = "供货商转采购订单", logType = LogEnumType.INSERT)
    public BaseResult<Long> supplierToPurchase(@Validated @RequestBody BpSupplierInfoReqVo reqVo) {
        return supplierArchivesService.supplierToPurchase(reqVo);
    }

    /**
     * 查询回收站列表
     *
     * @param reqVo 查询参数对象
     * @return 供货商列表
     */
    @ApiOperation("查询回收站列表")
    @PostMapping("/list/recycle_bin")
    public BaseResult<Page<BpSupplierArchivesListPageVo>> findRecycleBinList(
            @RequestBody BpSupplierArchivesReqVo reqVo) {
        return supplierArchivesService.findRecycleBinList(reqVo);
    }

    /**
     * 查询供货商列表 含正常+回收站供货商
     *
     * @param reqVo 查询参数对象
     * @return 供货商列表
     */
    @ApiOperation("查询供货商列表")
    @PostMapping("/page/all")
    public BaseResult<Page<BpSupplierArchivesListPageVo>> findPageAllList(@RequestBody BpSupplierArchivesReqVo reqVo) {
        return supplierArchivesService.findPageAllList(reqVo);
    }

    /**
     * 清空回收站
     *
     * @return 是否成功
     */
    @ApiOperation("清空回收站")
    @PostMapping("/clear/recycle_bin")
    @SysLog(value = "清空回收站", logType = LogEnumType.DEL)
    public BaseResult<Object> clearRecycleBin() {
        return supplierArchivesService.clearRecycleBin();
    }

    /**
     * 恢复回收站
     *
     * @return 是否成功
     */
    @ApiOperation("恢复回收站")
    @PostMapping("/recover/recycle_bin")
    @SysLog(value = "恢复回收站", logType = LogEnumType.UPDATE)
    public BaseResult<Object> recoverRecycleBin(@RequestBody List<Long> ids) {
        return supplierArchivesService.recoverRecycleBin(ids);
    }

    /**
     * 导入
     *
     * @param file 导入文件
     * @return 是否成功
     */
    @ApiOperation("导入")
    @PostMapping("/import")
    @SysLog(value = "导入", logType = LogEnumType.INSERT)
    @CacheEvict(cacheNames = {"bp:supplier"}, allEntries = true)
    public BaseResult<Object> toChannel(@RequestParam("file") MultipartFile file) throws IOException {
        return supplierImportService.toChannel(file);
    }

    /**
     * 导出
     *
     * @param reqVo 查询条件
     * @return 导入结果
     */
    @ApiOperation("导出")
    @PostMapping("export")
    public BaseResult<Object> excelExport(@RequestBody BpSupplierArchivesReqVo reqVo, HttpServletResponse response) {
        return supplierExportService.export(reqVo, response);
    }

    /**
     * 睿贝数据导入
     *
     * @param file 导入文件
     * @return 是否成功
     */
    @ApiOperation("睿贝数据导入")
    @PostMapping("/rebee/import")
    @SysLog(value = "睿贝数据导入", logType = LogEnumType.INSERT)
    @CacheEvict(cacheNames = {"bp:supplier"}, allEntries = true)
    public BaseResult<Object> rebeeToChannel(@RequestParam("file") MultipartFile file,
                                             HttpServletResponse response) {
        return supplierImportService.rebeeToChannel(file, response);
    }

    /**
     * 详情权限校验
     *
     * @param id       供货商档案id
     * @param billType 单据类型（可选，如12=内销订单，13=出口订单，3=采购订单）
     * @param billId   单据ID（可选，订单主键）
     * @return 是否成功
     */
    @ApiOperation("详情权限校验")
    @PostMapping("/auth/check/detail/{id}")
    public BaseResult<Object> detailPermissionCheck(
            @PathVariable("id") Long id,
            @ApiParam("单据类型") @RequestParam(required = false) Integer billType,
            @ApiParam("单据ID") @RequestParam(required = false) Long billId) {
        return supplierArchivesService.detailPermissionCheck(id, billType, billId);
    }

    @ApiOperation("分管人漏斗")
    @PostMapping("/funnel/changeUser")
    public BaseResult<Set<UserIdName>> changeUserFunnel(@RequestBody BpSupplierArchivesReqVo bpSupplierArchivesReqVo) {
        return supplierArchivesService.changeUserFunnel(bpSupplierArchivesReqVo);
    }

    @ApiOperation("查询供货商数量")
    @PostMapping("/batch/edit/count")
    public BaseResult<Long> batchEditCount(@RequestBody BpSupplierArchivesReqVo bpSupplierArchivesReqVo) {
        return supplierArchivesService.batchEditCount(bpSupplierArchivesReqVo);
    }

    /**
     * 批量修改分类
     *
     * @param bpBatchEditReqVo 修改参数
     * @return 是否成功
     */
    @ApiOperation("批量修改字段")
    @PostMapping("/batch/edit")
    @SysLog(value = "批量修改字段", logType = LogEnumType.UPDATE)
    public BaseResult<Object> batchEdit(@RequestBody BpBatchEditReqVo bpBatchEditReqVo) {
        return supplierArchivesService.batchEdit(bpBatchEditReqVo);
    }

}
