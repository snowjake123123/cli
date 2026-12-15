package com.huake.erp.bp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpDealingsExportService;
import com.huake.erp.bp.service.BpDealingsImportService;
import com.huake.erp.bp.vo.req.BpDealingEditDataVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesInfoVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesExtRespVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BusinessPartnerInsertRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.response.BaseResult;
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
 * 服务商档案信息控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-03
 */
@Api(tags = "服务商档案信息控制层")
@RestController
@RequestMapping(ApiUrlConstant.BP + "dealings/archives")
public class BpDealingsArchivesController {

    @Resource
    private BpDealingsArchivesService dealingsArchivesService;
    @Resource
    private BpDealingsImportService dealingsImportService;
    @Resource
    private BpDealingsExportService dealingsExportService;

    /**
     * 新增服务商档案信息
     *
     * @param bpDealingsArchivesInfoVo 服务商档案信息实体类
     * @return 是否成功
     */
    @ApiOperation("新增服务商档案信息")
    @PostMapping("/insert")
    @SysLog(value = "新增服务商档案信息", logType = LogEnumType.INSERT)
    public BaseResult<BusinessPartnerInsertRespVo> insert(
            @Validated @RequestBody BpDealingsArchivesInfoVo bpDealingsArchivesInfoVo) {
        return dealingsArchivesService.save(bpDealingsArchivesInfoVo);
    }

    /**
     * 删除服务商档案信息
     *
     * @param idList 服务商档案id
     * @return 是否成功
     */
    @ApiOperation("删除服务商档案信息")
    @PostMapping("/delete")
    @SysLog(value = "删除服务商档案信息", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@RequestBody List<Long> idList) {
        return dealingsArchivesService.remove(idList);
    }

    /**
     * 修改服务商档案信息
     *
     * @param bpDealingsArchivesInfoVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改服务商档案信息")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改服务商档案信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long dealingsId,
                                     @RequestBody BpDealingsArchivesInfoVo bpDealingsArchivesInfoVo) {
        BpDealingEditDataVo editDataVo = bpDealingsArchivesInfoVo.getBpDealingEditDataVo();
        editDataVo.setCountryPair(KeyValuePair.of(bpDealingsArchivesInfoVo.getDealingsArchivesDetailsVo().getCountryId(),
                bpDealingsArchivesInfoVo.getDealingsArchivesDetailsVo().getCountryName()));
        editDataVo.setPaymentTermsPair(KeyValuePair.of(bpDealingsArchivesInfoVo.getDealingsArchivesDetailsVo().getPaymentClause(), editDataVo.getPaymentTerms()));
        return dealingsArchivesService.edit(bpDealingsArchivesInfoVo,
                editDataVo, dealingsId);
    }

    /**
     * 分页查询服务商列表
     *
     * @param bpDealingsArchivesReqVo 查询参数对象
     * @return 服务商列表
     */
    @ApiOperation("分页查询服务商列表")
    @PostMapping("/list")
    public BaseResult<Page<BpDealingsArchivesListPageVo>> findList(
            @RequestBody BpDealingsArchivesReqVo bpDealingsArchivesReqVo) {
        return dealingsArchivesService.findList(bpDealingsArchivesReqVo);
    }

    /**
     * 查询全部服务商列表
     *
     * @param bpDealingsArchivesReqVo 查询参数对象
     * @return 所有服务商列表
     */
    @ApiOperation("查询全部服务商列表")
    @PostMapping("/all")
    public BaseResult<List<BpDealingsArchivesListPageVo>> findAll(
            @RequestBody BpDealingsArchivesReqVo bpDealingsArchivesReqVo) {
        return dealingsArchivesService.findAll(bpDealingsArchivesReqVo);
    }

    /**
     * 根据id查询服务商信息
     *
     * @param id 服务商id
     * @return 服务商信息
     */
    @ApiOperation("根据id查询服务商信息")
    @GetMapping("/get/{id}")
    public BaseResult<BpDealingsArchivesExtRespVo> findById(@PathVariable("id") Long id) {
        return dealingsArchivesService.getById(id);
    }

    /**
     * 查询回收站列表
     *
     * @param reqVo 查询参数对象
     * @return 服务商列表
     */
    @ApiOperation("查询回收站列表")
    @PostMapping("/list/recycle_bin")
    public BaseResult<Page<BpDealingsArchivesListPageVo>> findRecycleBinList(
            @RequestBody BpDealingsArchivesReqVo reqVo) {
        return dealingsArchivesService.findRecycleBinList(reqVo);
    }
    
    /**
     * 查询服务商列表 含正常+回收站服务商
     *
     * @param reqVo 查询参数对象
     * @return 服务商列表
     */
    @ApiOperation("查询服务商列表")
    @PostMapping("/page/all")
    public BaseResult<Page<BpDealingsArchivesListPageVo>> findPageAllList(@RequestBody BpDealingsArchivesReqVo reqVo) {
        return dealingsArchivesService.findPageAllList(reqVo);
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
        return dealingsArchivesService.clearRecycleBin();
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
        return dealingsArchivesService.recoverRecycleBin(ids);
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
    @CacheEvict(cacheNames = {"bp:dealings"}, allEntries = true)
    public BaseResult<Object> toChannel(@RequestParam("file") MultipartFile file, HttpServletResponse response) {
        return dealingsImportService.toChannel(file, response);
    }

    /**
     * 导出
     *
     * @param reqVo 查询条件
     * @return 导入结果
     */
    @ApiOperation("导出")
    @PostMapping("export")
    public BaseResult<Object> excelExport(@RequestBody BpDealingsArchivesReqVo reqVo, HttpServletResponse response) {
        return dealingsExportService.export(reqVo, response);
    }

    /**
     * 详情权限校验
     *
     * @param id 服务商id
     * @return 是否成功
     */
    @ApiOperation("详情权限校验")
    @PostMapping("/auth/check/detail/{id}")
    public BaseResult<Object> detailPermissionCheck(@PathVariable("id") Long id) {
        return dealingsArchivesService.detailPermissionCheck(id);
    }

}
