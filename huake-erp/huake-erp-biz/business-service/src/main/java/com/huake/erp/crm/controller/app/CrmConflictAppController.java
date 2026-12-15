package com.huake.erp.crm.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.app.CrmConflictAppService;
import com.huake.erp.crm.vo.req.app.CrmConflictPageAppReqVo;
import com.huake.erp.crm.vo.resp.app.CrmConflictPageAppRespVo;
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
 * 冲突查询控制层
 *
 * @author heyangyang
 * @since 2024-02-01
 */

@RestController
@RequestMapping(ApiUrlConstant.CRM_APP + "conflict")
@Api(tags = "移动端客户冲突查询")
public class CrmConflictAppController {

    @Resource
    private CrmConflictAppService crmConflictAppService;

    /**
     * 移动端客户冲突分页查询
     *
     * @param reqVo 查询条件
     * @return 分页查询结果
     */
    @PostMapping("page")
    @ApiOperation("移动端客户冲突分页查询")
    public BaseResult<Page<CrmConflictPageAppRespVo>> page(@RequestBody CrmConflictPageAppReqVo reqVo) {
        return crmConflictAppService.page(reqVo);
    }

}
