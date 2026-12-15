package com.huake.erp.business.controller.inq;

import com.huake.erp.business.service.inq.InqSaleInquiryPdCountService;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryPdCountInsertVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * 单位数据
 *
 * @author heyangyang
 * @since 2026-01-13
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inq/sale/product/count")
@Api(tags = "销售询价单产品数量单位控制层(新)")
public class InqSaleInquiryPdCountController {

    @Resource
    private InqSaleInquiryPdCountService inqSaleInquiryPdCountService;

    @ApiOperation("销售询价单产品数量信息保存")
    @PostMapping("save")
    @SysLog(logType = LogEnumType.INSERT, value = "销售询价单信息保存")
    public BaseResult<Long> save(@Validated @RequestBody InqSaleInquiryPdCountInsertVo insertVo) {
        return inqSaleInquiryPdCountService.insert(insertVo);
    }

    @ApiOperation("批量删除产品数量单位信息")
    @PostMapping("delete/batch")
    @SysLog(logType = LogEnumType.DEL, value = "批量删除产品数量单位信息")
    public BaseResult<List<Long>> deleteBatch(@RequestBody List<Long> inquiryIdList) {
        return inqSaleInquiryPdCountService.deleteBatch(inquiryIdList);
    }

}
