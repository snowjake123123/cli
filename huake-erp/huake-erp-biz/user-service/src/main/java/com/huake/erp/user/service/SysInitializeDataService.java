package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.exceptions.UtilException;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.google.common.collect.Lists;
import com.huake.erp.asset.entity.AssetCategory;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.co.entity.CoConferenceProfile;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.perf.PerfIndicatorInfoManagement;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.ContractTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.entity.SysContractCategory;
import com.huake.erp.model.system.enums.ContractBusinessCategoryEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysMenuPermissionCopyReq;
import com.huake.erp.product.entity.PdBomCategory;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.entity.ProductIndustryCategory;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.constant.InitConstant;
import com.huake.erp.user.dao.PerfIndicatorInfoInitMgtMapper;
import com.huake.erp.user.dao.SysBuildInRoleMapper;
import com.huake.erp.user.dao.SysInitializeDataMapper;
import com.huake.erp.user.dao.SysOrganizationMapper;
import com.huake.erp.user.dao.SysPostDeptMapper;
import com.huake.erp.user.entity.SysBuildInDept;
import com.huake.erp.user.entity.SysBuildInPost;
import com.huake.erp.user.entity.SysBuildInPostDept;
import com.huake.erp.user.entity.SysBuildInRole;
import com.huake.erp.user.entity.SysBuildInRoleDept;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysPostDept;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysRoleDept;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.vo.resp.SysRoleMenuVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 组织内置数据初始化业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-26
 */
@Service
@Slf4j
public class SysInitializeDataService {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysInitializeDataMapper initDataMapper;
    @Resource
    private CoCommonService coCommonService;
    @Resource
    private SysOrganizationMapper organizationMapper;
    @Resource
    private SysWarehouseCommonService sysWarehouseCommonService;
    @Resource
    private MMailBrandService mMailBrandService;
    @Resource
    private SysRoleService sysRoleService;
    @Resource
    private SysRoleMenuService roleMenuService;
    @Resource
    private IService<SysCodeRuleBill> codeRuleBillService = SpringUtil.getBean("codeRuleBillService");
    @Resource
    private SysDeptService deptService;
    @Resource
    private SysPostService postService;
    @Resource
    private SysPostDeptMapper postDeptMapper;
    @Resource
    private SysBuildInRoleMapper buildInRoleMapper;
    @Resource
    private SysMenuPermissionService sysMenuPermissionService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private PerfIndicatorInfoInitMgtMapper perfIndicatorInfoInitMgtMapper;

    /**
     * 风控初始化接口地址（可选）。为空时按优先级：server.host 网关地址 → 直连 jh-risk-biz:8077
     */
    @Value("${jh-risk.base-url:}")
    private String riskInitBaseUrl;

    /**
     * 网关对外地址（k8s 环境由 ConfigMap server_host 注入，如 https://test.jiufire.lc）
     */
    @Value("${server.host:}")
    private String serverHost;

