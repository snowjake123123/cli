package com.huake.erp.print.common;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.model.system.entity.SysAuxiliary;
import com.huake.erp.model.system.entity.SysBaseData;
import com.huake.erp.model.system.entity.SysMeteringUnit;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.entity.buildin.MMeteringUnit;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.MAuxiliaryService;
import com.huake.erp.system.service.MBaseDataService;
import com.huake.erp.system.service.MMeteringUnitService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserService;
import javax.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * 打印字段的英文值（{@link com.huake.erp.print.schema.PrintField#en()}）：数据库里有英文名的字典都从这里取，
 * 单据自己的表上已有英文列时直接用那一列，不走这里。取不到时返回 null，由 {@link PrintText#en} 回落到中文。
 * <p>
 * 来源：用户英文名 sys_user.user_en_name、部门 sys_dept.dept_en_name、公司 sys_organization.org_name_en、
 * 基础资料（结算方式、结汇方式、运输方式、港口、银行）sys_base_data.en_name、辅助资料（费用项目、业务类型等）sys_auxiliary.en_name、
 * 计量单位 sys_metering_unit.unit_name_en、产品 pd_info_spu / pd_info_detail 的英文名称、型号、规格、海关英文名称、
 * 包装方式 pd_package.package_en_modes、国家 sys_geographical_country、客户国家 crm_customer_detail.country_name_en。
 * 币别存的就是代码（USD、CNY），不另取英文；客户名称、地址没有英文列（外贸客户名称本身多为英文）。
 *
 * @author kian
 * @since 2026-11-09
 */
@Component
public class PrintEnglish {

    /** 是 / 否的英文 */
    public static final String YES = "Yes";
    public static final String NO = "No";

    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private SysAuxiliaryService sysAuxiliaryService;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;
    @Resource
    private MMeteringUnitService mMeteringUnitService;
    @Resource
    private MBaseDataService mBaseDataService;
    @Resource
    private MAuxiliaryService mAuxiliaryService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private SysGeographicalCountryService sysGeographicalCountryService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;

    /**
     * 产品的英文资料（产品档案当前值；单据快照或明细表上有英文列时优先用单据自己的）
     *
     * @param name       英文名称
     * @param model      英文型号
     * @param spec       英文规格
     * @param unit       计量单位英文
     * @param customs    海关英文名称
     */
    public record Product(String name, String model, String spec, String unit, String customs) {
    }

    /** 是 / 否 → Yes / No */
    public static String yesNo(Boolean b) {
        return b == null ? null : (b ? YES : NO);
    }

    /** 用户英文名 */
    public String user(Long userId) {
        return users(userId == null ? List.of() : List.of(userId)).get(userId);
    }

    /** 用户英文名（批量） */
    public Map<Long, String> users(Collection<Long> ids) {
        return byIds(ids, sysUserService::listByIds, SysUser::getUserId, SysUser::getUserEnName);
    }

    /**
     * 用户英文名，按姓名找（单据只存了姓名时用；默认按当前登录组织隔离，避免同租户多组织重名串取）
     *
     * @param names 姓名
     * @return 姓名 → 英文名
     */
    public Map<String, String> usersByName(Collection<String> names) {
        return usersByName(names, currentOrgId());
    }

    /**
     * 用户英文名，按姓名与组织找（单据只存了姓名时用；orgId 非空时按组织过滤）
     *
     * @param names 姓名
     * @param orgId 组织 ID，为空时按当前租户范围查询
     * @return 姓名 → 英文名
     */
    public Map<String, String> usersByName(Collection<String> names, Long orgId) {
        List<String> keys = keys(names);
        if (keys.isEmpty()) {
            return new HashMap<>();
        }
        Map<String, String> out = new HashMap<>();
        sysUserService.lambdaQuery()
                .in(SysUser::getRealName, keys)
                .eq(orgId != null, SysUser::getOrgId, orgId)
                .list().stream()
                .filter(u -> CharSequenceUtil.isNotBlank(u.getUserEnName()))
                .forEach(u -> out.putIfAbsent(u.getRealName(), u.getUserEnName()));
        return out;
    }

    /**
     * 部门英文名，按部门名称找（单据只存了部门名称时用；默认按当前登录组织隔离）
     *
     * @param names 部门名称
     * @return 部门名称 → 英文名
     */
    public Map<String, String> deptsByName(Collection<String> names) {
        return deptsByName(names, currentOrgId());
    }

    /**
     * 部门英文名，按部门名称与组织找（单据只存了部门名称时用；orgId 非空时按组织过滤）
     *
     * @param names 部门名称
     * @param orgId 组织 ID，为空时按当前租户范围查询
     * @return 部门名称 → 英文名
     */
    public Map<String, String> deptsByName(Collection<String> names, Long orgId) {
        List<String> keys = keys(names);
        Map<String, String> out = new HashMap<>();
        if (!keys.isEmpty()) {
            sysDeptService.lambdaQuery()
                    .in(SysDept::getDeptName, keys)
                    .eq(orgId != null, SysDept::getOrgId, orgId)
                    .list().stream()
                    .filter(d -> CharSequenceUtil.isNotBlank(d.getDeptEnName()))
                    .forEach(d -> out.putIfAbsent(d.getDeptName(), d.getDeptEnName()));
        }
        return out;
    }

    /**
     * 下拉资料的英文名，按中文名找：基础资料（结算方式、银行等）和辅助资料（费用项目、收入项目等），含系统内置；
     * 单据只存了名称时用（例如财务单据的结算方式、费用项目）。
     * 说明：SysAuxiliary 按当前登录组织优先匹配再回退同租户其余记录；SysBaseData、MBaseData、MAuxiliary 实体无 orgId，保持租户/系统范围查询。
     *
     * @param names 中文名
     * @return 中文名 → 英文名
     */
    public Map<String, String> dictByName(Collection<String> names) {
        return dictByName(names, currentOrgId());
    }

    /**
     * 下拉资料的英文名，按中文名与组织找：SysAuxiliary 优先命中指定 orgId 再回退同租户其余记录；
     * SysBaseData、MBaseData、MAuxiliary 实体无 orgId，保持租户/系统范围查询。
     *
     * @param names 中文名
     * @param orgId 组织 ID（用于 SysAuxiliary 优先匹配），可为空
     * @return 中文名 → 英文名
     */
    public Map<String, String> dictByName(Collection<String> names, Long orgId) {
        List<String> keys = keys(names);
        Map<String, String> out = new HashMap<>();
        if (keys.isEmpty()) {
            return out;
        }
        // SysBaseData 实体无 orgId，仅按租户隔离
        sysBaseDataService.lambdaQuery().in(SysBaseData::getCnName, keys).list()
                .forEach(d -> putEn(out, d.getCnName(), d.getEnName()));
        List<SysAuxiliary> auxiliaries = sysAuxiliaryService.lambdaQuery().in(SysAuxiliary::getCnName, keys).list();
        if (orgId != null) {
            auxiliaries.stream().filter(d -> Objects.equals(orgId, d.getOrgId()))
                    .forEach(d -> putEn(out, d.getCnName(), d.getEnName()));
        }
        auxiliaries.forEach(d -> putEn(out, d.getCnName(), d.getEnName()));
        // MBaseData / MAuxiliary 为系统内置表，无 orgId
        mBaseDataService.lambdaQuery().in(MBaseData::getCnName, keys).list()
                .forEach(d -> putEn(out, d.getCnName(), d.getEnName()));
        mAuxiliaryService.lambdaQuery().in(MAuxiliary::getCnName, keys).list()
                .forEach(d -> putEn(out, d.getCnName(), d.getEnName()));
        return out;
    }

    /** 部门英文名 */
    public String dept(Long deptId) {
        return deptId == null ? null : byIds(List.of(deptId), sysDeptService::listByIds, SysDept::getDeptId, SysDept::getDeptEnName).get(deptId);
    }

    /** 公司（组织）英文名 */
    public String org(Long orgId) {
        return orgId == null ? null
                : byIds(List.of(orgId), sysOrganizationService::listByIds, SysOrganization::getOrgId, SysOrganization::getOrgNameEn).get(orgId);
    }

    /** 基础资料英文名（结算方式、结汇方式、运输方式、港口、银行等） */
    public String baseData(Long id) {
        return baseData(id == null ? List.of() : List.of(id)).get(id);
    }

    /** 基础资料英文名（批量） */
    public Map<Long, String> baseData(Collection<Long> ids) {
        // 含系统内置资料（m_base_data，例如港口、银行、结算方式）
        return byIds(ids, sysBaseDataService::selectListByIds, SysBaseData::getBaseDataId, SysBaseData::getEnName);
    }

    /** 基础资料的缩写（例如结算方式 T/T），含系统内置 */
    public String baseDataAbbr(Long id) {
        if (id == null) {
            return null;
        }
        return sysBaseDataService.selectListByIds(List.of(id)).stream().map(SysBaseData::getAbbreviation)
                .filter(CharSequenceUtil::isNotBlank).findFirst().orElse(null);
    }

    /** 辅助资料英文名（费用项目、业务类型等） */
    public String auxiliary(Long id) {
        return auxiliary(id == null ? List.of() : List.of(id)).get(id);
    }

    /** 辅助资料英文名（批量） */
    public Map<Long, String> auxiliary(Collection<Long> ids) {
        // 含系统内置资料（m_auxiliary，例如费用项目）
        return byIds(ids, sysAuxiliaryService::selectListByIds, SysAuxiliary::getId, SysAuxiliary::getEnName);
    }

    /**
     * 计量单位英文名，按中文名找（多数单据只存了单位名称；优先命中当前登录组织的自定义单位，再回退同租户与系统内置单位）
     *
     * @param names 中文名
     * @return 中文名 → 英文名
     */
    public Map<String, String> units(Collection<String> names) {
        return units(names, currentOrgId());
    }

    /**
     * 计量单位英文名，按中文名与组织找（SysMeteringUnit 优先匹配指定 orgId 再回退同租户，MMeteringUnit 无 orgId 兜底）
     *
     * @param names 中文名
     * @param orgId 组织 ID，可为空
     * @return 中文名 → 英文名
     */
    public Map<String, String> units(Collection<String> names, Long orgId) {
        List<String> keys = keys(names);
        if (keys.isEmpty()) {
            return new HashMap<>();
        }
        // 本组织单位优先，其次同租户其余单位，最后系统内置单位（m_metering_unit 无 orgId）
        Map<String, String> out = new HashMap<>();
        List<SysMeteringUnit> list = sysMeteringUnitService.lambdaQuery().in(SysMeteringUnit::getUnitNameCn, keys).list();
        if (orgId != null) {
            list.stream().filter(u -> Objects.equals(orgId, u.getOrgId()) && CharSequenceUtil.isNotBlank(u.getUnitNameEn()))
                    .forEach(u -> out.putIfAbsent(u.getUnitNameCn(), u.getUnitNameEn()));
        }
        list.stream().filter(u -> CharSequenceUtil.isNotBlank(u.getUnitNameEn()))
                .forEach(u -> out.putIfAbsent(u.getUnitNameCn(), u.getUnitNameEn()));
        mMeteringUnitService.lambdaQuery().in(MMeteringUnit::getUnitNameCn, keys).list().stream()
                .filter(u -> CharSequenceUtil.isNotBlank(u.getUnitNameEn()))
                .forEach(u -> out.putIfAbsent(u.getUnitNameCn(), u.getUnitNameEn()));
        return out;
    }

    /**
     * 产品英文资料（批量，按产品 ID）
     *
     * @param pdIds 产品 ID
     * @return 产品 ID → 英文资料
     */
    public Map<Long, Product> products(Collection<Long> pdIds) {
        List<Long> ids = distinct(pdIds);
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        Map<Long, PdInfoDetail> details = new HashMap<>();
        pdInfoDetailService.listByIds(ids).forEach(d -> details.put(d.getPdId(), d));
        Map<Long, Product> out = new HashMap<>();
        for (PdInfoSpu s : pdInfoSpuService.listByIds(ids)) {
            PdInfoDetail d = details.get(s.getPdId());
            out.put(s.getPdId(), new Product(s.getPdEnName(), s.getPdEnModel(), s.getSpecsEnName(),
                    d == null ? null : d.getMeterUnitEnName(), d == null ? null : d.getCustomsEnName()));
        }
        return out;
    }

    /**
     * 产品英文资料（批量，按产品编码；明细里只有编码时用，例如出库单打印数据；默认按当前登录组织隔离）
     *
     * @param codes 产品编码
     * @return 产品编码 → 英文资料
     */
    public Map<String, Product> productsByCode(Collection<String> codes) {
        return productsByCode(codes, currentOrgId());
    }

    /**
     * 产品英文资料（批量，按产品编码与组织；orgId 非空时按组织过滤，避免同租户多组织同编码串取）
     *
     * @param codes 产品编码
     * @param orgId 组织 ID，为空时按当前租户范围查询
     * @return 产品编码 → 英文资料
     */
    public Map<String, Product> productsByCode(Collection<String> codes, Long orgId) {
        List<String> keys = keys(codes);
        if (keys.isEmpty()) {
            return new HashMap<>();
        }
        Map<Long, String> codeById = new HashMap<>();
        pdInfoSpuService.lambdaQuery()
                .in(PdInfoSpu::getPdCode, keys)
                .eq(orgId != null, PdInfoSpu::getOrgId, orgId)
                .list()
                .forEach(spu -> codeById.put(spu.getPdId(), spu.getPdCode()));
        Map<String, Product> out = new HashMap<>();
        products(codeById.keySet()).forEach((id, pd) -> out.putIfAbsent(codeById.get(id), pd));
        return out;
    }

    /**
     * 包装方式英文（批量，按产品包装 ID）
     *
     * @param packageIds 产品包装 ID（pd_package）
     * @return 包装 ID → 包装方式英文
     */
    public Map<Long, String> packageModes(Collection<Long> packageIds) {
        return byIds(packageIds, pdPackageService::listByIds, PdPackage::getPackageId, PdPackage::getPackageEnModes);
    }

    /** 国家英文名 */
    public String country(Long countryId) {
        return countryId == null ? null : sysGeographicalCountryService.getNameEnById(countryId);
    }

    /** 客户所属国家的英文名（客户档案 crm_customer_detail.country_name_en） */
    public String customerCountry(Long customerId) {
        if (customerId == null) {
            return null;
        }
        CrmCustomerDetail d = crmCustomerDetailService.getCountryNameByCustomerIds(List.of(customerId)).get(customerId);
        return d == null ? null : d.getCountryNameEn();
    }

    private static <T> Map<Long, String> byIds(Collection<Long> ids, Function<List<Long>, List<T>> load,
                                               Function<T, Long> key, Function<T, String> en) {
        List<Long> keys = distinct(ids);
        if (keys.isEmpty()) {
            return new HashMap<>();
        }
        Map<Long, String> out = new HashMap<>();
        for (T t : load.apply(keys)) {
            String v = en.apply(t);
            if (CharSequenceUtil.isNotBlank(v)) {
                out.put(key.apply(t), v);
            }
        }
        return out;
    }

    private static List<String> keys(Collection<String> names) {
        return (names == null ? List.<String>of() : names).stream().filter(CharSequenceUtil::isNotBlank).distinct().toList();
    }

    private static void putEn(Map<String, String> out, String cn, String en) {
        if (CharSequenceUtil.isNotBlank(en)) {
            out.putIfAbsent(cn, en);
        }
    }

    private static List<Long> distinct(Collection<Long> ids) {
        return (ids == null ? List.<Long>of() : ids).stream().filter(Objects::nonNull).filter(i -> i != 0L).distinct().toList();
    }

    /** 取当前登录用户的组织 ID；无请求上下文时返回 null（保持兼容，退回租户范围查询） */
    private static Long currentOrgId() {
        try {
            SecurityUserInfo user = SecurityUtil.getUser();
            return user == null ? null : user.getOrgId();
        } catch (RuntimeException ignored) {
            return null;
        }
    }
}
