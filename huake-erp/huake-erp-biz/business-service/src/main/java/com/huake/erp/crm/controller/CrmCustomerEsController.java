package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.service.es.CrmPrivateEsService;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysOrganizationService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 客户ES控制器
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.CRM + "custom/es")
@Api(tags = "客户ES控制器")
public class CrmCustomerEsController {

    @Resource
    private CrmCustomerEsService crmCustomerEsService;
    @Resource
    private CrmPrivateEsService crmPrivateEsService;
    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private SysOrganizationService sysOrganizationService;

    @ApiOperation("保存数据到es")
    @PostMapping("/indexEsCustomer/{id}")
    public BaseResult<CrmCustomerBaseEsVo> indexEsCustomer(@PathVariable("id") Long customerId) {
        CrmCustomerBaseEsVo crmCustomerBaseEsVo = crmCustomerEsService.buildAndSaveCustomerToEs(customerId);
        return BaseResult.ofSuccess(crmCustomerBaseEsVo);
    }

//    @ApiOperation("多线程同步数据到es")
//    @PostMapping("/batchSaveEsCustomer")
//    public BaseResult<Object> batchSaveEsCustomer() {
//        crmCustomerEsService.syncCustomerToEs();
//        return BaseResult.ofSuccess();
//    }

//    @ApiOperation("多线程高性能同步数据到es")
//    @PostMapping("/batchSaveEsCustomer2")
//    public BaseResult<Object> batchSaveEsCustomer2() {
//        crmCustomerEsService.syncCustomerToEs2();
//        return BaseResult.ofSuccess();
//    }

//    @ApiOperation("单线程同步数据到es")
//    @PostMapping("/batchSaveEsCustomer3")
//    public BaseResult<Object> batchSaveEsCustomer3() {
//        crmCustomerEsService.syncCustomerToEs3();
//        return BaseResult.ofSuccess();
//    }

    @ApiOperation("分页查询es数据")
    @PostMapping("/pageEsCustomer")
    public BaseResult<Page<CrmCustomerListVo>> pageEsCustomer(
            @RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        crmCustomerBasePageSelVo.setOrgId(user.getOrgId());
        crmCustomerBasePageSelVo.setTenantId(user.getTenantId());
        Page<CrmCustomerListVo> pages = crmPrivateEsService.pageCustomerFromEs(crmCustomerBasePageSelVo);
        return BaseResult.ofSuccess(pages);
    }

//    @ApiOperation("比较es和数据库中的不一致数据,type：0:私海1:公海池2:客户池3:黑名单")
//    @PostMapping("/compareEsAndMysqlCustomer/{type}")
//    public BaseResult<List<Long>> compareEsAndMysqlCustomer(@PathVariable("type") String type) {
//        crmCustomerEsService.compareEsAndMysqlCustomer(type)
//        return BaseResult.ofSuccess();
//    }

    /**
     * 提交指定组织的全量同步。
     *
     * @param orgId 组织 ID
     * @return 同步提交结果
     */
    @ApiOperation("提交单个组织客户全量同步任务")
    @PostMapping("/batchSaveEsCustomerByOrgId/{orgId}")
    public BaseResult<Object> batchSaveEsCustomerByOrgId(@PathVariable Long orgId) {
        crmCustomerEsService.syncCustomerToEsByOrgId(orgId);
        return BaseResult.ofSuccess();
    }

    @ApiOperation("单个组织重建es索引并同步数据")
    @PostMapping("/rebuildIndexAndSyncDataByOrgId/{orgId}")
    public BaseResult<Object> rebuildIndexAndSyncDataByOrgId(@PathVariable Long orgId) {
        crmCustomerEsService.rebuildEsIndexAndSyncData(orgId);
        return BaseResult.ofSuccess();
    }

    @ApiOperation("单个组织重建es索引")
    @PostMapping("/rebuildIndexByOrgId/{orgId}")
    public BaseResult<Object> rebuildIndexByOrgId(@PathVariable Long orgId) {
        return BaseResult.ofSuccess(elasticSearchUtils.createCrmIndex(orgId));
    }