    /**
     * 新建组织时初始化该组织的默认业务数据：各域「未分组」分类、仓库、邮箱品牌、默认生产厂家、
     * 组织管理员/总经理角色与菜单、会议/工作时间/线索/权重/客户冲突等基础配置。
     * 全部按 {@code tenantId + orgId} 落库，单事务执行——任一步失败整体回滚，不留半初始化的组织。
     *
     * @param user            操作人（当前未参与取数，仅保留调用侧传入的登录人上下文）
     * @param sysOrganization 新建的组织
     * @param pvId            产品版本 id，决定角色可绑定的菜单集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void initData(SecurityUserInfo user, SysOrganization sysOrganization, Long pvId) {
        Long orgId = sysOrganization.getOrgId();
        Long tenantId = sysOrganization.getTenantId();
        log.info("Initialize the organization data，orgId：{}", orgId);
        // 初始化业务伙伴分类（未分组）
        initBpCategory(tenantId, orgId);
        // 初始化协同办公-我的分类
        coCommonService.initCoCategory(tenantId, orgId);
        // 初始化仓库信息(必须要先初始化编码规则才可）
        sysWarehouseCommonService.initWarehouse(tenantId, orgId);
        // 初始化内置邮箱品牌
        mMailBrandService.initMailBrand(tenantId, orgId);
        //初始化默认生产厂家
        long supplierId = IdWorker.getId();
        organizationMapper.insertSupplier(supplierId, sysOrganization);
        // 初始化主营行业分类（未分组）
        initIndustryCategory(tenantId, orgId);
        // 初始化产品分类（未分组）
        initProductCategory(tenantId, orgId);
        // 初始化BOM分类（未分组）
        initBomCategory(tenantId, orgId);
        // 初始化合同分类（未分组：行政/业务/商务）
        initContractCategory(tenantId, orgId);
        // 初始化资产分类（未分组）
        initAssetCategory(tenantId, orgId);
        // 初始化组织管理员和组织总经理角色
        Long gmRoleId = initOrgRole(tenantId, orgId, pvId);
        // 初始化会议管理 信息管理数据
        initMeetingInfoManager(tenantId, orgId);
        // 初始化EDM标签、EDM模板
        initEdmTagAndEdmTemplate(tenantId, orgId);
        // 初始化工作时间设置
        initWorkTime(tenantId, orgId);
        // 初始化线索规则设置
        initClueRule(tenantId, orgId);
        // 初始化指标中权重信息
        initIndicatorWeight(tenantId, orgId);
        // 初始化客户冲突配置
        initCrmConflictConfig(tenantId, orgId);
        // 通知风控服务预置风控基础配置（受控模块/滑块规则/梯次/总经理角色白名单），失败不阻断主流程
        initRiskOrgConfig(tenantId, orgId, gmRoleId);
        //异步线程 初始化预置部门、岗位、角色及角色权限
        threadPoolTaskExecutor.execute(() -> {
            //初始化 预置部门及预置岗位
            Map<Long, Long> deptIdMap = initDeptAndPostInfo(tenantId, orgId);
            //初始化 预置角色级角色权限
            initOrgRoleAndPermissionInfo(tenantId, orgId, deptIdMap);
            // 初始化 创建ES索引
            initEsIndex(orgId, tenantId);
            // 初始化预置岗位序列
            initSysDefaultPostSeq(tenantId, orgId);
            // 初始化预置职级
            initSysDefaultGrade(tenantId, orgId);
            // 初始化预置的关键维度库
            initSysDefaultGradeStandardDimensionLib(tenantId, orgId);
            // 初始化预置的入围标准库
            initSysDefaultGradeStandardItemLib(tenantId, orgId);
            // 初始化职级设置
            initDefaultGradeSetting(tenantId, orgId);
            // 初始化职级映射
            initDefaultGradeMapping(tenantId, orgId);
            // 初始化默认班次（PRD 3.3.8 验收场景"初始班次"）
            initDefaultShift(tenantId, orgId);
            // 初始化默认假期类型（PRD 3.4.3：新组织生成 9 条已启用假期）
            initDefaultLeaveTypes(tenantId, orgId);
            // 初始化法定节假日（过去三年、当年、次年；失败由每日节假日任务兜底）
            initHolidays(tenantId, orgId);
            // 初始化签到设置（产品默认值：偏差100米/对比100米/签退时限2小时/仅签退上传等）
            initSignInSetting(tenantId, orgId);
            // 初始化全公司默认加班规则（PRD 3.5.4/3.5.5；负责人留空，由规则分页懒回填总经理）
            initDefaultOvertimeRule(tenantId, orgId);
            // 防作弊初始化放在既有初始化之后，避免新增步骤失败影响原有初始化链路
            initAntiCheat(tenantId, orgId);
        });
    }

    /**
     * 通知风控服务为该组织预置基础配置（幂等），失败仅告警不阻断新建租户流程
     * <p>优先经网关统一入口（/api/system/risk/org/init，网关 Nacos 服务发现路由到 jh-risk，无需写死端口）；
     * 网关地址缺失时兜底直连 jh-risk 服务内部地址</p>
     */
    private void initRiskOrgConfig(Long tenantId, Long orgId, Long gmRoleId) {
        try {
            String baseUrl = resolveRiskInitBaseUrl();
            JSONObject body = new JSONObject();
            body.put("orgId", orgId);
            body.put("tenantId", tenantId);
            if (gmRoleId != null) {
                body.put("gmRoleId", gmRoleId);
            }
            HttpResponse resp = HttpRequest.post(baseUrl + "/system/risk/org/init")
                    .timeout(5000)
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .body(body.toJSONString())
                    .execute();
            log.info("风控组织初始化响应，orgId={}, url={}, status={}, resp={}", orgId, baseUrl, resp.getStatus(), resp.body());
            // 校验业务返回码，非成功时明确告警便于排查
            if (resp.isOk()) {
                JSONObject result = JSONObject.parseObject(resp.body());
                Integer code = result == null ? null : result.getInteger("code");
                if (code == null || code != 200) {
                    log.warn("风控组织初始化业务失败，orgId={}, tenantId={}, code={}, msg={}",
                            orgId, tenantId, code, result == null ? null : result.getString("message"));
                }
            } else {
                log.warn("风控组织初始化 HTTP 失败，orgId={}, tenantId={}, status={}", orgId, tenantId, resp.getStatus());
            }
        } catch (Exception e) {
            log.warn("风控组织初始化调用失败，orgId={}, tenantId={}, 请确认网关/风控服务可达", orgId, tenantId, e);
        }
    }

