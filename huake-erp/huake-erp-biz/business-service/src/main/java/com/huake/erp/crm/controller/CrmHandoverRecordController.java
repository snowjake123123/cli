package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmHandoverRecord;
import com.huake.erp.crm.service.CrmHandoverRecordService;
import com.huake.erp.crm.vo.req.CrmHandoverRecordPageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 客户交接记录表 服务类
 *
 * @author heyangyang
 * @since 2023-03-20
 */
@RestController
@Api(tags = "客户交接记录表")
@RequestMapping(ApiUrlConstant.CRM + "handover/record")
public class CrmHandoverRecordController {

    @Resource
    private CrmHandoverRecordService crmHandoverRecordService;

    /**
     * 分页查询客户交接记录
     *
     * @param page 客户查询条件信息
     * @return 客户交接记录
     */
    @PostMapping(value = "/page")
    @ApiOperation("客户交接记录查询")
    public BaseResult<Page<CrmHandoverRecord>> getOpenPoolList(@RequestBody CrmHandoverRecordPageVo page) {
        return crmHandoverRecordService.pageCrmOperationRecord(page);
    }

}
