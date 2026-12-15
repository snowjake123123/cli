package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpCommonService;
import com.huake.erp.bp.vo.req.BpPartnerPageReqVo;
import com.huake.erp.bp.vo.resp.BpPartnerPageVo;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.entity.FmsInvoiceStubWriteOffDetail;
import com.huake.erp.fms.service.FmsInvoiceStubService;
import com.huake.erp.fms.service.FmsInvoiceStubWriteOffDetailService;
import com.huake.erp.fms.service.InvoiceArchiveImportService;
import com.huake.erp.fms.vo.req.FmsInvoiceStubRedRushVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubReqVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubUpsertVo;
import com.huake.erp.fms.vo.req.InvoiceArchiveImportReqVO;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubDetailContentsVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubPageVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubSimpleVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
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

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 发票存根(FmsInvoiceStub)表控制层
 *
 * @author kimi
 * @since 2026-06-11
 */
@RestController
@Api(tags = "发票存根接口")
@RequestMapping(ApiUrlConstant.FMS + "invoiceStub")
public class FmsInvoiceStubController {

    /**
     * 发票存根服务
     */
    @Resource
    private FmsInvoiceStubService fmsInvoiceStubService;
    @Resource
    private FmsInvoiceStubWriteOffDetailService invoiceStubWriteOffDetailService;
    @Resource
    private InvoiceArchiveImportService importService;
    @Resource
    private BpCommonService bpCommonService;

    /**
     * 发票存根批量导入（前端预传文件至OSS，通过文件ID导入）
     * PRD: 4.4 发票存根-发票导入
     */
    @PostMapping("/import")
    @ApiOperation(value = "发票存根批量导入", notes = "前端先上传文件至文件服务器，传入文件ID导入，规避大文件413问题")
    @SysLog(value = "发票存根批量导入", logType = LogEnumType.UPSERT)
    public BaseResult<ImportProcess> importInvoiceArchive(@RequestBody @Validated InvoiceArchiveImportReqVO reqVO) {
        return importService.importInvoiceArchive(reqVO);
    }

    /**
     * 根据文件ID识别发票二维码信息
     *
     * @param fileId 文件ID
     * @return 发票识别结果
     */
    @GetMapping("scan/{fileId}")
    @ApiOperation(value = "根据文件ID识别发票信息")
    @SysLog(value = "识别发票二维码", logType = LogEnumType.QUERY)
    public BaseResult<FmsInvoiceStub> scanInvoiceByFileId(@PathVariable Long fileId) {
        return fmsInvoiceStubService.scanInvoiceByFileId(fileId, false);
    }

    /**
     * 分页查询列表
     *
     * @param reqVo 查询参数
     * @return 分页结果
     */
    @PostMapping("page")
    @ApiOperation(value = "查询列表")
    @SysLog(value = "查询发票存根列表", logType = LogEnumType.QUERY)
    public BaseResult<Page<FmsInvoiceStubPageVo>> findPage(@RequestBody FmsInvoiceStubReqVo reqVo) {
        return fmsInvoiceStubService.findPage(reqVo);
    }


    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("创建人漏斗列表")
    @PostMapping("/funnel/creators")
    public BaseResult<Page<DownListVo>> creatorsFunnel(@RequestBody FmsInvoiceStubReqVo queryReq) {
        return fmsInvoiceStubService.creatorsFunnel(queryReq);
    }


    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 详情数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询详情")
    @SysLog(value = "查询发票存根详情", logType = LogEnumType.QUERY)
    public BaseResult<FmsInvoiceStubDetailVo> getDetail(@PathVariable Long id) {
        return fmsInvoiceStubService.getDetail(id);
    }

