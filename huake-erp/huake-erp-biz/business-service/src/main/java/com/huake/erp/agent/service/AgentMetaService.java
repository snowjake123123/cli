package com.huake.erp.agent.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.huake.erp.agent.field.AgentCrmFieldSets;
import com.huake.erp.agent.field.AgentFieldEngine;
import com.huake.erp.agent.field.AgentFieldSet;
import com.huake.erp.bp.service.agent.AgentSupplierService;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.agent.AgentCustomerService;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentCapabilityRespVo;
import com.huake.erp.model.base.vo.agent.AgentDictItemRespVo;
import com.huake.erp.model.base.vo.agent.AgentFieldOptionRespVo;
import com.huake.erp.model.base.vo.agent.AgentFieldReqVo;
import com.huake.erp.model.base.vo.agent.AgentFieldRespVo;
import com.huake.erp.model.base.vo.agent.AgentVersionRespVo;
import com.huake.erp.model.base.vo.agent.AgentWhoamiRespVo;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.product.service.agent.AgentProductService;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.annotation.Resource;

/**
 * AI Agent 元数据服务：身份、可用命令、字典、CLI 版本
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
@Service
public class AgentMetaService {

    /** 拥有全部权限的通配权限码 */
    private static final String ALL_PERMISSION = "*:*:*";

    /** 字典启用状态 */
    private static final String DICT_ENABLED = "0";

    /** 私海客户列表权限码 */
    private static final String[] CUSTOMER_READ = {"crm:private:all", "crm:private:follow", "crm:private:unsettled",
            "crm:private:importance", "crm:private:deal", "crm:openPool:list"};

    /** 新建客户权限码 */
    private static final String[] CUSTOMER_ADD = {"crm:private:all:add", "crm:private:follow:add",
            "crm:private:unsettled:add", "crm:private:importance:add", "crm:private:deal:add"};

    /** 客户联系人权限码 */
    private static final String[] CUSTOMER_CONTACT = {"crm:private:all:contact:information",
            "crm:private:follow:contact:information", "crm:private:unsettled:contact:information",
            "crm:private:importance:contact:information", "crm:private:deal:contact:information"};

    /** 命令注册表：与各 Agent 控制器的 @AgentPermission 保持一致；邮件命令由邮件服务按邮箱账号授权 */
    private static final List<AgentCapabilityDef> REGISTRY = List.of(
            new AgentCapabilityDef("customer", "customer list", "customer.page", false, "我的/团队客户列表", CUSTOMER_READ),
            new AgentCapabilityDef("customer", "customer pool", "customer.pool.page", false, "公海客户列表", "crm:openPool:list"),
            new AgentCapabilityDef("customer", "customer search", "customer.search", false, "团队客户+公海检索", CUSTOMER_READ),
            new AgentCapabilityDef("customer", "customer get", "customer.detail", false, "客户详情", CUSTOMER_READ),
            new AgentCapabilityDef("customer", "customer overview", "customer.overview", false, "客户全景", CUSTOMER_READ),
            new AgentCapabilityDef("customer", "customer contacts", "customer.contacts", false, "客户联系人", CUSTOMER_CONTACT),
            new AgentCapabilityDef("customer", "customer followups", "customer.followups", false, "跟进记录", CUSTOMER_READ),
            new AgentCapabilityDef("customer", "customer create", "customer.create", true, "新建客户", CUSTOMER_ADD),
            new AgentCapabilityDef("customer", "customer contact add", "customer.contact.create", true, "新增联系人", CUSTOMER_CONTACT),
            new AgentCapabilityDef("customer", "customer followup add", "customer.followup.create", true, "新增联系记录", CUSTOMER_READ),
            new AgentCapabilityDef("product", "product list", "product.page", false, "产品列表", "product:base:page"),
            new AgentCapabilityDef("product", "product get", "product.detail", false, "产品详情", "product:base:seeProduct", "product:base:page"),
            new AgentCapabilityDef("product", "product suppliers", "product.suppliers", false, "产品货源", "product:base:sku", "product:base:page"),
            new AgentCapabilityDef("product", "product create", "product.create", true, "新建产品", "product:base:insert"),
            new AgentCapabilityDef("supplier", "supplier list", "supplier.page", false, "供货商列表", "bp:supplier:list"),
            new AgentCapabilityDef("supplier", "supplier get", "supplier.detail", false, "供货商详情", "bp:supplier:list"),
            new AgentCapabilityDef("supplier", "supplier create", "supplier.create", true, "新建供货商", "bp:supplier:list:add"),
            new AgentCapabilityDef("mail", "mail accounts", "mail.accounts", false, "我的邮箱账号"),
            new AgentCapabilityDef("mail", "mail list", "mail.page", false, "邮件列表"),
            new AgentCapabilityDef("mail", "mail get", "mail.detail", false, "邮件详情"),
            new AgentCapabilityDef("mail", "mail search", "mail.search", false, "邮件检索"),
            new AgentCapabilityDef("mail", "mail draft create", "mail.draft.create", true, "保存邮件草稿（不发送）")
    );

    /** 支持字段查询的写操作（邮件草稿的字段由邮件服务提供） */
    private static final Set<String> FIELD_ACTIONS = Set.of("customer.create", "customer.contact.create", "customer.followup.create",
            "supplier.create", "product.create");

    /** 字典名 → 系统字典类型 */
    private static final Map<String, String> DICT_TYPES = Map.of(
            "deal-status", AgentCustomerService.DICT_DEAL_STATUS,
            "customer-type", AgentCustomerService.DICT_CUSTOMER_TYPE,
            "follow-up-mode", AgentCustomerService.DICT_FOLLOW_UP_TYPE);

    /** 支持的全部字典名 */
    private static final List<String> DICT_NAMES = List.of("deal-status", "customer-type", "customer-level",
            "follow-up-mode", "contact-type");

    /** 客户等级最大值 */
    private static final int CUSTOMER_LEVEL_MAX = 5;

    /** 最新版本缓存：上传新版本并修改 latest.txt 后，最多该时长生效，无需改配置或重启 */
    private static final long LATEST_CACHE_MILLIS = 5 * 60 * 1000L;

    /** 读取 latest.txt 超时 */
    private static final int LATEST_FETCH_TIMEOUT_MILLIS = 3000;

    /** 版本号格式 */
    private static final Pattern VERSION_PATTERN = Pattern.compile("^\\d+\\.\\d+\\.\\d+$");

    @Resource
    private SysDictTypeService sysDictTypeService;

    @Resource
    private SysAuxiliaryService sysAuxiliaryService;

    @Resource
    private AgentFieldEngine fieldEngine;

    @Resource
    private AgentCrmFieldSets crmFieldSets;

    @Resource
    private AgentCustomerService customerService;

    @Resource
    private AgentSupplierService supplierService;

    @Resource
    private AgentProductService productService;

    /** 最低支持的 CLI 版本 */
    @Value("${agent.cli.min-version:}")
    private String minVersion;

    /** CLI 安装地址根（与令牌管理安装提示词同一配置）；最新版本取其下 releases/latest.txt，不再单独配置版本号 */
    @Value("${agent.cli.install-base-url:https://erp.jiufire.com/agent-cli}")
    private String cliInstallBaseUrl;

    private volatile String cachedLatestVersion = "";

    private volatile long latestFetchedAt;

    /**
     * 当前身份
     *
     * @return 身份
     */
    public AgentWhoamiRespVo whoami() {
        SecurityUserInfo user = SecurityUtil.getUser();
        AgentWhoamiRespVo vo = new AgentWhoamiRespVo();
        vo.setUserId(str(user.getUserId()));
        vo.setUserName(user.getRealName());
        vo.setAccountId(str(user.getAccountId()));
        vo.setTenantId(str(user.getTenantId()));
        vo.setTenantName(user.getTenantName());
        vo.setOrgId(str(user.getOrgId()));
        vo.setOrgName(user.getOrgName());
        vo.setTokenPrefix(str(AgentRequestContext.attribute(AgentCons.ATTR_TOKEN_PREFIX)));
        Object expireAt = AgentRequestContext.attribute(AgentCons.ATTR_TOKEN_EXPIRE_AT);
        if (expireAt instanceof Number number) {
            vo.setTokenExpireTime(DateUtil.formatDateTime(new Date(number.longValue())));
        }
        return vo;
    }

    /**
     * 当前用户可用的命令（按菜单/按钮权限过滤）
     *
     * @return 命令清单
     */
    public List<AgentCapabilityRespVo> capabilities() {
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<String> granted = new HashSet<>();
        for (CurrUserMenuRespVo menu : CollUtil.emptyIfNull(user.getMenuList())) {
            if (menu != null && menu.getPermission() != null) {
                granted.add(menu.getPermission());
            }
        }
        boolean all = granted.contains(ALL_PERMISSION);
        return REGISTRY.stream()
                .filter(def -> all || def.anyOf().length == 0 || Arrays.stream(def.anyOf()).anyMatch(granted::contains))
                .map(def -> {
                    AgentCapabilityRespVo vo = new AgentCapabilityRespVo();
                    vo.setGroup(def.group());
                    vo.setCommand(def.command());
                    vo.setAction(def.action());
                    vo.setWrite(def.write());
                    vo.setDescription(def.description());
                    return vo;
                }).collect(Collectors.toList());
    }

    /**
     * 字典
     *
     * @param name 字典名
     * @return 字典项
     */
    public BaseResult<List<AgentDictItemRespVo>> dict(String name) {
        if ("customer-level".equals(name)) {
            List<AgentDictItemRespVo> levels = new ArrayList<>();
            for (int i = 1; i <= CUSTOMER_LEVEL_MAX; i++) {
                levels.add(item(String.valueOf(i), i + "星", null));
            }
            return BaseResult.ofSuccess(levels);
        }
        if ("contact-type".equals(name)) {
            SysAuxiliaryReqVo reqVo = new SysAuxiliaryReqVo();
            reqVo.setAuxiliaryType(AuxiliaryConstants.CONTACT_TYPE);
            reqVo.setStatus(0);
            List<SysAuxiliaryPageVo> list = CollUtil.emptyIfNull(sysAuxiliaryService.getAuxiliaryList(reqVo));
            return BaseResult.ofSuccess(list.stream()
                    .map(aux -> item(String.valueOf(aux.getId()), aux.getCnName(), aux.getFollowUp()))
                    .collect(Collectors.toList()));
        }
        String dictType = DICT_TYPES.get(name);
        if (dictType == null) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.DICT_UNKNOWN, name, String.join(", ", DICT_NAMES));
        }
        BaseResult<List<SysDictData>> result = sysDictTypeService.selectDictDataByType(dictType);
        List<SysDictData> data = result == null || !result.isSuccess() ? Collections.emptyList() : CollUtil.emptyIfNull(result.getData());
        Map<String, AgentDictItemRespVo> items = new LinkedHashMap<>();
        data.stream().filter(d -> Objects.equals(DICT_ENABLED, d.getStatus()))
                .forEach(d -> items.putIfAbsent(d.getDictValue(), item(d.getDictValue(), d.getDictLabel(), null)));
        return BaseResult.ofSuccess(new ArrayList<>(items.values()));
    }

    /**
     * 写操作的字段清单（含本组织字段配置的必录、默认值）
     *
     * @param reqVo 写操作
     * @return 字段清单
     */
    public BaseResult<List<AgentFieldRespVo>> fields(AgentFieldReqVo reqVo) {
        BaseResult<AgentFieldSet> set = fieldSet(reqVo);
        if (!set.isSuccess()) {
            return BaseResult.ofFail(set.getCode(), set.getMsg(), null, set.getArgs());
        }
        return BaseResult.ofSuccess(fieldEngine.describe(set.getData()));
    }

    /**
     * 写操作某个选项字段的可选值
     *
     * @param reqVo 写操作、字段键、依赖字段、关键字
     * @return 可选值
     */
    public BaseResult<List<AgentFieldOptionRespVo>> options(AgentFieldReqVo reqVo) {
        if (CharSequenceUtil.isBlank(reqVo.getKey())) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, "key 不能为空");
        }
        BaseResult<AgentFieldSet> set = fieldSet(reqVo);
        if (!set.isSuccess()) {
            return BaseResult.ofFail(set.getCode(), set.getMsg(), null, set.getArgs());
        }
        return fieldEngine.options(set.getData(), reqVo.getKey().trim(), reqVo.getParents(), reqVo.getKeyword());
    }

    /**
     * 按写操作取字段清单；只开放当前用户有权限的写操作
     */
    private BaseResult<AgentFieldSet> fieldSet(AgentFieldReqVo reqVo) {
        String action = reqVo.getAction().trim();
        List<String> writable = capabilities().stream().filter(c -> Boolean.TRUE.equals(c.getWrite()))
                .map(AgentCapabilityRespVo::getAction).filter(FIELD_ACTIONS::contains).toList();
        if (!writable.contains(action)) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID,
                    CharSequenceUtil.format("不支持或无权限的写操作 {}，可查询：{}", action, String.join("、", writable)));
        }
        return switch (action) {
            case "customer.create" -> BaseResult.ofSuccess(crmFieldSets.customerCreate());
            case "customer.contact.create" -> BaseResult.ofSuccess(crmFieldSets.contactCreate());
            case "customer.followup.create" -> reqVo.getTargetId() == null
                    ? BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, "customer.followup.create 需传客户 ID（--customer）")
                    : customerService.followUpFieldSetChecked(reqVo.getTargetId());
            case "supplier.create" -> BaseResult.ofSuccess(supplierService.supplierFieldSet());
            case "product.create" -> BaseResult.ofSuccess(productService.productFieldSet());
            default -> throw new IllegalStateException("FIELD_ACTIONS 与字段清单未对应：" + action);
        };
    }

    /**
     * CLI 版本信息
     *
     * @return 版本
     */
    public AgentVersionRespVo version() {
        AgentVersionRespVo vo = new AgentVersionRespVo();
        vo.setMinSupportedVersion(minVersion);
        vo.setLatestVersion(latestVersion());
        vo.setDownloadUrl(releasesBaseUrl());
        return vo;
    }

    /**
     * CLI 安装包下载根：安装地址根/releases
     */
    private String releasesBaseUrl() {
        return CharSequenceUtil.removeSuffix(cliInstallBaseUrl, "/") + "/releases";
    }

    /**
     * 最新 CLI 版本：读取下载根的 latest.txt（与安装脚本同一来源），缓存 5 分钟；读取失败沿用上次结果
     */
    private String latestVersion() {
        long now = System.currentTimeMillis();
        if (now - latestFetchedAt < LATEST_CACHE_MILLIS) {
            return cachedLatestVersion;
        }
        latestFetchedAt = now;
        String url = releasesBaseUrl() + "/latest.txt";
        try (HttpResponse response = HttpRequest.get(url)
                .setFollowRedirects(true)
                .timeout(LATEST_FETCH_TIMEOUT_MILLIS)
                .execute()) {
            String body = CharSequenceUtil.trim(response.body());
            if (response.isOk() && VERSION_PATTERN.matcher(body).matches()) {
                cachedLatestVersion = body;
            } else {
                log.warn("读取CLI最新版本失败: url={}, status={}", url, response.getStatus());
            }
        } catch (Exception e) {
            log.warn("读取CLI最新版本失败: url={}, error={}", url, e.getMessage());
        }
        return cachedLatestVersion;
    }

    private AgentDictItemRespVo item(String code, String name, String parentCode) {
        AgentDictItemRespVo vo = new AgentDictItemRespVo();
        vo.setCode(code);
        vo.setName(name);
        vo.setParentCode(parentCode);
        return vo;
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