    @ApiOperation("单个组织新建es索引--管理端使用")
    @PostMapping("/createIndexByOrgId/{orgId}")
    public BaseResult<Object> createIndexByOrgId(@PathVariable Long orgId) {
        return BaseResult.ofSuccess(elasticSearchUtils.createCrmIndex(orgId));
    }

    @ApiOperation("创建es索引模板")
    @PostMapping("/createIndexTemplate")
    public BaseResult<Object> createIndexTemplate() {
        elasticSearchUtils.createTemplate(ElasticSearchUtils.CRM_TEMPLATE_NAME, ElasticSearchUtils.CRM_INDEX_PATTERNS,
                ElasticSearchUtils.CRM_TEMPLATE_ALIAS, ElasticSearchUtils.CRM_TEMPLATE_MAPPING_PATH, ElasticSearchUtils.CRM_TEMPLATE_SETTING_PATH);
        return BaseResult.ofSuccess();
    }

    @ApiOperation("获取某个别名下的所有ES索引")
    @GetMapping("/getAllIndexNameByAlias/{alias}")
    public BaseResult<Object> getAllIndexNameByAlias(@PathVariable String alias) {
        return BaseResult.ofSuccess(elasticSearchUtils.getAllIndexNameByAlias(alias));
    }

    /**
     * 在现有索引中提交各组织的同步任务。
     *
     * @return 同步提交结果
     */
    @ApiOperation("不删除索引同步所有组织数据到es")
    @PostMapping("/batchSaveEsCustomerNoDel")
    public BaseResult<Object> batchSaveEsCustomerNoDel() {
        // 获取所有的租户
        Map<Long, Long> allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
        for (Map.Entry<Long, Long> orgEntry : allOrganizationMap.entrySet()) {
            Long orgId = orgEntry.getKey();
            crmCustomerEsService.syncCustomerToEsByOrgId(orgId, orgEntry.getValue());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 重建组织索引并提交同步任务。
     *
     * @return 同步提交结果
     */
    @ApiOperation("删除索引同步所有组织数据到es")
    @PostMapping("/batchSaveEsCustomerDel")
    public BaseResult<Object> batchSaveEsCustomerDel() {
        // 获取所有的租户
        Map<Long, Long> allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
        for (Map.Entry<Long, Long> orgEntry : allOrganizationMap.entrySet()) {
            Long orgId = orgEntry.getKey();
            crmCustomerEsService.rebuildEsIndexAndSyncData(orgId, orgEntry.getValue());
        }
        return BaseResult.ofSuccess();
    }

    @ApiOperation("删除es索引")
    @PostMapping("/deleteESCustomer/{index}")
    public BaseResult<Object> deleteESCustomer(@PathVariable String index) {
        elasticSearchUtils.delete(index);
        return BaseResult.ofSuccess();
    }

    @ApiOperation("所有组织重建Es(包含删除原有索引、重建模板、重建索引及数据）,参数排除的组织id集合（可不传）")
    @PostMapping("/rebuildEs")
    public BaseResult<Object> rebuildEsCustomer(@RequestBody(required = false) List<Long> excludeOrgIds) {
        crmCustomerEsService.rebuildEsForExcludeOrg(excludeOrgIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 增量同步mapping到所有存量客户索引（不重建索引），发版后管理端可随时补跑，幂等。
     * <p>
     * 免认证：新增接口按约定使用 {@link IgnoreAuth}（{@code /crm/custom/es/**} 亦已在 RequestUrlIgnoreConfig 通配放行）。
     */
    @IgnoreAuth
    @ApiOperation("增量同步mapping到所有存量客户索引（不重建索引），发版后管理端可随时补跑，幂等")
    @PostMapping("/applyMappingIncrement")
    public BaseResult<Object> applyMappingIncrement() {
        return BaseResult.ofSuccess(crmCustomerEsService.applyMappingIncrement());
    }
}
