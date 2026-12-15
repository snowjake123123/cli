package com.huake.erp.system.controller;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.user.util.ExcelUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import static com.huake.erp.common.tools.util.ServletUtils.getResponse;

/**
 * 导入导出模板下载
 *
 * @author heyangyang
 * @since 2023-10-10
 */
@RestController
@RequestMapping("/download/template")
@Api(tags = "模板下载")
@Slf4j
public class DownloadTemplateController {
    /**
     * 久火库存余额模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("久火库存余额-模板下载")
    @GetMapping("/jiuFire/inv")
    public void downloadJiuFireInv(HttpServletResponse response) {
        downloadExcel(response, "invBalanceImportJiuFireExcel.xlsx");
    }

    /**
     * 采购订单模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("采购订单-模板下载")
    @GetMapping("/purchase/order")
    public void downloadPurchaseOrder(HttpServletResponse response) {
        downloadExcel(response, "purchaseOrderImportExcel.xlsx");
    }

    /**
     * 出口订单模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("出口订单-模板下载")
    @GetMapping("/export/order")
    public void downloadExportOrder(HttpServletResponse response) {
        downloadExcel(response, "exportOrderTemplate.xlsx");
    }

    /**
     * 产品档案导入模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("产品档案导入模板下载")
    @GetMapping("/product")
    public void downloadProductImportExcel(HttpServletResponse response) {
        downloadExcel(response, "productImportExcel.xlsx");
    }

    /**
     * 久火产品导入模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("久火产品-模板下载")
    @GetMapping("/jiuFire/product")
    public void downloadJiuFireProduct(HttpServletResponse response) {
        downloadExcel(response, "jiuFireProductImportExcel.xlsx");
    }

    /**
     * 供货商档案导入模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("供货商档案导入模板下载")
    @GetMapping("/supplier")
    public void downloadSupplierImportExcel(HttpServletResponse response) {
        downloadExcel(response, "supplierImportTemplate.xlsx");
    }

    /**
     * 供货商档案导入模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("承运商档案导入模板下载")
    @GetMapping("/carrier")
    public void downloadCarrierImportExcel(HttpServletResponse response) {
        downloadExcel(response, "carrierImportExcel.xlsx");
    }

    /**
     * 供货商档案导入模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("服务商档案导入模板下载")
    @GetMapping("/dealings")
    public void downloadDealingsImportExcel(HttpServletResponse response) {
        downloadExcel(response, "dealingsImportExcel.xlsx");
    }

    /**
     * 久火客户档案模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("私海客户档案导入-模板下载")
    @GetMapping("/jiuFire/crm/private")
    public void downloadJiuFirePrivateCrm(HttpServletResponse response) {
        downloadExcel(response, "invImportPrivateCustomerExcel.xlsx");
    }

    /**
     * 久火客户档案模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("公海客户档案导入-模板下载")
    @GetMapping("/jiuFire/crm/open")
    public void downloadJiuFireOpenCrm(HttpServletResponse response) {
        downloadExcel(response, "invImportOpenCustomerExcel.xlsx");
    }

    /**
     * 外部客群模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("外部客群-模板下载")
    @GetMapping("/outerCustomer")
    public void downloadOuterCustomer(HttpServletResponse response) {
        downloadExcel(response, "outerCustomerImportExcel.xlsx");
    }

    /**
     * 我的线索模板下载
     */
    @ApiOperation("我的线索-模板下载")
    @GetMapping("/export/boClue")
    public void downloadBoClueBase() {
        downloadExcel(getResponse(), "BoClueBaseImportTemplate.xlsx");
    }

    /**
     * 采购询价供货商报价
     */
    @ApiOperation("采购询价供货商报价-模板下载")
    @GetMapping("/inqPur/quotation")
    public void downloadInqPurQuotationTemplate() {
        downloadExcel(getResponse(), "inqPurQuotationTemplate.xlsx");
    }

    /**
     * 销售询价供产品-模板下载
     */
    @ApiOperation("销售询价供产品-模板下载")
    @GetMapping("/inq/product")
    public void downloadInqProductTemplate() {
        downloadExcel(getResponse(), "inqSaleProductImportTemplate.xlsx");
    }

