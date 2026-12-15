package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmCustomerWebsiteCleanService;
import com.huake.erp.crm.service.CrmDuplicateScanExecutor;
import com.huake.erp.crm.service.CrmDuplicateService;
import com.huake.erp.crm.vo.req.CrmDuplicateGroupDetailReqVo;
import com.huake.erp.crm.vo.req.CrmDuplicateGroupReqVo;
import com.huake.erp.crm.vo.resp.CrmDuplicateGroupDetailRespVo;
import com.huake.erp.crm.vo.resp.CrmDuplicateGroupRespVo;
import com.huake.erp.crm.vo.resp.CrmDuplicateOverviewRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownInfoListVo;
import com.huake.erp.security.model.SecurityUserInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 重复客户管理
 *
 * @author lwk
 * @since 2026-03-04
 */
@Api(tags = "重复客户管理")
@RestController
@RequestMapping(ApiUrlConstant.CRM + "custom/duplicate")
public class CrmDuplicateController {

    @Resource
    private CrmDuplicateService crmDuplicateService;
    @Resource
    private CrmCustomerWebsiteCleanService crmCustomerWebsiteCleanService;
    @Resource
    private CrmDuplicateScanExecutor crmDuplicateScanExecutor;

    @ApiOperation("概览统计")
    @PostMapping("/overview")
    public BaseResult<CrmDuplicateOverviewRespVo> overview() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return crmDuplicateService.getOverview(user.getOrgId(), user.getTenantId());
    }

    @ApiOperation("重复客户列表")
    @PostMapping("/list")
    public BaseResult<Page<CrmDuplicateGroupRespVo>> list(@RequestBody CrmDuplicateGroupReqVo reqVo) {
        return crmDuplicateService.getGroupList(reqVo);
    }

    @ApiOperation("冲突组详情（抽屉头信息）")
    @PostMapping("/detail/{groupId}")
    public BaseResult<CrmDuplicateGroupDetailRespVo> detail(@PathVariable Long groupId) {
        return crmDuplicateService.getGroupDetail(groupId);
    }

    @ApiOperation("冲突组详情卡片（支持滚动分页）")
    @PostMapping("/detail/cards")
    public BaseResult<Page<CrmDuplicateGroupDetailRespVo.CustomerCard>> detailCards(@RequestBody CrmDuplicateGroupDetailReqVo reqVo) {
        return crmDuplicateService.getGroupCustomerCards(reqVo);
    }

    @ApiOperation("忽略冲突组")
    @PostMapping("/ignore/{groupId}")
    public BaseResult<Object> ignore(@PathVariable Long groupId) {
        return crmDuplicateService.ignoreGroup(groupId);
    }

    @ApiOperation("重复字段动态漏斗")
    @PostMapping("/funnel/duplicateField")
    public BaseResult<Page<DownInfoListVo>> funnelDuplicateField(@RequestBody CrmDuplicateGroupReqVo reqVo) {
        return crmDuplicateService.funnelDuplicateField(reqVo);
    }

    @ApiOperation("客户网站清洗")
    @PostMapping("/website/clean")
    public BaseResult<Object> cleanWebsite(@RequestBody(required = false) List<Long> orgIds) {
        crmCustomerWebsiteCleanService.rebuildByOrgIds(orgIds);
        return BaseResult.ofSuccess();
    }

    @GetMapping("/test-scan")
    public BaseResult<Object> testScan() {
        SecurityUserInfo user = SecurityUtil.getUser();
        crmDuplicateScanExecutor.scanDuplicateCustomers(1749632932027936768L, 1749632931772084224L);
        return BaseResult.ofSuccess("扫描结束");
    }
}
