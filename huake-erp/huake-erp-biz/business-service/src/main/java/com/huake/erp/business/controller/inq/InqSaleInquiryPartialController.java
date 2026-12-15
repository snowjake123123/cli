package com.huake.erp.business.controller.inq;

import com.huake.erp.business.service.inq.InqSaleInquiryPartialService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.inq.InqSaleCustomerReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryInquirerVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryParticipantVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductAttachVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryStatusVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 销售询价单局部信息更新
 *
 * @author heyangyang
 * @since 2026-01-13
 */

@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inq/sale/edit/partial")
@Api(tags = "销售询价单局部更新控制层(新)")
public class InqSaleInquiryPartialController {

    @Resource
    private InqSaleInquiryPartialService inqSaleInquiryPartialService;

    @ApiOperation("询价单基础信息修改")
    @PostMapping("base")
    @SysLog(logType = LogEnumType.UPDATE, value = "询价单基础信息修改")
    public BaseResult<Void> editBase(@Validated @RequestBody EditPartialVo partialVo) {
        return inqSaleInquiryPartialService.editBase(partialVo);
    }

    @ApiOperation("销售询价单产品调整")
    @PostMapping("base/customer")
    @SysLog(logType = LogEnumType.UPDATE, value = "销售询价单客户信息调整")
    public BaseResult<Void> editCustomer(@Validated @RequestBody InqSaleCustomerReqVo customerReqVo) {
        return inqSaleInquiryPartialService.editCustomer(customerReqVo);
    }

    @ApiOperation("询价单基础信息报价有效期")
    @PostMapping("base/quotation/validity")
    @SysLog(logType = LogEnumType.UPDATE, value = "询价单基础信息修改")
    public BaseResult<InqSaleInquiryRespVo> editQuotationValidity(@Validated @RequestBody EditPartialVo partialVo) {
        return inqSaleInquiryPartialService.editQuotationValidity(partialVo);
    }

    @ApiOperation("询价单产品信息修改")
    @PostMapping("product")
    @SysLog(logType = LogEnumType.UPDATE, value = "询价单产品信息局部修改")
    public BaseResult<Void> editProduct(@Validated @RequestBody EditPartialVo partialVo) {
        return inqSaleInquiryPartialService.editProduct(partialVo);
    }

    @ApiOperation("更新产品附件信息")
    @PostMapping("product/attach")
    @SysLog(logType = LogEnumType.UPDATE, value = "更新产品附件信息")
    public BaseResult<List<BizFileResp>> editProductAttach(@Validated @RequestBody InqSaleInquiryProductAttachVo attrVo) {
        return inqSaleInquiryPartialService.editProductAttach(attrVo);
    }

    @ApiOperation("更新产品数量信息")
    @PostMapping("product/count")
    @SysLog(logType = LogEnumType.UPDATE, value = "更新产品数量信息")
    public BaseResult<Void> editProductCount(@Validated @RequestBody EditPartialVo partialVo) {
        return inqSaleInquiryPartialService.editProductCount(partialVo);
    }

    @ApiOperation("更新产品报价信息")
    @PostMapping("product/quote")
    @SysLog(logType = LogEnumType.UPDATE, value = "更新产品报价信息")
    public BaseResult<Void> editProductQuote(@Validated @RequestBody EditPartialVo partialVo) {
        return inqSaleInquiryPartialService.editProductQuote(partialVo);
    }

    @ApiOperation("更改参与人信息")
    @PostMapping("participant")
    @SysLog(logType = LogEnumType.UPDATE, value = "更改参与人信息")
    public BaseResult<Long> editParticipant(@RequestBody InqSaleInquiryParticipantVo participantVo) {
        return inqSaleInquiryPartialService.editParticipant(participantVo);
    }

    @ApiOperation("更改询价人")
    @PostMapping("inquirer")
    @SysLog(logType = LogEnumType.UPDATE, value = "更改询价人")
    public BaseResult<Long> editInquirer(@Validated @RequestBody InqSaleInquiryInquirerVo inquirerVo) {
        return inqSaleInquiryPartialService.editInquirer(inquirerVo);
    }

    @ApiOperation("更新询价单状态")
    @PostMapping("status")
    @SysLog(logType = LogEnumType.UPDATE, value = "更新询价单状态")
    public BaseResult<Long> editStatus(@Validated @RequestBody InqSaleInquiryStatusVo statusVo) {
        return inqSaleInquiryPartialService.editStatus(statusVo);
    }

    @ApiOperation("销售询价单币别更改")
    @PostMapping("currency")
    @SysLog(logType = LogEnumType.UPDATE, value = "销售询价单币别更改")
    public BaseResult<Long> editCurrency(@Validated @RequestBody EditPartialVo partialVo) {
        return inqSaleInquiryPartialService.editCurrency(partialVo);
    }

}