    /**
     * 解析风控初始化接口地址：显式配置 jh-risk.base-url > 网关 server.host+/api > 直连 jh-risk-biz:8077
     */
    private String resolveRiskInitBaseUrl() {
        if (StrUtil.isNotBlank(riskInitBaseUrl)) {
            return StrUtil.removeSuffix(riskInitBaseUrl, "/");
        }
        if (StrUtil.isNotBlank(serverHost)) {
            return StrUtil.removeSuffix(serverHost, "/") + "/api";
        }
        // 兜底：直连 jh-risk 服务内部地址（必须带 8077 端口，jh-risk server.port=8077）
        return "http://jh-risk-biz:8077";
    }

    /**
     * 初始化新组织的客户索引，并同步待跟进查询所需数据。
     */
    private void initEsIndex(Long orgId, Long tenantId) {
        Object customerEsService = SpringUtil.getBean("crmCustomerEsService");
        ReflectUtil.invoke(customerEsService, "rebuildEsIndexAndSyncData", orgId, tenantId);
    }

    private void initClueRule(Long tenantId, Long orgId) {
        Object boClueRuleService = SpringUtil.getBean("boClueRuleService");
        ReflectUtil.invoke(boClueRuleService, "initData", tenantId, orgId);
    }

    private void initWorkTime(Long tenantId, Long orgId) {
        Object workTimeService = SpringUtil.getBean("coWorkTimeService");
        ReflectUtil.invoke(workTimeService, "initData", tenantId, orgId);
    }

    private void initEdmTagAndEdmTemplate(Long tenantId, Long orgId) {
        Object edmTagService = SpringUtil.getBean("edmTagService");
        ReflectUtil.invoke(edmTagService, "copyTag2Org", tenantId, orgId);
        Object edmMailTemplateService = SpringUtil.getBean("edmMailTemplateService");
        ReflectUtil.invoke(edmMailTemplateService, "copyTemplate2Org", tenantId, orgId);
    }

    public void initCrmConflictConfig(Long tenantId, Long orgId) {
        Object customerConflictConfigService = SpringUtil.getBean("crmCustomerConflictConfigService");
        ReflectUtil.invoke(customerConflictConfigService, "initCrmConflictConfig", tenantId, orgId);
    }

    public void initSysDefaultPostSeq(Long tenantId, Long orgId) {
        Object sysDefaultPostSeqService = SpringUtil.getBean("sysPostSeqService");
        ReflectUtil.invoke(sysDefaultPostSeqService, "initData", tenantId, orgId);
    }

    public void initSysDefaultGrade(Long tenantId, Long orgId) {
        Object sysDefaultGradeService = SpringUtil.getBean("hrGradeChannelService");
        ReflectUtil.invoke(sysDefaultGradeService, "initData", tenantId, orgId);
    }

    public void initSysDefaultGradeStandardDimensionLib(Long tenantId, Long orgId) {
        Object sysDefaultGradeService = SpringUtil.getBean("hrGradeStandardDimensionLibService");
        ReflectUtil.invoke(sysDefaultGradeService, "initData", tenantId, orgId);
    }

    public void initSysDefaultGradeStandardItemLib(Long tenantId, Long orgId) {
        Object sysDefaultGradeService = SpringUtil.getBean("hrGradeStandardItemLibService");
        ReflectUtil.invoke(sysDefaultGradeService, "initData", tenantId, orgId);
    }

    public void initDefaultGradeSetting(Long tenantId, Long orgId) {
        Object sysDefaultGradeService = SpringUtil.getBean("hrGradeSettingService");
        ReflectUtil.invoke(sysDefaultGradeService, "initSettings", tenantId, orgId);
    }

    private void initDefaultGradeMapping(Long tenantId, Long orgId) {
        Object sysDefaultGradeService = SpringUtil.getBean("hrGradeLevelMappingService");
        ReflectUtil.invoke(sysDefaultGradeService, "initData", tenantId, orgId);
    }

