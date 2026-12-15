package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.service.CrmOperationRecordService;
import com.huake.erp.crm.vo.req.CrmOperationRecordPageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 客户操作记录表 服务类
 *
 * @author heyangyang
 * @since 2023-03-17
 */
@RestController
@Api(tags = "客户操作记录")
@RequestMapping(ApiUrlConstant.CRM + "operation/record")
public class CrmOperationRecordController {

    @Resource
    private CrmOperationRecordService crmOperationRecordService;

    /**
     * 分页查询客户操作记录
     *
     * @param page 客户查询条件信息
     * @return 客户操作记录
     */
    @PostMapping(value = "/page")
    @ApiOperation("客户操作记录查询")
    public BaseResult<Page<CrmOperationRecord>> pageCrmOperationRecord(@RequestBody CrmOperationRecordPageVo page) {
        return crmOperationRecordService.pageCrmOperationRecord(page);
    }

    /**
     * 操作类型动态漏斗
     *
     * @param page 客户查询条件信息
     * @return 操作类型动态漏斗
     */
    @PostMapping(value = "/funnel/operateType")
    @ApiOperation("操作类型动态漏斗")
    public BaseResult<Page<DownListVo>> funnelOperateType(@RequestBody CrmOperationRecordPageVo page) {
        return crmOperationRecordService.funnelOperateType(page);
    }

}
