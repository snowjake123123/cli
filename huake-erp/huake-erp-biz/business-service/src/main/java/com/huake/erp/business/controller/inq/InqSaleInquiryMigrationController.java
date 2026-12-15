package com.huake.erp.business.controller.inq;

import com.huake.erp.business.service.inq.InqInquiryMigrationService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 销售询价表 服务类
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inq/")
@Api(tags = "销售询价单新旧数据迁移控制层(新)")
public class InqSaleInquiryMigrationController {


    @Resource
    private InqInquiryMigrationService inqInquiryMigrationService;

    @ApiOperation("销售询价单信息保存")
    @PostMapping("migration")
    @SysLog(logType = LogEnumType.INSERT, value = "询价单旧数据迁移到新询价单中")
    public BaseResult<Void> migration() {
        return inqInquiryMigrationService.migration();
    }


}