    /**
     * 初始化默认班次（新组织初始化成功时生成：工作日、固定时间班次、09:00-18:00、休息 12:00-13:00）。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    private void initDefaultShift(Long tenantId, Long orgId) {
        Object hrAttInitDataService = SpringUtil.getBean("hrAttInitDataService");
        ReflectUtil.invoke(hrAttInitDataService, "initData", tenantId, orgId);
    }

    /**
     * 初始化默认假期类型（新组织初始化时生成 9 条已启用假期：事假、调休假、年假、病假、产假、产检假、陪产假、婚假、丧假）。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    private void initDefaultLeaveTypes(Long tenantId, Long orgId) {
        Object hrAttInitDataService = SpringUtil.getBean("hrAttInitDataService");
        ReflectUtil.invoke(hrAttInitDataService, "initLeaveTypes", tenantId, orgId);
    }

    /**
     * 初始化法定节假日（新组织初始化时生成过去三年、当年、次年的法定记录；单年失败由每日节假日任务兜底）。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    private void initHolidays(Long tenantId, Long orgId) {
        Object hrAttInitDataService = SpringUtil.getBean("hrAttInitDataService");
        ReflectUtil.invoke(hrAttInitDataService, "initHolidays", tenantId, orgId);
    }

    /**
     * 初始化签到设置（新组织初始化时按产品默认值插入组织级单行配置）。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    private void initSignInSetting(Long tenantId, Long orgId) {
        Object hrAttInitDataService = SpringUtil.getBean("hrAttInitDataService");
        ReflectUtil.invoke(hrAttInitDataService, "initSignInSetting", tenantId, orgId);
    }

    /**
     * 初始化防作弊配置（总开关、代打与换机判定默认开启，设备上限默认 2 台）。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    private void initAntiCheat(Long tenantId, Long orgId) {
        Object hrAttInitDataService = SpringUtil.getBean("hrAttInitDataService");
        ReflectUtil.invoke(hrAttInitDataService, "initAntiCheat", tenantId, orgId);
    }

    /**
     * 初始化全公司默认加班规则（新组织初始化时生成 1 条默认规则 + 3 条日期类型规则）。
     *
     * <p>负责人留空：总经理角色此时刚创建、尚未关联任何用户，由
     * HrAttOvertimeRuleService.page 在规则列表首次打开时懒回填。</p>
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    private void initDefaultOvertimeRule(Long tenantId, Long orgId) {
        Object hrAttInitDataService = SpringUtil.getBean("hrAttInitDataService");
        ReflectUtil.invoke(hrAttInitDataService, "initOvertimeRule", tenantId, orgId);
    }

    /**
     * 初始化角色、角色-权限、角色-部门关系
     *
     * @param tenantId  租户ID
     * @param orgId     组织ID
     * @param deptIdMap 预置部门id与实际部门id的映射关系
     */
    private void initOrgRoleAndPermissionInfo(Long tenantId, Long orgId, Map<Long, Long> deptIdMap) {
        log.info("Initialize the organization role data，orgId：{}", orgId);
        //查询预置的角色列表
        List<SysBuildInRole> allBuildInRole = buildInRoleMapper.getAllBuildInRole();
        List<SysRole> roleList = new ArrayList<>();
        if (CollUtil.isNotEmpty(allBuildInRole)) {
            for (SysBuildInRole sysBuildInRole : allBuildInRole) {
                SysRole sysRole = new SysRole();
                sysRole.setRoleId(IdWorker.getId());
                sysRole.setRoleName(sysBuildInRole.getRoleName());
                sysRole.setRoleCode(sysBuildInRole.getRoleCode());
                sysRole.setRoleType(sysBuildInRole.getRoleType());
                sysRole.setBuildInRoleId(sysBuildInRole.getRoleId());
                sysRole.setRoleStatus(0);
                sysRole.setCreateBy(CommonConstants.SYSTEM_BY);
                sysRole.setCreateTime(new Date());

                sysRole.setOrgId(orgId);
                sysRole.setTenantId(tenantId);
                roleList.add(sysRole);
            }
        }
        sysRoleService.saveBatch(roleList);

        // 复制角色部门数据
        copyRoleDept(roleList, deptIdMap);

        //循环复制内置角色权限
        if (CollUtil.isNotEmpty(roleList)) {
            Map<Long, Long> collect = roleList.stream()
                    .collect(Collectors.toMap(SysRole::getRoleId, SysRole::getBuildInRoleId));
            for (Map.Entry<Long, Long> longLongEntry : collect.entrySet()) {
                SysMenuPermissionCopyReq req = new SysMenuPermissionCopyReq();
                req.setFromRoleId(longLongEntry.getValue());
                req.setToRoleId(longLongEntry.getKey());
                sysMenuPermissionService.copy(req);
            }
        }
    }


