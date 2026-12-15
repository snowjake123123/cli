package com.huake.erp.business.controller.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.inq.InqSaleInquiryProductSpuImportService;
import com.huake.erp.business.service.inq.InqSaleInquiryProductSpuService;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductCopyVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductPageReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductSpuArchiveVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductSpuInsertVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductCardRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductPageRespVo;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
import java.util.List;

/**
 * 销售询价单产品信息控制层
 *
 * @author heyangyang
 * @since 2026-01-12
 */

@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inq/sale/product")
@Api(tags = "销售询价单产品控制层(新)")
public class InqSaleInquiryProductController {

    @Resource
    private InqSaleInquiryProductSpuService inqSaleInquiryProductSpuService;
    @Resource
    private InqSaleInquiryProductSpuImportService inqSaleInquiryProductSpuImportService;

    @ApiOperation("销售询价单产品列表分页信息获取")
    @PostMapping("page")
    public BaseResult<Page<InqSaleInquiryProductPageRespVo>> page(@RequestBody InqSaleInquiryProductPageReqVo reqVo) {
        return inqSaleInquiryProductSpuService.page(reqVo);
    }

    @ApiOperation("卡片数据获取")
    @GetMapping("card/num/{inqSaleInquiryId}")
    public BaseResult<List<InqSaleInquiryProductCardRespVo>> getCardNum(@PathVariable Long inqSaleInquiryId) {
        return inqSaleInquiryProductSpuService.getCardNum(inqSaleInquiryId);
    }

    @ApiOperation("新增产品信息")
    @PostMapping("save")
    @SysLog(logType = LogEnumType.INSERT, value = "新增产品信息")
    public BaseResult<Long> save(@RequestBody InqSaleInquiryProductSpuInsertVo insertVo) {
        return inqSaleInquiryProductSpuService.insert(insertVo);
    }

    @ApiOperation("修改建档产品信息")
    @PostMapping("update/archive/product")
    @SysLog(logType = LogEnumType.UPDATE, value = "修改建档产品信息")
    public BaseResult<InqSaleInquiryProductPageRespVo> updateArchiveProduct(@RequestBody InqSaleInquiryProductSpuArchiveVo archiveVo) {
        return inqSaleInquiryProductSpuService.updateArchiveProduct(archiveVo);
    }

    @ApiOperation("批量删除产品信息")
    @PostMapping("delete/batch")
    @SysLog(logType = LogEnumType.DEL, value = "批量删除产品信息")
    public BaseResult<Long> deleteBatch(@RequestBody List<Long> inquiryProductIdList) {
        return inqSaleInquiryProductSpuService.deleteBatch(inquiryProductIdList);
    }

    @ApiOperation("查询销售询价单是否存在金额信息")
    @GetMapping("exists/amount/{inquiryId}")
    public BaseResult<Boolean> existsAmount(@PathVariable Long inquiryId) {
        return inqSaleInquiryProductSpuService.existsAmount(inquiryId);
    }

    /**
     * 锁外解析产品文件，后台任务重新取锁保存。
     *
     * @param inquiryId 已有销售询价单，可空
     * @param file      待导入文件
     * @return 异步导入进度
     */
    @ApiOperation("销售询价单产品导入")
    @PostMapping(value = {"import", "import/{inquiryId}"})
    @SysLog(value = "销售询价单导入", logType = LogEnumType.INSERT)
    public BaseResult<ImportProcess> importProduct(@PathVariable(value = "inquiryId", required = false) Long inquiryId,
                                                   @RequestParam("file") MultipartFile file) {
        return inqSaleInquiryProductSpuImportService.importProduct(inquiryId, file);
    }

    @ApiOperation("销售询价单产品复制")
    @PostMapping("copy")
    @SysLog(value = "销售询价单产品复制", logType = LogEnumType.INSERT)
    public BaseResult<Long> copy(@Validated @RequestBody InqSaleInquiryProductCopyVo copyVo) {
        return inqSaleInquiryProductSpuService.copy(copyVo);
    }

}
