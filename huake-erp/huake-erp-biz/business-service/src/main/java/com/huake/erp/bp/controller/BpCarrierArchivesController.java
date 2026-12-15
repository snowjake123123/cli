package com.huake.erp.bp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpCarrierExportService;
import com.huake.erp.bp.service.BpCarrierImportService;
import com.huake.erp.bp.vo.req.BpCarrierArchivesInfoVo;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpCarrierEditDataVo;
import com.huake.erp.bp.vo.req.BpCarrierRecordReqVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesExtRespVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpCarrierRecordRespVo;
import com.huake.erp.bp.vo.resp.BusinessPartnerInsertRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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
import java.util.List;

/**
 * 承运商档案信息控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Api(tags = "承运商档案信息控制层")
@RestController
@RequestMapping(ApiUrlConstant.BP + "carrier/archives")
public class BpCarrierArchivesController {

    @Resource
    private BpCarrierArchivesService carrierArchivesService;
    @Resource
    private BpCarrierImportService carrierImportService;
    @Resource
    private BpCarrierExportService carrierExportService;

    /**
     * 新增承运商档案信息
     *
     * @param bpCarrierArchivesInfoVo 承运商档案信息实体类
     * @return 是否成功
     */
    @ApiOperation("新增承运商档案信息")
    @PostMapping("/insert")
    @SysLog(value = "新增承运商档案信息", logType = LogEnumType.INSERT)
    public BaseResult<BusinessPartnerInsertRespVo> insert(
            @Validated @RequestBody BpCarrierArchivesInfoVo bpCarrierArchivesInfoVo) {
        return carrierArchivesService.save(bpCarrierArchivesInfoVo);
    }

    /**
     * 删除承运商档案信息
     *
     * @param idList 承运商档案id
     * @return 是否成功
     */
    @ApiOperation("删除承运商档案信息")
    @PostMapping("/delete")
    @SysLog(value = "删除承运商档案信息", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@RequestBody List<Long> idList) {
        return carrierArchivesService.remove(idList);
    }

    /**
     * 修改承运商档案信息
     *
     * @param bpCarrierArchivesInfoVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改承运商档案信息")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改承运商档案信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long carrierId,
                                     @RequestBody BpCarrierArchivesInfoVo bpCarrierArchivesInfoVo) {
        BpCarrierEditDataVo editDataVo = bpCarrierArchivesInfoVo.getBpCarrierEditDataVo();
        editDataVo.setCountryPair(KeyValuePair.of(bpCarrierArchivesInfoVo.getCarrierArchivesDetailsVo().getCountryId(),
                bpCarrierArchivesInfoVo.getCarrierArchivesDetailsVo().getCountryName()));
        editDataVo.setPaymentTermsPair(KeyValuePair.of(bpCarrierArchivesInfoVo.getCarrierArchivesDetailsVo().getPaymentClause(), editDataVo.getPaymentTerms()));
        return carrierArchivesService.edit(bpCarrierArchivesInfoVo, editDataVo, carrierId);
    }

    /**
     * 分页查询承运商列表
     *
     * @param bpCarrierArchivesReqVo 查询参数对象
     * @return 承运商列表
     */
    @ApiOperation("分页查询承运商列表")
    @PostMapping("/list")
    public BaseResult<Page<BpCarrierArchivesListPageVo>> findList(
            @RequestBody BpCarrierArchivesReqVo bpCarrierArchivesReqVo) {
        return carrierArchivesService.findList(bpCarrierArchivesReqVo);
    }

    /**
     * 查询全部承运商列表
     *
     * @param bpCarrierArchivesReqVo 查询参数对象
     * @return 所有承运商列表
     */
    @ApiOperation("查询全部承运商列表")
    @PostMapping("/all")
    public BaseResult<List<BpCarrierArchivesListPageVo>> findAll(
            @RequestBody BpCarrierArchivesReqVo bpCarrierArchivesReqVo) {
        return carrierArchivesService.findAll(bpCarrierArchivesReqVo);
    }

    /**
     * 根据id查询承运商信息
     *
     * @param id 承运商id
     * @return 承运商信息
     */
    @ApiOperation("根据id查询承运商信息")
    @GetMapping("/get/{id}")
    public BaseResult<BpCarrierArchivesExtRespVo> findById(@PathVariable("id") Long id) {
        return carrierArchivesService.getById(id);
    }

    /**
     * 根据承运商id集合获取承运商信息集合
     *
     * @param ids 承运商id集合
     * @return 承运商信息集合
     */
    @ApiOperation("根据承运商id集合获取承运商信息集合")
    @PostMapping("/query/list")
    public BaseResult<List<BpCarrierArchivesBase>> findByIds(@RequestBody List<Long> ids) {
        return carrierArchivesService.findByIds(ids);
    }

    /**
     * 承运记录列表
     *
     * @param reqVo 请求参数
     * @return 承运记录列表
     */
    @ApiOperation("承运记录列表")
    @PostMapping("/record_list")
    public BaseResult<Page<BpCarrierRecordRespVo>> listCarrierRecord(@RequestBody BpCarrierRecordReqVo reqVo) {
        return carrierArchivesService.listCarrierRecord(reqVo);
    }

    /**
     * 承运记录列表
     *
     * @param reqVo 请求参数
     * @return 承运记录列表
     */
    @ApiOperation("承运记录列表-结算类型")
    @PostMapping("/record_list/funnel/settlement_type")
    public BaseResult<Page<DownListVo>> settlementTypeFunnel(@RequestBody BpCarrierRecordReqVo reqVo) {
        return carrierArchivesService.settlementTypeFunnel(reqVo);
    }

    /**
     * 查询回收站列表
     *
     * @param reqVo 查询参数对象
     * @return 承运商列表
     */
    @ApiOperation("查询回收站列表")
    @PostMapping("/list/recycle_bin")
    public BaseResult<Page<BpCarrierArchivesListPageVo>> findRecycleBinList(
            @RequestBody BpCarrierArchivesReqVo reqVo) {
        return carrierArchivesService.findRecycleBinList(reqVo);
    }

    /**
     * 查询承运商列表 含正常+回收站承运商
     *
     * @param reqVo 查询参数对象
     * @return 承运商列表
     */
    @ApiOperation("查询承运商列表")
    @PostMapping("/page/all")
    public BaseResult<Page<BpCarrierArchivesListPageVo>> findPageAllList(@RequestBody BpCarrierArchivesReqVo reqVo) {
        return carrierArchivesService.findPageAllList(reqVo);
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
        return carrierArchivesService.clearRecycleBin();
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
        return carrierArchivesService.recoverRecycleBin(ids);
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
    @CacheEvict(cacheNames = {"bp:carrier"}, allEntries = true)
    public BaseResult<Object> toChannel(@RequestParam("file") MultipartFile file, HttpServletResponse response) {
        return carrierImportService.toChannel(file, response);
    }

    /**
     * 导出
     *
     * @param reqVo 查询条件
     * @return 导入结果
     */
    @ApiOperation("导出")
    @PostMapping("export")
    public BaseResult<Object> excelExport(@RequestBody BpCarrierArchivesReqVo reqVo, HttpServletResponse response) {
        return carrierExportService.export(reqVo, response);
    }

    /**
     * 详情权限校验
     *
     * @param id 承运商id
     * @return 是否成功
     */
    @ApiOperation("详情权限校验")
    @PostMapping("/auth/check/detail/{id}")
    public BaseResult<Object> detailPermissionCheck(@PathVariable("id") Long id) {
        return carrierArchivesService.detailPermissionCheck(id);
    }

}
