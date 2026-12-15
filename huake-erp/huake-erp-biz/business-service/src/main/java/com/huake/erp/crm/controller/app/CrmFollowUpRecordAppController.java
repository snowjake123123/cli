package com.huake.erp.crm.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmFollowUpRecordService;
import com.huake.erp.crm.service.app.CrmFollowUpRecordAppService;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordPageSelVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordDeleteVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordQueryCriteriaVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordRespVo;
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
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 移动端客户跟进记录
 *
 * @author heyangyang
 * @since 2024-01-30
 */

@RestController
@Api(tags = "移动端客户跟进记录")
@RequestMapping(ApiUrlConstant.CRM_APP + "/follow/up/record")
public class CrmFollowUpRecordAppController {

    @Resource
    private CrmFollowUpRecordAppService crmFollowUpRecordAppService;

    @Resource
    private CrmFollowUpRecordService crmFollowUpRecordService;

    /**
     * 获取跟进记录中的联系人和分管人信
     *
     * @param customerId 客户id
     * @return 取跟进记录中的联系人和分管人信
     */
    @GetMapping("/query/criteria/{customerId}")
    @ApiOperation("客户跟进记录获取列表页查询条件")
    public BaseResult<CrmFollowUpRecordQueryCriteriaVo> queryCriteria(@PathVariable("customerId") Long customerId) {
        return crmFollowUpRecordAppService.queryCriteria(customerId);
    }

    /**
     * 客户跟进记录分页查询
     *
     * @param pageSelVo 查询条件
     * @return 分页的跟进记录
     */
    @PostMapping("/page")
    @ApiOperation("客户跟进记录分页查询")
    public BaseResult<Page<CrmFollowUpRecordRespVo>> page(
            @RequestBody @Validated CrmFollowUpRecordPageSelVo pageSelVo) {
        return crmFollowUpRecordService.page(pageSelVo);
    }

    /**
     * 批量删除指导建议
     *
     * @param deleteVo 删除参数
     * @return 删除
     */
    @PostMapping("/delete")
    @ApiOperation("客户跟进记录删除")
    @SysLog(value = "客户跟进记录删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody @Validated CrmFollowUpRecordDeleteVo deleteVo) {
        return crmFollowUpRecordAppService.delete(deleteVo);
    }

}