    /**
     * 复制角色部门数据
     *
     * @param roleList 组织角色信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void copyRoleDept(List<SysRole> roleList, Map<Long, Long> deptIdMap) {
        if (CollUtil.isEmpty(roleList)) {
            return;
        }
        List<Long> buildInRoleIds = roleList.stream().map(SysRole::getBuildInRoleId).toList();
        // 查询角色部门关联信息
        List<SysBuildInRoleDept> buildInRoleDepts = buildInRoleMapper.getRelationsByRoleIds(buildInRoleIds);
        if (CollUtil.isEmpty(buildInRoleDepts)) {
            return;
        }
        Map<Long, List<SysBuildInRoleDept>> roleDeptMap = buildInRoleDepts.stream().collect(Collectors.groupingBy(SysBuildInRoleDept::getRoleId));

        List<SysRoleDept> list = new ArrayList<>();
        for (SysRole sysRole : roleList) {
            List<SysBuildInRoleDept> roleDepts = roleDeptMap.get(sysRole.getBuildInRoleId());
            if (CollUtil.isEmpty(roleDepts)) {
                continue;
            }
            for (SysBuildInRoleDept dept : roleDepts) {
                SysRoleDept roleDept = new SysRoleDept();
                roleDept.setOrgId(sysRole.getOrgId());
                roleDept.setTenantId(sysRole.getTenantId());
                roleDept.setRoleId(sysRole.getRoleId());
                roleDept.setDeptId(deptIdMap.get(dept.getDeptId()));
                list.add(roleDept);
            }
        }
        if (CollUtil.isNotEmpty(list)) {
            buildInRoleMapper.insertOrgSysRoleDept(list);
        }
    }


    /**
     * 初始化部门、岗位、部门和岗位关系
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @return 预置部门id与实际部门id的映射关系
     */
    private Map<Long, Long> initDeptAndPostInfo(Long tenantId, Long orgId) {
        log.info("Initialize the organization dept  data，orgId：{}", orgId);
        //查询内置数据，并入库
        List<SysBuildInDept> sysBuildInDepts = organizationMapper.selectTemplateDeptData();
        Map<Long, Long> deptMap = new HashMap<>();
        if (CollUtil.isNotEmpty(sysBuildInDepts)) {
            List<SysDept> orgDeptList = new ArrayList<>(sysBuildInDepts.size());
            for (SysBuildInDept sysBuildInDept : sysBuildInDepts) {
                long newDeptId = IdWorker.getId();
                deptMap.put(sysBuildInDept.getDeptId(), newDeptId);
            }
            for (SysBuildInDept sysBuildInDept : sysBuildInDepts) {
                SysDept sysDept = new SysDept();
                sysDept.setDeptName(sysBuildInDept.getDeptName());
                sysDept.setDeptEnName(sysBuildInDept.getDeptEnName());
                sysDept.setDeptOrder(sysBuildInDept.getDeptOrder());
                sysDept.setDeptId(deptMap.get(sysBuildInDept.getDeptId()));
                sysDept.setParentId(deptMap.getOrDefault(sysBuildInDept.getParentId(), 0L));
                sysDept.setDeptStatus(0);
                sysDept.setCreateBy(CommonConstants.SYSTEM_BY);
                sysDept.setCreateTime(new Date());

                sysDept.setOrgId(orgId);
                sysDept.setTenantId(tenantId);

                GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.ORGANIZATIONAL_STRUCTURE, BizSourceBillTypeEnum.ORG_DEPT, sysDept.getDeptId(),
                        sysDept.getDeptCode(), orgId, tenantId);
                try {
                    sysDept.setDeptCode(ReflectUtil.invoke(codeRuleBillService, "getCodeAndValidRepeat", paramVo));
                } catch (UtilException e) {
                    if (e.getCause().getCause() != null) {
                        Throwable cause = e.getCause().getCause();
                        if (cause instanceof ServiceException se) {
                            throw se;
                        }
                    }
                    throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_ERROR, e);
                }
                orgDeptList.add(sysDept);
            }
            deptService.saveBatch(orgDeptList);
        }

        log.info("Initialize the organization post data，orgId：{}", orgId);
        //获取内置岗位信息，并入库
        List<SysBuildInPost> sysBuildInPosts = organizationMapper.selectTemplatePostData();
        Map<Long, Long> postMap = new HashMap<>();
        if (CollUtil.isNotEmpty(sysBuildInPosts)) {
            List<SysPost> orgPostList = new ArrayList<>(sysBuildInPosts.size());
            for (SysBuildInPost sysBuildInPost : sysBuildInPosts) {
                long newPostId = IdWorker.getId();
                postMap.put(sysBuildInPost.getPostId(), newPostId);
            }
            for (SysBuildInPost post : sysBuildInPosts) {
                SysPost sysPost = new SysPost();
                sysPost.setPostName(post.getPostName());
                sysPost.setPostEnName(post.getPostEnName());
                sysPost.setPostId(postMap.get(post.getPostId()));
                sysPost.setParentId(postMap.getOrDefault(post.getParentId(), 0L));
                sysPost.setCreateBy(CommonConstants.SYSTEM_BY);
                sysPost.setCreateTime(new Date());
                sysPost.setPostStatus(0);
                sysPost.setDeleteFlag(0);

                sysPost.setOrgId(orgId);
                sysPost.setTenantId(tenantId);

                GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.POST, BizSourceBillTypeEnum.ORG_POST, sysPost.getPostId(),
                        sysPost.getPostCode(), orgId, tenantId);
                try {
                    sysPost.setPostCode(ReflectUtil.invoke(codeRuleBillService, "getCodeAndValidRepeat", paramVo));
                } catch (UtilException e) {
                    if (e.getCause().getCause() != null) {
                        Throwable cause = e.getCause().getCause();
                        if (cause instanceof ServiceException se) {
                            throw se;
                        }
                    }
                    throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_ERROR, e);
                }
                orgPostList.add(sysPost);
            }
            postService.saveBatch(orgPostList);
        }

        log.info("Initialize the organization post dept relations data，orgId：{}", orgId);
        //获取内置岗位与部门绑定信息，并入库
        if (CollUtil.isNotEmpty(postMap) && CollUtil.isNotEmpty(deptMap)) {
            List<SysBuildInPostDept> sysBuildInPostDepts = organizationMapper
                    .selectTemplatePostDeptDataByDeptIds(CollUtil.newArrayList(deptMap.keySet()));
            if (CollUtil.isNotEmpty(sysBuildInPostDepts)) {
                List<SysPostDept> orgPostDeptList = new ArrayList<>(sysBuildInPostDepts.size());
                for (SysBuildInPostDept sysBuildInPostDept : sysBuildInPostDepts) {
                    SysPostDept sysPostDept = new SysPostDept();
                    sysPostDept.setPostId(postMap.get(sysBuildInPostDept.getPostId()));
                    sysPostDept.setDeptId(deptMap.get(sysBuildInPostDept.getDeptId()));
                    sysPostDept.setOrgId(orgId);
                    sysPostDept.setTenantId(tenantId);
                    orgPostDeptList.add(sysPostDept);
                }
                postDeptMapper.insertPostDept(orgPostDeptList);
            }
        }
        return deptMap;
    }

    private void initMeetingInfoManager(Long tenantId, Long orgId) {
        log.info("Initialize the meeting data，orgId：{}", orgId);
        CoConferenceProfile type = getCoConferenceProfile(NumberConstants.ZERO, "常规会议", orgId, tenantId);
        CoConferenceProfile place = getCoConferenceProfile(NumberConstants.ONE, "1号会议室", orgId, tenantId);
        initDataMapper.initMeetingInfoManager(List.of(type, place));
    }

    private @NotNull CoConferenceProfile getCoConferenceProfile(int infoType,
                                                                String infoName,
                                                                Long orgId,
                                                                Long tenantId) {
        CoConferenceProfile type = new CoConferenceProfile();
        type.setId(IdWorker.getId());
        type.setInfoType(infoType);
        type.setInfoName(infoName);
        type.setInitData(Boolean.TRUE);
        type.setDeleteFlag(0);
        type.setOrgId(orgId);
        type.setTenantId(tenantId);
        type.setCreateBy(CommonConstants.SYSTEM_BY);
        type.setCreateTime(new Date());
        type.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, null));
        type.setUpdateBy(CommonConstants.SYSTEM_BY);
        type.setUpdateTime(new Date());
        return type;
    }

    /**
     * 初始化组织管理员和组织总经理角色
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     * @param pvId     版本id
     * @return 总经理角色ID
     */
    private Long initOrgRole(Long tenantId, Long orgId, Long pvId) {
        log.info("Initialize the organization role，orgId：{}", orgId);
        return initOrgTargetRole(tenantId, orgId, pvId);
    }

    /**
     * 新增组织角色
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     * @param pvId     版本第
     * @return 总经理角色ID
     */
    private Long initOrgTargetRole(Long tenantId, Long orgId, Long pvId) {
        SysRole role = new SysRole();
        role.setRoleCode(RoleTypeEnum.GENERAL_MANAGER.getRoleCode());
        role.setTenantId(tenantId);
        role.setRoleId(IdWorker.getId());
        role.setRoleType(RoleTypeEnum.GENERAL_MANAGER.getRoleType());
        role.setRoleName(RoleTypeEnum.GENERAL_MANAGER.getRoleName());
        role.setOrgId(orgId);
        role.setRoleStatus(EnableDisableEnum.ENABLE.getValue());
        role.setCreateBy(SecurityUtil.getUser().getUserId());
        role.setCreateTime(new Date());
        role.setDeleteFlag(0);
        sysRoleService.getBaseMapper().insert(role);
        Set<Long> menus = roleMenuService.getPvMenuList(pvId);
        if (CollUtil.isEmpty(menus)) {
            return role.getRoleId();
        }
        buildRoleMenu(role, menus);
        return role.getRoleId();
    }

    private void buildRoleMenu(SysRole role, Set<Long> menus) {
        log.info("build the role menu data，roleId：{}", role.getRoleId());
        SysRoleMenuVo roleMenuVo = new SysRoleMenuVo();
        roleMenuVo.setRoleId(role.getRoleId());
        roleMenuVo.setHasMenus(CollUtil.newArrayList(menus));
        roleMenuVo.setRoleName(roleMenuVo.getRoleName());
        roleMenuService.insertRoleMenu(roleMenuVo);
    }

    /**
     * 初始化产品分类（未分组分类）
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    private void initProductCategory(Long tenantId, Long orgId) {
        log.info("Initialize the product category data，orgId：{}", orgId);
        ProductCategory productCategory = new ProductCategory();
        productCategory.setCategoryId(IdWorker.getId());
        productCategory.setCategoryCnName("未分组");
        productCategory.setSort(NumberConstants.TEN_THOUSAND);
        productCategory.setParentId(NumberConstants.LONG_ZERO);
        productCategory.setCreateBy(CommonConstants.SYSTEM_BY);
        productCategory.setCreateTime(new Date());
        productCategory.setUpdateBy(NumberConstants.LONG_ZERO);
        productCategory.setUpdateTime(new Date());
        productCategory.setOrgId(orgId);
        productCategory.setTenantId(tenantId);
        productCategory.setInitData(true);
        initDataMapper.initProductCategory(productCategory);
    }

    /**
     * 初始化产品分类（未分组分类）
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    private void initBomCategory(Long tenantId, Long orgId) {
        PdBomCategory productCategory = new PdBomCategory();
        productCategory.setCategoryId(IdWorker.getId());
        productCategory.setCategoryName(InitConstant.CATEGORY_NAME);
        productCategory.setParentId(NumberConstants.LONG_ZERO);
        productCategory.setCreateBy(CommonConstants.SYSTEM_BY);
        productCategory.setCreateTime(new Date());
        productCategory.setUpdateBy(NumberConstants.LONG_ZERO);
        productCategory.setUpdateTime(new Date());
        productCategory.setOrgId(orgId);
        productCategory.setTenantId(tenantId);
        productCategory.setInit(true);
        initDataMapper.initBomCategory(productCategory);
    }


    /**
     * 初始化主营行业分类数据（未分组分类）
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    private void initIndustryCategory(Long tenantId, Long orgId) {
        log.info("Initialize the industry classification data");
        ProductIndustryCategory productIndustryCategory = new ProductIndustryCategory();
        productIndustryCategory.setCategoryId(IdWorker.getId());
        productIndustryCategory.setCategoryCnName("未分组");
        productIndustryCategory.setParentId(NumberConstants.LONG_ZERO);
        productIndustryCategory.setCreateBy(CommonConstants.SYSTEM_BY);
        productIndustryCategory.setCreateTime(new Date());
        productIndustryCategory.setUpdateBy(CommonConstants.SYSTEM_BY);
        productIndustryCategory.setUpdateTime(new Date());
        productIndustryCategory.setOrgId(orgId);
        productIndustryCategory.setTenantId(tenantId);
        initDataMapper.initIndustryCategory(productIndustryCategory);
    }

    /**
     * 初始化合同分类（未分组：行政合同、业务合同、商务合同）
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    private void initContractCategory(Long tenantId, Long orgId) {
        log.info("Initialize the contract category data，orgId：{}", orgId);
        Date now = new Date();
        List<SysContractCategory> categoryList = new ArrayList<>();
        String yearMonth = DateUtil.format(now, "yyMM");
        for (ContractBusinessCategoryEnum category : ContractBusinessCategoryEnum.values()) {
            String code = ContractBusinessCategoryEnum.CODE_PREFIX + "-" + yearMonth + "-" + category.getSequence();
            SysContractCategory preset = contractPreset(tenantId, orgId, ContractTypeEnum.BUSINESS.getValue(), code, category.getName(), true, now);
            preset.setCategoryEnName(category.getEnName());
            categoryList.add(preset);
        }
        List<String> names = List.of("销售协议类", "采购协议类", "委外/框架协议类", "营销推广类", "商务办公工具类", "房屋租赁类", "物业类");
        for (ContractTypeEnum type : List.of(ContractTypeEnum.ADMINISTRATIVE, ContractTypeEnum.COMMERCIAL)) {
            SysRuleBillCodeEnum ruleCode = type == ContractTypeEnum.ADMINISTRATIVE
                    ? SysRuleBillCodeEnum.CONTRACT_CATEGORY_ADMINISTRATIVE : SysRuleBillCodeEnum.CONTRACT_CATEGORY_COMMERCIAL;
            BizSourceBillTypeEnum billType = type == ContractTypeEnum.ADMINISTRATIVE
                    ? BizSourceBillTypeEnum.CONTRACT_CATEGORY_ADMINISTRATIVE : BizSourceBillTypeEnum.CONTRACT_CATEGORY_COMMERCIAL;
            for (String name : names) {
                SysContractCategory preset = contractPreset(tenantId, orgId, type.getValue(), null, name, false, now);
                // 预置分类也占用统一流水，避免下次新增从 001 开始。
                GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(ruleCode, billType, preset.getCategoryId(), null, orgId, tenantId);
                preset.setCategoryCode(ReflectUtil.invoke(codeRuleBillService, "getCodeAndValidRepeat", paramVo));
                categoryList.add(preset);
            }
        }
        initDataMapper.initContractCategory(categoryList);
    }

    /**
     * 组装新组织的预置合同分类。
     */
    private SysContractCategory contractPreset(Long tenantId, Long orgId, Integer type, String code, String name, boolean fixed, Date now) {
        SysContractCategory category = new SysContractCategory();
        category.setCategoryId(IdWorker.getId());
        category.setCategoryCode(code);
        category.setCategoryCnName(name);
        category.setParentId(NumberConstants.LONG_ZERO);
        category.setContractType(type);
        category.setOrgId(orgId);
        category.setTenantId(tenantId);
        category.setInitData(fixed);
        category.setEnabled(true);
        category.setSort(0);
        category.setCreateBy(CommonConstants.SYSTEM_BY);
        category.setCreateTime(now);
        category.setUpdateBy(CommonConstants.SYSTEM_BY);
        category.setUpdateTime(now);
        return category;
    }

    /**
     * 初始化资产分类的未分组信息
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    private void initAssetCategory(Long tenantId, Long orgId) {
        AssetCategory assetCategory = new AssetCategory();
        assetCategory.setCategoryId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.ASSET_CATEGORY, BizSourceBillTypeEnum.ASSET_CATEGORY, assetCategory.getCategoryId(),
                assetCategory.getBillCode(), orgId, tenantId);
        assetCategory.setBillCode(ReflectUtil.invoke(codeRuleBillService, "getCodeAndValidRepeat", paramVo));
        assetCategory.setCategoryCnName(InitConstant.CATEGORY_NAME);
        assetCategory.setCategoryEnName(StringUtils.EMPTY);
        assetCategory.setParentId(NumberConstants.LONG_ZERO);
        assetCategory.setSort(NumberConstants.TEN_THOUSAND);
        assetCategory.setStatus(EnableDisableEnum.ENABLE.getValue());
        assetCategory.setRemark(StringUtils.EMPTY);
        assetCategory.setOrgId(orgId);
        assetCategory.setTenantId(tenantId);
        assetCategory.setCreateBy(NumberConstants.LONG_ZERO);
        assetCategory.setCreateTime(new Date());
        assetCategory.setUpdateBy(NumberConstants.LONG_ZERO);
        assetCategory.setUpdateTime(new Date());
        initDataMapper.initAssetCategory(assetCategory);
    }

    /**
     * 初始化业务伙伴分类数据（未分组分类）
     *
     * @param orgId 组织id
     */
    private void initBpCategory(Long tenantId, Long orgId) {
        log.info("Initialize the business partner classification data");
        BpCategory category = new BpCategory();
        category.setParentId(NumberConstants.LONG_ZERO);
        category.setSort(NumberConstants.FIFTY_THOUSAND);
        category.setCreateBy(CommonConstants.SYSTEM_BY);
        category.setCreateTime(new Date());
        category.setUpdateBy(CommonConstants.SYSTEM_BY);
        category.setUpdateTime(new Date());
        category.setOrgId(orgId);
        category.setTenantId(tenantId);
        // 供货商分类
        category.setCategoryId(IdWorker.getId());
        category.setObjType(BusinessPartnerEnum.SUPPLIER.getValue());
        initDataMapper.initSupplierCategory(category);
        // 承运商分类
        category.setCategoryId(IdWorker.getId());
        category.setObjType(BusinessPartnerEnum.CARRIER.getValue());
        initDataMapper.initSupplierCategory(category);
        // 服务商
        category.setCategoryId(IdWorker.getId());
        category.setObjType(BusinessPartnerEnum.DEALINGS.getValue());
        initDataMapper.initSupplierCategory(category);
    }


    /**
     * 系统预制指标信息
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    private void initIndicatorWeight(Long tenantId, Long orgId) {
        log.info("Initialize the system preset index data");
        ArrayList<Integer> descriptionList = Lists.newArrayList(5, 10, 15, 20, 25);
        List<PerfIndicatorInfoManagement> indicatorInfoManagements = Lists.newArrayList();
        for (Integer description : descriptionList) {
            PerfIndicatorInfoManagement insert = getPerfIndicatorInfoManagement(tenantId, orgId, description);
            indicatorInfoManagements.add(insert);
        }
        perfIndicatorInfoInitMgtMapper.insertBatchSomeColumn(indicatorInfoManagements);
    }

    /**
     * 获取指标权重信息
     *
     * @param tenantId    租户id
     * @param orgId       组织id
     * @param description
     * @return 默认绩效指标信息
     */
    private PerfIndicatorInfoManagement getPerfIndicatorInfoManagement(Long tenantId, Long orgId, Integer description) {
        PerfIndicatorInfoManagement perfIndicatorInfoManagement = new PerfIndicatorInfoManagement();
        perfIndicatorInfoManagement.setColour("");
        perfIndicatorInfoManagement.setStatus(Boolean.TRUE);
        perfIndicatorInfoManagement.setType(0);
        perfIndicatorInfoManagement.setOrgId(orgId);
        perfIndicatorInfoManagement.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, null));
        perfIndicatorInfoManagement.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        perfIndicatorInfoManagement.setTenantId(tenantId);
        perfIndicatorInfoManagement.setCreateBy(CommonConstants.SYSTEM_BY);
        perfIndicatorInfoManagement.setCreateTime(new Date());
        perfIndicatorInfoManagement.setUpdateBy(CommonConstants.SYSTEM_BY);
        perfIndicatorInfoManagement.setUpdateTime(new Date());
        perfIndicatorInfoManagement.setDescription(String.valueOf(description));
        perfIndicatorInfoManagement.setId(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId(perfIndicatorInfoManagement));
        return perfIndicatorInfoManagement;
    }

}
