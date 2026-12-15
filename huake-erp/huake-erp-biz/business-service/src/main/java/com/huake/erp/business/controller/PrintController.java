package com.huake.erp.business.controller;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IoUtil;
import com.google.common.collect.Lists;
import com.huake.erp.business.service.print.BizExcelPrintService;
import com.huake.erp.business.service.print.BizPrintService;
import com.huake.erp.business.service.print.BizWordPrintService;
import com.huake.erp.business.vo.req.BizPrintBatchReqVo;
import com.huake.erp.business.vo.req.BizPrintQuotationListExcelReqVo;
import com.huake.erp.business.vo.req.BizPrintQuotationListReqVo;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.PrintContext;
import com.huake.erp.common.tools.util.PrintContextHolder;
import com.huake.erp.common.tools.util.PrintQuotationContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.CheckPrintDataAttachmentVo;
import com.huake.erp.model.base.vo.PrintDateVo;
import com.huake.erp.model.system.entity.SysPrintTemplate;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.PrintOrientationEnum;
import com.huake.erp.model.system.enums.TemplateTypeEnum;
import com.huake.erp.model.system.vo.resp.SysPrintBillSetUpRespVo;
import com.huake.erp.print.resp.DataPrintJumpVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysPrintBillSetUpService;
import com.huake.erp.system.service.SysPrintTemplateService;
import com.huake.erp.system.service.rule.SysRuleBillService;
import io.netty.util.CharsetUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.elasticsearch.core.Tuple;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.Map;
import java.util.Objects;

import static com.huake.erp.business.service.print.BizExcelPrintService.isSysRuleBillCode;

