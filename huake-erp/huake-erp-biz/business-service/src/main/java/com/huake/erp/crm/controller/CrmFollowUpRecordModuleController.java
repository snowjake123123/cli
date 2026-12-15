package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmFollowUpRecordModuleService;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordModuleDelReqVo;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordModulePageSelVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordModuleMethodRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordModuleRespVo;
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
 * 客户跟进记录
 *
 * @author heyangyang
 * @since 2023-04-12
 */
@RestController
@Api(tags = "客户跟进记录模块")
@RequestMapping(ApiUrlConstant.CRM + "follow_up/record/module")
public class CrmFollowUpRecordModuleController {

    @Resource
    private CrmFollowUpRecordModuleService crmFollowUpRecordModuleService;

    /**
     * 模块客户跟进记录查询
     *
     * @param pageSelVo 查询条件
     * @return 客户跟进
     */
    @PostMapping("/page")
    @ApiOperation("模块客户跟进记录分页查询")
    public BaseResult<Page<CrmFollowUpRecordModuleRespVo>> modulePage(@RequestBody @Validated CrmFollowUpRecordModulePageSelVo pageSelVo) {
        return crmFollowUpRecordModuleService.page(pageSelVo);
    }

    /**
     * 客户跟进方式数量获取
     *
     * @param pageSelVo 查询条件
     * @return 客户跟进方式数量获取
     */
    @PostMapping("/count")
    @ApiOperation("客户跟进方式数量获取")
    public BaseResult<List<CrmFollowUpRecordModuleMethodRespVo>> count(@RequestBody @Validated CrmFollowUpRecordModulePageSelVo pageSelVo) {
        return crmFollowUpRecordModuleService.count(pageSelVo);
    }

    /**
     * 批量删除跟进记录
     */
    @PostMapping("delete")
    @ApiOperation("批量删除跟进记录")
    public BaseResult<Boolean> delete(@RequestBody @Validated List<CrmFollowUpRecordModuleDelReqVo> delReqVos) {
        return crmFollowUpRecordModuleService.delete(delReqVos);
    }

}