    @PostMapping("detail/contents")
    @ApiOperation(value = "查询发票存根内容明细")
    @SysLog(value = "查询发票存根内容明细", logType = LogEnumType.QUERY)
    public BaseResult<List<FmsInvoiceStubDetailContentsVo>> getDetailContents(@RequestBody List<Long> idList) {
        return fmsInvoiceStubService.getDetailContents(idList);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 详情数据
     */
    @GetMapping("update/check/{id}")
    @ApiOperation(value = "修改前置校验")
    @SysLog(value = "修改前置校验", logType = LogEnumType.QUERY)
    public BaseResult<Object> editCheck(@PathVariable Long id) {
        return fmsInvoiceStubService.editCheck(id);
    }

    /**
     * 新增数据
     *
     * @param upsertVo 新增参数
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增")
    @SysLog(value = "新增发票存根", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody FmsInvoiceStubUpsertVo upsertVo) {
        return fmsInvoiceStubService.insert(upsertVo);
    }


    /**
     * 红冲发票存根
     *
     * @param upsertVo 新增参数
     * @return 新增结果
     */
    @PostMapping("redRush")
    @ApiOperation(value = "红冲")
    @SysLog(value = "红冲发票存根", logType = LogEnumType.INSERT)
    public BaseResult<Object> redRush(@Valid @RequestBody FmsInvoiceStubRedRushVo upsertVo) {
        return fmsInvoiceStubService.redRush(upsertVo);
    }

    /**
     * 修改数据
     *
     * @param id       主键
     * @param upsertVo 修改参数
     * @return 修改结果
     */
    @PostMapping("update/{id}")
    @ApiOperation(value = "修改")
    @SysLog(value = "修改发票存根", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable Long id,
                                     @Validated @RequestBody FmsInvoiceStubUpsertVo upsertVo) {
        return fmsInvoiceStubService.update(id, upsertVo);
    }

    /**
     * 批量删除数据
     *
     * @param idList 主键列表
     * @return 删除结果
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除发票存根")
    @SysLog(value = "删除发票存根", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return fmsInvoiceStubService.delete(idList);
    }

    @PostMapping("delete/check")
    @ApiOperation(value = "删除校验")
    @SysLog(value = "删除校验", logType = LogEnumType.QUERY)
    public BaseResult<Object> deleteCheck(@RequestBody List<Long> idList) {
        fmsInvoiceStubService.deleteCheck(idList);
        return BaseResult.ofSuccess();
    }

    /**
     * 开票人漏斗
     *
     * @param reqVo 与列表接口一致的筛选参数
     * @return 去重开票人列表
     */
    @PostMapping("funnel/drawerName")
    @ApiOperation(value = "开票人漏斗")
    public BaseResult<Page<DownListVo>> drawerNameFunnel(@RequestBody FmsInvoiceStubReqVo reqVo) {
        return BaseResult.ofSuccess(fmsInvoiceStubService.drawerNameFunnel(reqVo));
    }

    /**
     * 创建人漏斗
     *
     * @param reqVo 与列表接口一致的筛选参数
     * @return 去重创建人列表
     */
    @PostMapping("funnel/createUser")
    @ApiOperation(value = "创建人漏斗")
    public BaseResult<Page<SysUserListVo>> createUserFunnel(@RequestBody FmsInvoiceStubReqVo reqVo) {
        return BaseResult.ofSuccess(fmsInvoiceStubService.createUserFunnel(reqVo));
    }

    /**
     * 销售方漏斗
     *
     * @param reqVo 与列表接口一致的筛选参数
     * @return 去重销售方漏斗列表
     */
    @PostMapping("funnel/sellerName")
    @ApiOperation(value = "销售方漏斗")
    public BaseResult<Page<DownListVo>> sellerFunnel(@RequestBody FmsInvoiceStubReqVo reqVo) {
        return BaseResult.ofSuccess(fmsInvoiceStubService.sellerFunnel(reqVo));
    }

    /**
     * 购买方漏斗
     *
     * @param reqVo 与列表接口一致的筛选参数
     * @return 去重购买方漏斗列表
     */
    @PostMapping("funnel/buyer")
    @ApiOperation(value = "购买方漏斗")
    public BaseResult<Page<DownListVo>> buyerFunnel(@RequestBody FmsInvoiceStubReqVo reqVo) {
        return BaseResult.ofSuccess(fmsInvoiceStubService.buyerFunnel(reqVo));
    }


    /**
     * 根据存根ID查询有效核销明细
     *
     * @param invoiceStubId 存根ID
     * @return 有效核销明细列表
     */
    @GetMapping("writeOffDetail/{invoiceStubId}")
    @ApiOperation(value = "查询有效核销明细", notes = "根据存根ID查询状态为有效的核销明细列表")
    @SysLog(value = "查询有效核销明细", logType = LogEnumType.QUERY)
    public BaseResult<List<FmsInvoiceStubWriteOffDetail>> listValidWriteOffDetail(@PathVariable Long invoiceStubId) {
        return BaseResult.ofSuccess(invoiceStubWriteOffDetailService.listByStubIdOnlyValid(invoiceStubId));
    }

    /**
     * 模糊查询当前组织下未绑定正数发票的负数发票列表
     *
     * @param keyword 发票号码关键词，为空时查询全部
     * @return 发票存根id与发票号码列表
     */
    @GetMapping("negative/unboundList")
    @ApiOperation(value = "模糊查询未绑定正数发票的负数发票列表", notes = "当前组织下未关联正数发票的负数发票，按发票号码模糊查询")
    @SysLog(value = "模糊查询未绑定正数发票的负数发票列表", logType = LogEnumType.QUERY)
    public BaseResult<List<FmsInvoiceStubSimpleVo>> listUnboundNegativeInvoices(
            @RequestParam(value = "keyword", required = false) String keyword) {
        return BaseResult.ofSuccess(fmsInvoiceStubService.listUnboundNegativeInvoices(keyword));
    }

    /**
     * 分页查询业务伙伴（供货商、承运商、服务商）
     * 不查询回收站数据
     *
     * @param reqVo 查询参数
     * @return 分页结果
     */
    @PostMapping("partner/page")
    @ApiOperation(value = "分页查询业务伙伴", notes = "查询供货商、承运商、服务商，不查询回收站数据")
    @SysLog(value = "分页查询业务伙伴", logType = LogEnumType.QUERY)
    public BaseResult<Page<BpPartnerPageVo>> findPartnerPage(@RequestBody BpPartnerPageReqVo reqVo) {
        return BaseResult.ofSuccess(bpCommonService.findPartnerPage(reqVo));
    }

    @PostMapping("syncHistoryInvoiceData")
    @ApiOperation(value = "同步历史数据")
    public BaseResult<Object> syncHistoryInvoiceData() {
        fmsInvoiceStubService.syncHistoryInvoiceData();
        return BaseResult.ofSuccess();
    }
}