    /**
     * EdmUmail客群模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("EdmUmail客群导入-模板下载")
    @GetMapping("/customerGroup")
    public void customerGroup(HttpServletResponse response) {
        downloadExcel(response, "customerGroupImportExcel.xlsx");
    }

    /**
     * 发票存根导入-模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("发票存根导入-模板下载")
    @GetMapping("/invoiceStub")
    public void invoiceStub(HttpServletResponse response) {
        downloadExcel(response, "invoiceStubImportExcel.xlsx");
    }

    /**
     * 退税申报单导入-模板下载
     *
     * @param response 相应参数
     */
    @ApiOperation("退税申报单导入-模板下载")
    @GetMapping("/taxRefundDeclaration")
    public void taxRefundDeclaration(HttpServletResponse response) {
        downloadExcel(response, "taxRefundDeclarationImportExcel.xlsx");
    }

    @ApiOperation("货物报关单批量导入-模板下载")
    @GetMapping("/taxRefundCustomsGoodsBatch")
    public void taxRefundCustomsGoodsBatch(HttpServletResponse response) {
        downloadExcel(response, "taxRefundCustomsGoodsBatchImportExcel.xlsx");
    }

    @ApiOperation("货物报关单单个导入-模板下载")
    @GetMapping("/taxRefundCustomsGoodsSingle")
    public void taxRefundCustomsGoodsSingle(HttpServletResponse response) {
        downloadExcel(response, "taxRefundCustomsGoodsSingleImportExcel.xlsx");
    }

    @ApiOperation("员工导入-模板下载")
    @GetMapping("/employee")
    public void employee(HttpServletResponse response) {
        downloadExcel(response, "employeeImportExcel.xlsx");
    }

    @ApiOperation("资产档案导入-模板下载")
    @GetMapping("/assetInfo")
    public void assetInfo(HttpServletResponse response) {
        downloadExcel(response, "assetInfoImportExcel.xlsx");
    }

    /**
     * 下载指定考勤类型的钉钉导入模板。
     *
     * @param attendanceType 考勤类型，1每日统计、2请假、3加班、4出差、5外出
     * @param response 模板文件响应
     */
    @ApiOperation("钉钉考勤导入模板下载")
    @GetMapping("/attendance/dingtalk/{attendanceType}")
    public void downloadDingTalkAttendance(
            @ApiParam(value = "考勤类型", required = true, allowableValues = "1,2,3,4,5")
            @PathVariable("attendanceType") Integer attendanceType, HttpServletResponse response) {
        HrAttImportTypeEnum type = HrAttImportTypeEnum.getByCode(attendanceType);
        if (type == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_TYPE_INVALID);
        }
        String filename = switch (type) {
            case DAILY -> "dingtalkAttendanceDailyImportTemplate.xlsx";
            case LEAVE -> "dingtalkAttendanceLeaveImportTemplate.xlsx";
            case OVERTIME -> "dingtalkAttendanceOvertimeImportTemplate.xlsx";
            case TRAVEL -> "dingtalkAttendanceTravelImportTemplate.xlsx";
            case OUT -> "dingtalkAttendanceOutImportTemplate.xlsx";
        };
        downloadExcel(response, filename, filename);
    }

    /**
     * 通用下載静态模板方法
     *
     * @param response 相应
     * @param path     文件名称
     */
    private void downloadExcel(HttpServletResponse response, String path) {
        downloadExcel(response, path, null);
    }

    /**
     * 输出静态模板，指定下载名时使用资源对应的文件名。
     *
     * @param response 模板文件响应
     * @param path 模板资源名
     * @param filename 下载名，空值时使用现有默认文件名
     */
    private void downloadExcel(HttpServletResponse response, String path, String filename) {
        // 通过url获取File的绝对路径
        try (InputStream is = new DefaultResourceLoader()
                .getResource("classpath:templates/" + path).getInputStream()) {
            ExcelUtil.setMetaData(response);
            if (filename != null) {
                response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
            }
            //从内存中写出来
            OutputStream outputStream = response.getOutputStream();
            outputStream.write(file2byte(is));
            outputStream.close();
        } catch (IOException e) {
            log.error("downloadExcel exception", e);
            throw new ServiceException(FileErrorCode.FILE_DOWNLOAD_ERROR);
        }
    }

    /**
     * 流转换字节
     *
     * @param is 输入流
     * @return 转换后的字节
     */
    public static byte[] file2byte(InputStream is) {
        byte[] buffer;
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] b = new byte[1024];
            int n;
            while ((n = is.read(b)) != -1) {
                bos.write(b, 0, n);
            }
            is.close();
            bos.close();
            buffer = bos.toByteArray();
        } catch (IOException e) {
            log.error("downloadExcel exception file2byte", e);
            throw new ServiceException(FileErrorCode.FILE_DOWNLOAD_ERROR);
        }
        return buffer;
    }

}