/**
 * @author wangkai
 * @since 2023-08-12
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "print")
@Api(tags = "打印模板-数据接口")
@Slf4j
public class PrintController {
    @Resource
    private SysPrintTemplateService sysPrintTemplateService;
    @Resource
    private BizPrintService bizPrintService;
    @Resource
    private BizWordPrintService bizWordPrintService;
    @Resource
    private BizExcelPrintService bizExcelPrintService;
    @Resource
    private SysRuleBillService sysRuleBillService;
    @Resource
    private SysPrintBillSetUpService sysPrintBillSetUpService;

    /**
     * 数据获取
     *
     * @param templateId 模板ID
     * @param orderId    数据ID
     * @return result
     */
    @PostMapping("data")
    @ApiOperation(value = "数据获取")
    public BaseResult<Map<String, Object>> getPrintData(@RequestParam("templateId") Long templateId,
                                                        @RequestParam("orderId") Long orderId,
                                                        HttpServletResponse response) {
        return BaseResult.ofSuccess(bizPrintService.getPrintData(templateId, orderId));
    }


    /**
     * 检查打印单据是否包含附件以及附件是否正常
     *
     * @param templateId 模板id
     * @param orderId    订单id
     * @return CheckPrintDataAttachmentVo
     */
    @PostMapping("data/check")
    @ApiOperation(value = "检查打印数据是否含有附件")
    public BaseResult<CheckPrintDataAttachmentVo> checkPrintDataAttachment(@RequestParam("templateId") Long templateId,
                                                                           @RequestParam("orderId") Long orderId) {
        SysPrintTemplate template = sysPrintTemplateService.queryById(templateId);
        if (Objects.isNull(template)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.TEMPLATE_NOT_SELECT);
        }
        if (template.getTemplateType() == NumberConstants.TWO) {
            return BaseResult.ofSuccess(bizExcelPrintService.checkPrintDataAttachment(template, orderId));
        }
        return BaseResult.ofSuccess(CheckPrintDataAttachmentVo.defaultCheckAttachmentVo());
    }

    /**
     * 记录错误打印附件处理方式
     *
     * @param orderId 订单id
     */
    @PostMapping("data/error/mark")
    @ApiOperation(value = "记录错误打印附件处理方式")
    public BaseResult<Object> markErrorFile(@RequestParam("orderId") Long orderId) {
        SecurityUserInfo securityUserInfo = SecurityUtil.getUser();
        Long userId = securityUserInfo.getUserId();
        String fileCodeKey = String.format(CommonCachePrefix.PRINT_ERROR_FILE_CODE, securityUserInfo.getTenantId(), orderId, userId);
        RedisUtil.strSet(fileCodeKey, orderId, 86400L);
        return BaseResult.ofSuccess();
    }

    /**
     * 获取销售报价表预览数据
     */
    @PostMapping("data/jump/quotationList")
    @ApiOperation(value = "获取销售报价表打印数据")
    public void getPrintDataExcel(@Valid @RequestBody BizPrintQuotationListReqVo reqVo, HttpServletResponse response) {
        // 校验模板、单据
        Tuple<SysPrintTemplate, SysRuleBill> templateBillTuple = baseCheck(reqVo);
        SysPrintTemplate template = templateBillTuple.v1();
        SysRuleBill sysRuleBill = templateBillTuple.v2();
        // 设置打印方向到上下文
        setPrintOrientationToContext(sysRuleBill.getId());
        // 将报价产品信息保存到线程上下文中，供后续获取打印数据时使用
        PrintQuotationContextHolder.setContext(reqVo.getList());
        PrintQuotationContextHolder.setCreateTimeSort(reqVo.getCreateTimeSort());
        try {
            File newfile = bizExcelPrintService.getPrintDataByExcel(sysRuleBill, template, reqVo.getOrderIds().get(0));
            writePdfToResponse(newfile, response);
        } finally {
            // 清除线程上下文，防止内存泄漏
            PrintQuotationContextHolder.clearContext();
            PrintContextHolder.clearContext();
        }
    }

    /**
     * 导出销售报价表Excel
     *
     * @param reqVo 销售报价表导出Excel入参
     * @return DataPrintJumpVo
     */
    @PostMapping("data/jump/quotationList/excel")
    @ApiOperation(value = "导出销售报价表Excel")
    public BaseResult<DataPrintJumpVo> exportQuotationListExcel(@Valid @RequestBody BizPrintQuotationListExcelReqVo reqVo) {
        SysPrintTemplate template = sysPrintTemplateService.queryById(reqVo.getTemplateId());
        if (Objects.isNull(template)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.TEMPLATE_NOT_SELECT);
        }
        // 设置打印方向到上下文
        PrintContext printContext = new PrintContext();
        PrintContextHolder.setContext(printContext);
        setPrintOrientationToContext(template.getBillId());
        // 将报价产品信息保存到线程上下文中，供后续获取打印数据时使用
        PrintQuotationContextHolder.setContext(reqVo.getList());
        PrintQuotationContextHolder.setCreateTimeSort(reqVo.getCreateTimeSort());
        try {
            DataPrintJumpVo result = new DataPrintJumpVo();
            result.setTemplateType(TemplateTypeEnum.EXCEL_PRINT.getType());
            PrintDateVo vo = bizExcelPrintService.getPrintData(template, reqVo.getOrderId());
            result.setJumpUrl(vo.getUrl());
            result.setFileName(vo.getFileName());
            return BaseResult.ofSuccess(result);
        } finally {
            // 清除线程上下文，防止内存泄漏
            PrintQuotationContextHolder.clearContext();
            PrintContextHolder.clearContext();
        }
    }

    /**
     * 获取预览数据
     *
     * @param reqVo 联排批量打印入参
     */
    @PostMapping("data/jump/batch")
    @ApiOperation(value = "数据获取以及模板数据打印")
    public void getWordPrintDataExcelBatch(@Valid @RequestBody BizPrintBatchReqVo reqVo, HttpServletResponse response) {
        // 构建并写入打印上下文（versionId 为空时不影响原逻辑）
        PrintContext printContext = new PrintContext();
        printContext.setVersionStr(reqVo.getVersionStr());
        PrintContextHolder.setContext(printContext);
        try {
            // 校验模板、单据
            Tuple<SysPrintTemplate, SysRuleBill> templateBillTuple = baseCheck(reqVo);
            SysPrintTemplate template = templateBillTuple.v1();
            SysRuleBill sysRuleBill = templateBillTuple.v2();
            // 设置打印方向到上下文
            setPrintOrientationToContext(sysRuleBill.getId());
            //报关单证六合一
            isSysRuleBillCode(template, sysRuleBill);

            File newfile;
            // 出口、内销、采购、报价单走单个打印，其他的走批量打印
            if (sysPrintTemplateService.singlePrint(sysRuleBill)) {
                log.info("进入单个打印");
                Long orderId = NumberConstants.LONG_ZERO;
                for (Long orderIdTmp : reqVo.getOrderIds()) {
                    orderId = orderIdTmp;
                }
                newfile = bizExcelPrintService.getPrintDataByExcel(sysRuleBill, template, orderId);
            } else {
                log.info("进入批量打印");
                newfile = bizExcelPrintService.getBatchPrintDataByExcel(sysRuleBill, template, reqVo.getOrderIds());
            }
            writePdfToResponse(newfile, response);
        } finally {
            PrintContextHolder.clearContext(); // 防止内存泄漏
        }
    }

    /**
     * 将PDF文件写入响应流
     *
     * @param pdfFile  PDF文件
     * @param response HTTP响应
     * @author 杨海生
     * @since 2026-01-19
     */
    private void writePdfToResponse(File pdfFile, HttpServletResponse response) {
        String fileName = pdfFile.getName();
        // 设置响应类型和内容类型
        response.setContentType("application/pdf");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
        response.setCharacterEncoding("UTF-8");

        // 设置 inline 模式，用于预览
        response.setHeader("Content-Disposition", "inline; filename=\"" + fileName + "\"; filename*=UTF-8''" + fileName);

        //加载pdf附件到PDF流中
        InputStream stream = null;
        try (OutputStream outputStream = response.getOutputStream()) {
            stream = new FileInputStream(pdfFile);
            try (PDDocument document = PDDocument.load(stream)) {
                response.setCharacterEncoding(CharsetUtil.UTF_8.name());
                String showName = URLEncoder.encode(fileName, CharsetUtil.UTF_8);
                response.setHeader("Content-Disposition", "inline;fileName=" + showName + ";fileName*=UTF-8''" + showName);
                //从PDF流中获得PDF文档属性对象
                PDDocumentInformation info = document.getDocumentInformation();
                //设置PDF文档属性对象的文件名称（最重要的环节）
                info.setTitle(fileName);
                info.setSubject(fileName);
                document.setDocumentInformation(info);
                //修改完直接输出到响应体中
                document.save(outputStream);
            }
        } catch (Exception e) {
            log.error("writePdfToResponse exception", e);
        } finally {
            // 关闭流、删除临时文件
            IoUtil.close(stream);
            FileUtil.del(pdfFile);
        }
    }


    /**
     * 校验模板、单据配置是否正常
     *
     * @param reqVo 模板ID、打印单据入参信息
     * @return #{@return Tuple<SysPrintTemplate, SysRuleBill>}
     */
    private Tuple<SysPrintTemplate, SysRuleBill> baseCheck(BizPrintBatchReqVo reqVo) {
        if (CollUtil.isNotEmpty(reqVo.getOrderIds()) && reqVo.getOrderIds().size() > 10) {
            throw new ServiceException(BusinessCenterErrorCode.E39403);
        }
        SysPrintTemplate template = sysPrintTemplateService.queryById(reqVo.getTemplateId());
        //检查是否配置模板
        if (Objects.isNull(template) || Objects.isNull(template.getRelatedId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39404);
        }
        //如果模板状态为禁用 则不允许打印
        if (template.getTemplateStatus() == NumberConstants.ONE) {
            throw new ServiceException(AdminErrorCode.TEMPLATE_SET_UP_ERROR);
        }

        SysRuleBill bill = sysRuleBillService.getById(template.getBillId());
        //检查是否配置系统单据
        if (Objects.isNull(bill)) {
            throw new ServiceException(BusinessCenterErrorCode.E39405);
        }
        return new Tuple<>(template, bill);
    }

    /**
     * 根据单据打印设置设置打印方向到打印上下文
     *
     * @param billId 单据ID
     */
    private void setPrintOrientationToContext(Long billId) {
        PrintContext context = PrintContextHolder.getContext();
        if (Objects.isNull(context)) {
            context = new PrintContext();
            PrintContextHolder.setContext(context);
        }
        SysPrintBillSetUpRespVo printBillSetUp = sysPrintBillSetUpService.getPrintBillSetUpByBillId(billId, null);
        if (Objects.nonNull(printBillSetUp) && Objects.nonNull(printBillSetUp.getPrintOrientation())) {
            context.setPrintOrientation(printBillSetUp.getPrintOrientation());
        } else {
            context.setPrintOrientation(PrintOrientationEnum.PORTRAIT.getValue());
        }
    }

    /**
     * 获取预览数据
     *
     * @param templateId 模板id
     * @param orderId    订单id
     */
    @PostMapping("data/jumpExcel")
    @ApiOperation(value = "数据获取以及模板数据打印")
    public void getWordPrintDataExcel(@RequestParam("templateId") Long templateId,
                                      @RequestParam("orderId") Long orderId,
                                      HttpServletResponse response) {
        BizPrintBatchReqVo reqVo = new BizPrintBatchReqVo();
        reqVo.setTemplateId(templateId);
        reqVo.setOrderIds(Lists.newArrayList(orderId));
        Tuple<SysPrintTemplate, SysRuleBill> templateBillTuple = baseCheck(reqVo);
        SysPrintTemplate template = templateBillTuple.v1();
        SysRuleBill sysRuleBill = templateBillTuple.v2();
        // 设置打印方向到上下文
        PrintContext printContext = new PrintContext();
        PrintContextHolder.setContext(printContext);
        setPrintOrientationToContext(sysRuleBill.getId());
        try {
            File newfile = bizExcelPrintService.getPrintDataByExcel(sysRuleBill, template, orderId);
            // 设置响应类型和内容类型
            response.setContentType("application/pdf");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + newfile.getName() + "\"");

            try (OutputStream outputStream = response.getOutputStream()) {
                StreamingResponseBody streamingResponseBody = new StreamingResponseBodyExample(newfile);
                streamingResponseBody.writeTo(outputStream);
            } catch (IOException e) {
                log.error("data/jumpExcel exception", e);
            }
        } finally {
            PrintContextHolder.clearContext();
        }
    }

    /**
     * 获取预览装箱单数据
     *
     * @param templateId 模板id
     * @param orderId    订单id
     * @return 需要跳转/展示的信息
     */
    @PostMapping("data/jumpPdf")
    @ApiOperation(value = "数据获取以及模板数据打印")
    public void getWordPrintDataPdf(@RequestParam("templateId") Long templateId,
                                    @RequestParam("orderId") Long orderId,
                                    HttpServletResponse response) {
        SysPrintTemplate template = sysPrintTemplateService.queryById(templateId);
        // 设置打印方向到上下文
        PrintContext printContext = new PrintContext();
        PrintContextHolder.setContext(printContext);
        if (Objects.nonNull(template)) {
            setPrintOrientationToContext(template.getBillId());
        }
        try {
            File newfile = bizExcelPrintService.getPrintDataByPdf(template, orderId);
            // 设置响应类型和内容类型
            response.setContentType("application/pdf");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + newfile.getName() + "\"");

            try (OutputStream outputStream = response.getOutputStream()) {
                StreamingResponseBody streamingResponseBody = new StreamingResponseBodyExample(newfile);
                streamingResponseBody.writeTo(outputStream);
            } catch (IOException e) {
                log.error("data/jumpPdf exception", e);
            }
        } finally {
            PrintContextHolder.clearContext();
        }
    }

    /**
     * 获取预览数据
     *
     * @param templateId 模板id
     * @param orderId    订单id
     * @param versionStr 版本
     * @return 需要跳转/展示的信息
     */
    @PostMapping("data/jump")
    @ApiOperation(value = "数据获取以及模板数据打印")
    public BaseResult<DataPrintJumpVo> getWordPrintData(@RequestParam("templateId") Long templateId,
                                                        @RequestParam("orderId") Long orderId,
                                                        @RequestParam(value = "versionStr", required = false) String versionStr) {
        // 构建并写入打印上下文（versionId 为空时不影响原逻辑）
        PrintContext printContext = new PrintContext();
        printContext.setVersionStr(versionStr);
        PrintContextHolder.setContext(printContext);
        try {
            SysPrintTemplate template = sysPrintTemplateService.queryById(templateId);
            if (Objects.isNull(template)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.TEMPLATE_NOT_SELECT);
            }
            // 设置打印方向到上下文
            setPrintOrientationToContext(template.getBillId());
            DataPrintJumpVo result = new DataPrintJumpVo();
            if (TemplateTypeEnum.DESIGNER_PRINT.getType().equals(template.getTemplateType())) {
                result.setTemplateType(TemplateTypeEnum.DESIGNER_PRINT.getType());
                return BaseResult.ofSuccess(result);
            } else if (TemplateTypeEnum.WORD_PRINT.getType().equals(template.getTemplateType())) {
                //word 模板
                result.setTemplateType(TemplateTypeEnum.WORD_PRINT.getType());
                result.setJumpUrl(bizWordPrintService.getPrintData(template, orderId));
            } else {
                //excel 模板
                result.setTemplateType(TemplateTypeEnum.EXCEL_PRINT.getType());
                PrintDateVo vo = bizExcelPrintService.getPrintData(template, orderId);
                result.setJumpUrl(vo.getUrl());
                result.setFileName(vo.getFileName());

            }
            return BaseResult.ofSuccess(result);
        } finally {
            PrintContextHolder.clearContext(); // 防止内存泄漏
        }
    }

    /**
     * 打印模板下载
     *
     * @param templateId 模板id
     * @param orderId    订单id
     * @param response   响应数据
     * @return 是否正常
     */
    @PostMapping("data/download")
    @ApiOperation(value = "打印模板数据下载")
    public BaseResult<Object> download(@RequestParam("templateId") Long templateId,
                                       @RequestParam("orderId") Long orderId,
                                       HttpServletResponse response) {
        SysPrintTemplate template = sysPrintTemplateService.queryById(templateId);
        if (Objects.isNull(template)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.TEMPLATE_NOT_SELECT);
        }
        // 设置打印方向到上下文
        PrintContext printContext = new PrintContext();
        PrintContextHolder.setContext(printContext);
        setPrintOrientationToContext(template.getBillId());
        try {
            if (template.getTemplateType() == NumberConstants.ZERO) {
                return BaseResult.ofFail(BusinessCenterErrorCode.TEMPLATE_WORD_SUPPORT_DOWNLOAD);
            } else if (template.getTemplateType() == NumberConstants.ONE) {
                bizWordPrintService.download(response, template, orderId);
            } else {
                bizExcelPrintService.download(response, template, orderId);
            }
            return BaseResult.ofSuccess();
        } finally {
            PrintContextHolder.clearContext();
        }
    }

    /**
     * 获取默认打印模板
     *
     * @return 是否正常
     */
    @PostMapping("default/template")
    @ApiOperation(value = "打印模板数据下载")
    public BaseResult<SysPrintTemplate> defaultTemplate(HttpServletRequest request, @RequestParam(value = "orderId", required = false) Long orderId) {
        SysPrintTemplate template = sysPrintTemplateService.queryBySysPrintBillSetUpRespVo(request, orderId);
        if (template.getTemplateStatus().equals(EnableDisableEnum.DISABLE.getValue())) {
            return BaseResult.ofFail(AdminErrorCode.TEMPLATE_SET_UP_ERROR);
        }
        return BaseResult.ofSuccess(template);
    }
}
