package com.huake.erp.user.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.constants.AdminConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.model.node.ForestNodeMerger;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.dao.SysDeptMapper;
import com.huake.erp.user.dao.SysOrganizationMapper;
import com.huake.erp.user.dao.SysRoleMapper;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.entity.SysOrgAddressee;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserRole;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.vo.req.OrgEditDataVo;
import com.huake.erp.user.vo.req.SysOrganizationReqVo;
import com.huake.erp.user.vo.req.SysOrganizationSealVo;
import com.huake.erp.user.vo.req.SysOrganizationUpsertVo;
import com.huake.erp.user.vo.resp.BizFileRespVo;
import com.huake.erp.user.vo.resp.OrgTreeNode;
import com.huake.erp.user.vo.resp.SysOrgTreeVo;
import com.huake.erp.user.vo.resp.SysOrganizationListVo;
import com.huake.erp.user.vo.resp.SysOrganizationPageVo;
import com.huake.erp.user.vo.resp.SysOrganizationSealRespVo;
import com.huake.erp.user.vo.resp.SysOrganizationVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 组织信息表(SysOrganization)表服务实现类
 *
 * @author sunxk
 * @since 2022-12-20
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.NONE, dataCode = "commonCompany")
@FileObjTypeData(objType = {FileObjTypeEnum.LOGIN_BACKGROUND, FileObjTypeEnum.HEADER_LOGO,
        FileObjTypeEnum.LOGO, FileObjTypeEnum.OFFICIAL_SEAL, FileObjTypeEnum.CONTRACTUAL_OFFICIAL_SEAL,
        FileObjTypeEnum.CUSTOM_SEAL_1, FileObjTypeEnum.CUSTOM_SEAL_2, FileObjTypeEnum.CUSTOM_SEAL_3})
public class SysOrganizationService extends ServiceImpl<SysOrganizationMapper, SysOrganization>
        implements ICommonPrintService, IFileObjService {

    @Resource
    private SysDeptMapper sysDeptMapper;
    @Resource
    private SysRoleMapper roleMapper;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysUserRoleService userRoleService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private HuakePasswordEncoder passwordEncoder;
    @Resource
    private SysOrgAddresseeService addresseeService;
    @Resource
    private SysTenantMapper sysTenantMapper;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 初始化数据服务
     */
    @Resource
    private SysInitializeDataService initDataService;

    private static final String START = "01";
    private static final String PRE = "GS";


    /**
     * 通过ID查询单条组织
     *
     * @param orgId 主键
     * @return 实例对象
     */
    @Cacheable(cacheNames = "org:queryById", unless = "#result == null")
    public SysOrganizationVo queryById(Long orgId) {
        SysOrganizationVo organizationVo = baseMapper.queryById(orgId);
        organizationVo.setInitPassword(null);
        //获取管理员
        SysUser user = getOrgGeneralManager(orgId, organizationVo.getTenantId());
        //装配管理员账号数据
        if (Objects.nonNull(user)) {
            organizationVo.setAdminAccount(user.getUserNo());
            organizationVo.setAdminId(user.getUserId());
        }
        // 附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(orgId);
        List<BizFileRespVo> fileRespVoList = new ArrayList<>();
        for (BizFileResp resp : fileRespList) {
            BizFileRespVo vo = new BizFileRespVo();
            BeanUtil.copyProperties(resp, vo);
            fileRespVoList.add(vo);
        }
        organizationVo.setFileResp(fileRespVoList);
        //装配公司公章、logo、合同专用章
        setOrgFileInfo(organizationVo, fileRespVoList);
        return organizationVo;
    }

    private void setOrgFileInfo(SysOrganizationVo organizationVo, List<BizFileRespVo> fileRespVoList) {
        if (CollUtil.isEmpty(fileRespVoList)) {
            return;
        }
        Map<Long, BizFileRespVo> respVoMap = fileRespVoList.stream().collect(Collectors.toMap(BizFileRespVo::getRelatedId,
                Function.identity(), (p1, p2) -> p1));
        if (Objects.nonNull(organizationVo.getOfficialSealRelatedId())) {
            BizFileRespVo officialSeal = respVoMap.get(organizationVo.getOfficialSealRelatedId());
            if (Objects.nonNull(officialSeal)) {
                organizationVo.setOfficialSealPath(officialSeal.getFilePath());
                organizationVo.setOfficialSeal(officialSeal.getFileId());
            }
        }
        if (Objects.nonNull(organizationVo.getContractualOfficialSealRelatedId())) {
            BizFileRespVo contractualOfficialSeal = respVoMap.get(organizationVo.getContractualOfficialSealRelatedId());
            if (Objects.nonNull(contractualOfficialSeal)) {
                organizationVo.setContractualOfficialSealPath(contractualOfficialSeal.getFilePath());
                organizationVo.setContractualOfficialSeal(contractualOfficialSeal.getFileId());
            }
        }
        if (Objects.nonNull(organizationVo.getLogoRelatedId())) {
            BizFileRespVo logo = respVoMap.get(organizationVo.getLogoRelatedId());
            if (Objects.nonNull(logo)) {
                organizationVo.setLogoPath(logo.getFilePath());
            }
        }
        if (Objects.nonNull(organizationVo.getHeaderLogoRelatedId())) {
            BizFileRespVo headerLogo = respVoMap.get(organizationVo.getHeaderLogoRelatedId());
            if (Objects.nonNull(headerLogo)) {
                organizationVo.setHeaderLogoPath(headerLogo.getFilePath());
            }
        }
        if (Objects.nonNull(organizationVo.getLoginBackgroundRelatedId())) {
            BizFileRespVo loginBackground = respVoMap.get(organizationVo.getLoginBackgroundRelatedId());
            if (Objects.nonNull(loginBackground)) {
                organizationVo.setLoginBackgroundPath(loginBackground.getFilePath());
                organizationVo.setLoginBackgroundName(loginBackground.getFileRealName());
                organizationVo.setLoginBackgroundExt(loginBackground.getFileExt());
            }
        }
        if (Objects.nonNull(organizationVo.getCustomSeal1RelatedId())) {
            BizFileRespVo customSeal1 = respVoMap.get(organizationVo.getCustomSeal1RelatedId());
            if (Objects.nonNull(customSeal1)) {
                organizationVo.setCustomSeal1Path(customSeal1.getFilePath());
            }
        }
        if (Objects.nonNull(organizationVo.getCustomSeal2RelatedId())) {
            BizFileRespVo customSeal2 = respVoMap.get(organizationVo.getCustomSeal2RelatedId());
            if (Objects.nonNull(customSeal2)) {
                organizationVo.setCustomSeal2Path(customSeal2.getFilePath());
            }
        }
        if (Objects.nonNull(organizationVo.getCustomSeal3RelatedId())) {
            BizFileRespVo customSeal3 = respVoMap.get(organizationVo.getCustomSeal3RelatedId());
            if (Objects.nonNull(customSeal3)) {
                organizationVo.setCustomSeal3Path(customSeal3.getFilePath());
            }
        }
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public OrgEditDataVo getEditData(Long orgId) {
        List<OrgEditDataVo> orgEditDataVos = getEditData(CollUtil.toList(orgId));
        if (CollUtil.isEmpty(orgEditDataVos)) {
            return null;
        }
        return orgEditDataVos.get(0);
    }

    /**
     * 租户的编号生成器
     *
     * @return 生成的编号
     */
    private String getOrganizationCode() {
        //先获取最大值
        List<SysOrganization> organizationList = list(new LambdaQueryWrapper<SysOrganization>()
                .orderByDesc(SysOrganization::getCreateTime));
        if (CollUtil.isEmpty(organizationList)) {
            return START;
        }
        organizationList = organizationList.stream().filter(o -> CharSequenceUtil.isNotBlank(o.getOrgCode())).toList();
        if (CollUtil.isEmpty(organizationList)) {
            return START;
        }
        //再自增AtomicInteger保证线程安全
        AtomicInteger count = new AtomicInteger(organizationList.size());
        count.getAndIncrement();
        // 将数值补足为2位字符串
        return String.format("%02d", count.get());
    }


    /**
     * 新增组织
     *
     * @param sysOrganizationUpsertVo 实例对象
     * @return 实例对象
     */
    @CacheEvict(cacheNames = {"org", "dept", "post", "role", "user"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(SysOrganizationUpsertVo sysOrganizationUpsertVo) {
        SysOrganization sysOrganization = sysOrganizationUpsertVo.getSysOrganization();
        log.info("Insert organizational information，sysOrganization：{}", sysOrganization);
        //校验启用禁用是否有效
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(sysOrganization.getIsEnabled()))) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        sysOrganization.setInitPassword(passwordEncoder.encode(AdminConstants.PRESET_INIT_PASSWORD));
        SecurityUserInfo user = SecurityUtil.getUser();
        sysOrganization.setTenantId(user.getTenantId());
        sysOrganization.setParentId(AdminConstants.ROOT_ID);
        if (Boolean.FALSE.equals(checkOrgCount(sysOrganization.getTenantId()).getData())) {
            return BaseResult.ofFail(UserErrorCode.ORG_COUNT_IS_MAX);
        }
        // 判重
        check(sysOrganization, null);
        sysOrganization.setOrgId(IdWorker.getId());
        //生成公司编号
        sysOrganization.setOrgCode(PRE + getOrganizationCode());
        //收件信息处理
        List<SysOrgAddressee> addresseeList = sysOrganizationUpsertVo.getAddressees();
        if (CollUtil.isNotEmpty(addresseeList)) {
            addresseeList.forEach(a -> a.setOrgId(sysOrganization.getOrgId()));
            addresseeService.insertAll(addresseeList);
        }
//        //文件关联关系增加
//        List<BizFileReq> bizFileReqs = sysUserService.convertBizFile(sysOrganizationUpsertVo.getFileReq());
//        sysFileService.updateFileRelated(bizFileReqs, sysOrganization.getOrgId());
//        //设置文件关联id
//        setFileRelatedId(sysOrganization);
        baseMapper.insert(sysOrganization);
        // 组织初始化数据
        initDataService.initData(user, sysOrganization, sysTenantMapper.getPvId(sysOrganization.getTenantId()));
        return BaseResult.ofSuccess();
    }

    private void setFileRelatedId(SysOrganization sysOrganization) {
        List<BizFileResp> fileResps = fileRelatedSearchService.getFullFileByObjId(sysOrganization.getOrgId());
        Map<Integer, BizFileResp> fileRespMap = fileResps.stream()
                .collect(Collectors.toMap(f -> Math.toIntExact(f.getObjType()), Function.identity(), (f1, f2) -> f1));
        if (MapUtil.isNotEmpty(fileRespMap)) {
            // 修改公章
            if (fileRespMap.containsKey(FileObjTypeEnum.OFFICIAL_SEAL.getObjType())) {
                sysOrganization.setOfficialSealRelatedId(fileRespMap.get(FileObjTypeEnum.OFFICIAL_SEAL.getObjType()).getRelatedId());
            }
            // 修改合同专用章
            if (fileRespMap.containsKey(FileObjTypeEnum.CONTRACTUAL_OFFICIAL_SEAL.getObjType())) {
                sysOrganization.setContractualOfficialSealRelatedId(fileRespMap
                        .get(FileObjTypeEnum.CONTRACTUAL_OFFICIAL_SEAL.getObjType()).getRelatedId());
            }
            // 修改logo
            if (fileRespMap.containsKey(FileObjTypeEnum.LOGO.getObjType())) {
                sysOrganization.setLogoRelatedId(fileRespMap.get(FileObjTypeEnum.LOGO.getObjType()).getRelatedId());
            }
            // 修改页眉logo
            if (fileRespMap.containsKey(FileObjTypeEnum.HEADER_LOGO.getObjType())) {
                sysOrganization.setHeaderLogoRelatedId(fileRespMap.get(FileObjTypeEnum.HEADER_LOGO.getObjType()).getRelatedId());
            }
            // 修改首页背景图
            if (fileRespMap.containsKey(FileObjTypeEnum.LOGIN_BACKGROUND.getObjType())) {
                sysOrganization.setLoginBackgroundRelatedId(fileRespMap.get(FileObjTypeEnum.LOGIN_BACKGROUND.getObjType()).getRelatedId());
            }
            // 修改自定义章1
            if (fileRespMap.containsKey(FileObjTypeEnum.CUSTOM_SEAL_1.getObjType())) {
                sysOrganization.setCustomSeal1RelatedId(fileRespMap.get(FileObjTypeEnum.CUSTOM_SEAL_1.getObjType()).getRelatedId());
            }
            // 修改自定义章2
            if (fileRespMap.containsKey(FileObjTypeEnum.CUSTOM_SEAL_2.getObjType())) {
                sysOrganization.setCustomSeal2RelatedId(fileRespMap.get(FileObjTypeEnum.CUSTOM_SEAL_2.getObjType()).getRelatedId());
            }
            // 修改自定义章3
            if (fileRespMap.containsKey(FileObjTypeEnum.CUSTOM_SEAL_3.getObjType())) {
                sysOrganization.setCustomSeal3RelatedId(fileRespMap.get(FileObjTypeEnum.CUSTOM_SEAL_3.getObjType()).getRelatedId());
            }
        }
    }

    /**
     * 校验租户是否可以新增公司
     *
     * @param tenantId 租户id
     * @return 是否可以新增
     */
    public BaseResult<Boolean> checkOrgCount(Long tenantId) {
        int orgCount = baseMapper.selectTenantOrgCountById(tenantId);
        //校验该租户的公司数量是否超出设定
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<SysOrganization>()
                .eq(SysOrganization::getTenantId, tenantId)
                .eq(SysOrganization::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        return BaseResult.ofSuccess(count < (ObjectUtil.isNull(orgCount) ? 0L : orgCount));
    }


    /**
     * 查询跟据字段名查询公司（校验判重）
     *
     * @param orgId     orgId
     * @param keyName   字段值
     * @param fieldName 字段名称
     * @return 匹配的行数
     */
    private Long checkUnique(String keyName, String fieldName, Long orgId) {
        return baseMapper.selectOrgCount(keyName, fieldName, orgId);
    }


    /**
     * 修改组织
     *
     * @param sysOrganizationUpsertVo 实例对象
     * @return 实例对象
     */
    @SysEdit(operateType = OperateTypeEnum.EDIT, tablePreFix = TablePreFixEnum.ORG,
            keyPreFix = RedisCachePreFixEnum.ORG, cla = OrgEditDataVo.class,
            beanClass = SysOrganizationService.class, method = "getEditData")
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "org", allEntries = true)
    public BaseResult<Object> update(SysOrganizationUpsertVo sysOrganizationUpsertVo, OrgEditDataVo editDataVo) {
        SysOrganization newOrganization = sysOrganizationUpsertVo.getSysOrganization();
        log.info("update org,org:{}", newOrganization);
        check(newOrganization, newOrganization.getOrgId());
        SysOrganization oldOrganization = getById(newOrganization.getOrgId());
        BeanUtil.copyProperties(newOrganization, oldOrganization);
        // 附件修改
        List<BizFileReq> bizFileReqs = sysUserService.convertBizFile(sysOrganizationUpsertVo.getFileReq());
        sysFileService.updateFileRelated(bizFileReqs, newOrganization.getOrgId());
        setFileRelatedId(oldOrganization);

        baseMapper.updateById(oldOrganization);
        return BaseResult.ofSuccess(editDataVo);
    }


    /**
     * 查询公司电子公章地址、页眉logo、用户电子签章等信息
     *
     * @param orgId        当前组织ID
     * @param getSignature 是否获取公章路径
     * @return 电子公章地址
     */
    @Cacheable(cacheNames = "org:user:signature")
    public Map<String, String> getOrgAndUserSignature(Long orgId, Boolean getSignature) {
        SysOrganization organization = getById(orgId);
        Map<String, String> pathMap = new HashMap<>();
        List<Long> fileRelatedIds = new ArrayList<>();
        if (Objects.nonNull(organization)) {
            if (Objects.nonNull(organization.getContractualOfficialSealRelatedId())) {
                fileRelatedIds.add(organization.getContractualOfficialSealRelatedId());
            }
            if (Objects.nonNull(organization.getHeaderLogoRelatedId())) {
                fileRelatedIds.add(organization.getHeaderLogoRelatedId());
            }
            if (Objects.nonNull(organization.getOfficialSealRelatedId())) {
                fileRelatedIds.add(organization.getOfficialSealRelatedId());
            }
            if (Boolean.FALSE.equals(getSignature)) {
                log.info("getOrgAndUserSignature ignore contractualOfficialSeal and companyOfficialSeal");
            }
            Map<Long, SysFileRelated> fileRelatedIdMap = fileRelatedSearchService.getFileRelatedIdMap(fileRelatedIds);
            if (MapUtil.isNotEmpty(fileRelatedIdMap)) {
                if (Boolean.TRUE.equals(getSignature) && fileRelatedIdMap.containsKey(organization.getContractualOfficialSealRelatedId())) {
                    pathMap.put("contractualOfficialSeal", fileRelatedIdMap.get(organization.getContractualOfficialSealRelatedId()).getFilePath());
                }
                if (fileRelatedIdMap.containsKey(organization.getHeaderLogoRelatedId())) {
                    pathMap.put("headerLogo", fileRelatedIdMap.get(organization.getHeaderLogoRelatedId()).getFilePath());
                }
                if (Boolean.TRUE.equals(getSignature) && fileRelatedIdMap.containsKey(organization.getOfficialSealRelatedId())) {
                    pathMap.put("companyOfficialSeal", fileRelatedIdMap.get(organization.getOfficialSealRelatedId()).getFilePath());
                }
            }
        }
        return pathMap;
    }

    private void check(SysOrganization sysOrganization, Long sysOrganization1) {
        // 校验组织名称是否存在
        if (checkUnique(sysOrganization.getOrgName(), "org_name", sysOrganization1) > 0) {
            throw new ServiceException(AdminErrorCode.ORG_NAME_EXIST);
        }
        // 手机号重复校验
        if (checkUnique(sysOrganization.getPhone(), "phone", sysOrganization1) > 0) {
            throw new ServiceException(UserErrorCode.PHONE_EXIST);
        }
        // 邮箱号重复校验
        if (checkUnique(sysOrganization.getEmail(), "email", sysOrganization1) > 0) {
            throw new ServiceException(UserErrorCode.EMAIL_EXIST);
        }
    }


    /**
     * 通过主键删除组织
     *
     * @param orgId 主键
     * @return 是否成功
     */
    @CacheEvict(cacheNames = "org", allEntries = true)
    public BaseResult<Boolean> deleteById(Long orgId) {
        if (orgId == null) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        SysOrganization organization = getById(orgId);
        if (Objects.isNull(organization)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 校验组织是否关联了部门
        Long deptCount = baseMapper.getDeptCountByOrgId(orgId);
        if (deptCount > 0) {
            return BaseResult.ofFail(AdminErrorCode.ORG_HAS_DEPT);
        }
        // 校验组织是否关联了用户
        List<Long> userIdList = userQueryService.getOrgUserIds(orgId);
        if (CollUtil.isNotEmpty(userIdList)
                && Objects.nonNull(getOrgGeneralManager(orgId, organization.getTenantId()))) {
            return BaseResult.ofFail(AdminErrorCode.ORG_HAS_USER);
        }
        addresseeService.deleteByOrgIds(CollUtil.toList(orgId));
        return BaseResult.ofSuccess(baseMapper.deleteById(orgId) > 0);
    }

    /**
     * 组织树列表
     *
     * @return 组织树列表
     */
    //@Cacheable(cacheNames = "dept:orgTree", sync = true)
    public List<SysOrgTreeVo> getTreeList() {
        return buildOrgTree(sysDeptMapper.deptTree(null), Boolean.FALSE);
    }

    /**
     * 构建组织结构树形结构
     *
     * @return {@link SysOrgTreeVo}
     */
    public List<SysOrgTreeVo> buildOrgTree(List<OrgTreeNode> nodeList, Boolean flag) {
        List<SysOrganizationListVo> orgList = getList();
        //仅当查询为角色树时，添加默认角色组
        if (Boolean.TRUE.equals(flag)) {
            SysOrganizationListVo sysOrganizationListVo = new SysOrganizationListVo();
            sysOrganizationListVo.setOrgId(-1L);
            sysOrganizationListVo.setOrgName("默认角色组");
            sysOrganizationListVo.setOrgCode("DEFAULT_ROLE");
            orgList.add(sysOrganizationListVo);
        }

        List<SysOrgTreeVo> orgVos = Lists.newArrayList();
        if (CollUtil.isNotEmpty(orgList)) {
            List<OrgTreeNode> orgTree = ForestNodeMerger.merge(nodeList);
            Map<Long, List<OrgTreeNode>> stringListMap =
                    orgTree.stream().collect(Collectors.groupingBy(OrgTreeNode::getOrgId));

            orgList.forEach(org -> {
                SysOrgTreeVo orgVo = new SysOrgTreeVo();
                BeanUtil.copyProperties(org, orgVo);
                if (stringListMap.containsKey(org.getOrgId())) {
                    List<OrgTreeNode> treeNodes = stringListMap.get(org.getOrgId());
                    orgVo.setNodes(treeNodes);
                }
                orgVos.add(orgVo);
            });
        }
        return orgVos;
    }


    /**
     * 组织分页列表
     *
     * @return {@link SysOrganizationVo}
     */
    @Cacheable(cacheNames = "org:getPage", keyGenerator = "userIdKeyGenerator", unless = "#result.data == null || #result.data.size == 0")
    public BaseResult<Page<SysOrganizationPageVo>> getPage(SysOrganizationReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        Page<SysOrganizationPageVo> page = baseMapper.getOrgPage(user.getTenantId(), reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        String sealUploadName = i18nConverter.convertConstant(CommonConstants.UPLOADED, locale);
        String sealNotUploadName = i18nConverter.convertConstant(CommonConstants.NOT_UPLOADED, locale);
        page.getRecords().forEach(r -> {
            if (Boolean.TRUE.equals(r.getSealStatus())) {
                r.setSealStatusName(sealUploadName);
            } else {
                r.setSealStatusName(sealNotUploadName);
            }
        });
        return BaseResult.ofSuccess(page);
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public List<OrgEditDataVo> getEditData(List<Long> orgIds) {
        if (CollUtil.isNotEmpty(orgIds)) {
            List<SysOrganization> sysOrganizations = listByIds(orgIds);
            List<OrgEditDataVo> trans = CollUtil.trans(sysOrganizations, i -> {
                OrgEditDataVo editDataVo = new OrgEditDataVo();
                BeanUtil.copyProperties(i, editDataVo);
                return editDataVo;
            }).stream().toList();
            // TODO: 2024/10/6 文件关联性删除后，90天内可以继续查询旧文件，需变更为将修改记录与文件相关联生成新的关联关系，不在引用原关联关系
            List<Long> officialSealRelatedIds = sysOrganizations.stream()
                    .map(SysOrganization::getOfficialSealRelatedId).toList();
            List<Long> contractualOfficialSealRelatedIds = sysOrganizations.stream()
                    .map(SysOrganization::getContractualOfficialSealRelatedId).toList();

            Set<Long> fileRelatedIds = CollUtil.unionDistinct(officialSealRelatedIds, contractualOfficialSealRelatedIds);
            Map<Long, SysFileRelated> objIdFilePathMap = fileRelatedSearchService.getFileRelatedIdMap(fileRelatedIds);
            for (OrgEditDataVo t : trans) {
                if (objIdFilePathMap.containsKey(t.getOfficialSealRelatedId())) {
                    t.setOfficialSeal(objIdFilePathMap.get(t.getOfficialSealRelatedId()).getFileId().toString());
                }
                if (objIdFilePathMap.containsKey(t.getContractualOfficialSealRelatedId())) {
                    t.setContractualOfficialSeal(objIdFilePathMap.get(t.getContractualOfficialSealRelatedId()).getFileId().toString());
                }
            }
            return trans;
        }
        return Collections.emptyList();
    }

    /**
     * 组织机构启用|停用
     *
     * @return 启用|停用
     */
    @CacheEvict(cacheNames = {"org", "dept"}, allEntries = true)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        return QuickSqlUtil.enableOrDisable(reqVo, this.baseMapper);
    }

    /**
     * 组织列表
     *
     * @return 组织列表
     */
    public List<SysOrganizationListVo> getList() {
        SecurityUserInfo securityUserInfo = SecurityUtil.getUser();
        //如果是租户管理员，则默认获取所有名下公司
        if (Boolean.TRUE.equals(securityUserInfo.getIsTenantAdmin())) {
            return baseMapper.getTenantOrgList(securityUserInfo.getTenantId(), null);
        }
        //如果不是租户管理员，则只获取当前所在公司
        return CollUtil.newArrayList(baseMapper.getTenantOrgList(null,
                Collections.singletonList(securityUserInfo.getOrgId())));
    }

    /**
     * 组织列表
     *
     * @return 组织列表
     */
    @Cacheable(cacheNames = "org:getAllList", unless = "#result?.size() == 0")
    public List<SysOrganizationListVo> getAllList() {
        SecurityUserInfo securityUserInfo = SecurityUtil.getUser();
        //如果当前登录人是租户管理员，拉出租户所有组织
        if (Boolean.TRUE.equals(securityUserInfo.getIsTenantAdmin())) {
            return baseMapper.getTenantOrgList(securityUserInfo.getTenantId(), null);
        } else {
            // 普通用户角色 只取当前组织
            return BeanUtil.copyToList(securityUserInfo.getOrgList(), SysOrganizationListVo.class);
        }
    }

    /**
     * 获取总经理
     *
     * @param orgId    组织id
     * @param tenantId 租户ID
     * @return 管理员
     */
    public SysUser getOrgGeneralManager(Long orgId, Long tenantId) {
        SysRole role = roleMapper.getSuperRole(orgId, tenantId, RoleTypeEnum.GENERAL_MANAGER.getRoleType());
        if (Objects.nonNull(role)) {
            //获取用户角色关联
            List<SysUserRole> sysUserRoleList = userRoleService.getListByRole(CollUtil.toList(role.getRoleId()), tenantId);
            if (CollUtil.isNotEmpty(sysUserRoleList)) {
                //获取用户
                return sysUserService.getBaseMapper().selectById(sysUserRoleList.get(0).getUserId());
            }
        }
        return null;
    }


    /**
     * 根据租户获取所有组织信息
     *
     * @param tenantId 租户id
     * @return 租户对应的组织
     */
    public List<SysOrganization> getAllOrganizationByTenantId(Long tenantId) {
        return baseMapper.selectAllOrganizationByTenantId(tenantId);
    }

    /**
     * 根据租户获取所有组织信息
     *
     * @param tenantIds 租户ids
     * @return 租户对应的组织
     */
    public List<SysOrganization> getAllOrganizationByTenantIds(List<Long> tenantIds) {
        return baseMapper.selectAllOrganizationByTenantIds(tenantIds);
    }

    /**
     * 获取所有组织id集合 (用于历史数据的修复/初始化等操作)
     *
     * @return key: orgId value tenantId
     */
    public Map<Long, Long> getAllOrganizationMap() {
        List<SysOrganization> allOrganization = getAllOrganization();
        if (CollUtil.isEmpty(allOrganization)) {
            return Maps.newHashMap();
        }

        return allOrganization.stream().collect(
                Collectors.toMap(SysOrganization::getOrgId, SysOrganization::getTenantId));
    }

    /**
     * 获取所有组织id集合 (用于历史数据的修复/初始化等操作)
     *
     * @return 组织id的集合
     */
    public List<SysOrganization> getAllOrganization() {
        List<Long> tenantIdList = sysTenantMapper.getAllTenantId();
        List<SysOrganization> result = Lists.newArrayList();
        for (Long tenantId : tenantIdList) {
            List<SysOrganization> sysOrganizationList = getAllOrganizationByTenantId(tenantId);
            if (CollUtil.isEmpty(sysOrganizationList)) {
                continue;
            }
            result.addAll(sysOrganizationList);
        }
        return result;
    }

    @Override
    public Object getPrintData(PrintModel model) {
        return queryById(SecurityUtil.getUser().getOrgId());
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<SysOrganization> manages = this.list(new LambdaQueryWrapper<SysOrganization>()
                .in(SysOrganization::getOrgId, ids));
        for (SysOrganization info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getOrgCode());
            model.setObjId(info.getOrgId());
            codes.add(model);
        }
        return codes;
    }

    public BaseResult<Object> sealSee(Long id) {
        SysOrganizationSealRespVo sealResp = new SysOrganizationSealRespVo();
        SysOrganization organization = getById(id);
        List<BizFileResp> fileByObjId = fileRelatedSearchService.getFullFileByObjId(id);
        sealResp.setOrgId(id);
        sealResp.setOrgCode(organization.getOrgCode());
        // 附件信息
        List<BizFileRespVo> fileRespVoList = new ArrayList<>();
        for (BizFileResp resp : fileByObjId) {
            BizFileRespVo vo = new BizFileRespVo();
            BeanUtil.copyProperties(resp, vo);
            fileRespVoList.add(vo);
        }
        sealResp.setFileResp(fileRespVoList);
        Map<Long, BizFileRespVo> respVoMap = fileRespVoList.stream().collect(Collectors.toMap(BizFileRespVo::getRelatedId,
                Function.identity(), (p1, p2) -> p1));
        if (Objects.nonNull(organization.getOfficialSealRelatedId())) {
            BizFileRespVo officialSeal = respVoMap.get(organization.getOfficialSealRelatedId());
            if (Objects.nonNull(officialSeal)) {
                sealResp.setOfficialSeal(officialSeal.getFileId());
            }
        }
        if (Objects.nonNull(organization.getContractualOfficialSealRelatedId())) {
            BizFileRespVo contractualOfficialSeal = respVoMap.get(organization.getContractualOfficialSealRelatedId());
            if (Objects.nonNull(contractualOfficialSeal)) {
                sealResp.setContractualOfficialSeal(contractualOfficialSeal.getFileId());
            }
        }
        if (Objects.nonNull(organization.getFinancialSealRelatedId())) {
            BizFileRespVo financialSeal = respVoMap.get(organization.getFinancialSealRelatedId());
            if (Objects.nonNull(financialSeal)) {
                sealResp.setFinancialSeal(financialSeal.getFileId());
            }
        }
        if (Objects.nonNull(organization.getCustomSeal1RelatedId())) {
            BizFileRespVo customSeal1 = respVoMap.get(organization.getCustomSeal1RelatedId());
            if (Objects.nonNull(customSeal1)) {
                sealResp.setCustomSeal1(customSeal1.getFileId());
            }
        }
        if (Objects.nonNull(organization.getCustomSeal2RelatedId())) {
            BizFileRespVo customSeal2 = respVoMap.get(organization.getCustomSeal2RelatedId());
            if (Objects.nonNull(customSeal2)) {
                sealResp.setCustomSeal2(customSeal2.getFileId());
            }
        }
        if (Objects.nonNull(organization.getCustomSeal3RelatedId())) {
            BizFileRespVo customSeal3 = respVoMap.get(organization.getCustomSeal3RelatedId());
            if (Objects.nonNull(customSeal3)) {
                sealResp.setCustomSeal3(customSeal3.getFileId());
            }
        }
        return BaseResult.ofSuccess(sealResp);
    }

    @SysEdit(operateType = OperateTypeEnum.EDIT, tablePreFix = TablePreFixEnum.ORG,
            keyPreFix = RedisCachePreFixEnum.ORG, cla = OrgEditDataVo.class,
            beanClass = SysOrganizationService.class, method = "getSealEditData")
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "org", allEntries = true)
    public BaseResult<Object> seal(SysOrganizationSealVo sealVo, OrgEditDataVo editDataVo) {
        SysOrganization organization = getById(sealVo.getOrgId());
        if (ObjectUtil.isNull(organization)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 附件修改
        List<BizFileReq> bizFileReqs = sysUserService.convertBizFile(sealVo.getFileReq());
        sysFileService.updateFileRelated(bizFileReqs, organization.getOrgId());
        List<BizFileResp> fileResps = fileRelatedSearchService.getFullFileByObjId(sealVo.getOrgId());
        Map<Integer, BizFileResp> fileRespMap = fileResps.stream()
                .collect(Collectors.toMap(f -> Math.toIntExact(f.getObjType()),
                        Function.identity(), (f1, f2) -> f1.getCreateTime().getTime() > f2.getCreateTime().getTime() ? f1 : f2));
        if (MapUtil.isNotEmpty(fileRespMap)) {
            // 修改公章
            if (fileRespMap.containsKey(FileObjTypeEnum.OFFICIAL_SEAL.getObjType())) {
                organization.setOfficialSealRelatedId(fileRespMap.get(FileObjTypeEnum.OFFICIAL_SEAL.getObjType()).getRelatedId());
            }
            // 修改合同专用章
            if (fileRespMap.containsKey(FileObjTypeEnum.CONTRACTUAL_OFFICIAL_SEAL.getObjType())) {
                organization.setContractualOfficialSealRelatedId(fileRespMap
                        .get(FileObjTypeEnum.CONTRACTUAL_OFFICIAL_SEAL.getObjType()).getRelatedId());
            }
            // 修改财务专用章
            if (fileRespMap.containsKey(FileObjTypeEnum.FINANCE_SEAL.getObjType())) {
                organization.setFinancialSealRelatedId(fileRespMap.get(FileObjTypeEnum.FINANCE_SEAL.getObjType()).getRelatedId());
            }
            // 修改自定义章1
            if (fileRespMap.containsKey(FileObjTypeEnum.CUSTOM_SEAL_1.getObjType())) {
                organization.setCustomSeal1RelatedId(fileRespMap.get(FileObjTypeEnum.CUSTOM_SEAL_1.getObjType()).getRelatedId());
            }
            // 修改自定义章2
            if (fileRespMap.containsKey(FileObjTypeEnum.CUSTOM_SEAL_2.getObjType())) {
                organization.setCustomSeal2RelatedId(fileRespMap.get(FileObjTypeEnum.CUSTOM_SEAL_2.getObjType()).getRelatedId());
            }
            // 修改自定义章3
            if (fileRespMap.containsKey(FileObjTypeEnum.CUSTOM_SEAL_3.getObjType())) {
                organization.setCustomSeal3RelatedId(fileRespMap.get(FileObjTypeEnum.CUSTOM_SEAL_3.getObjType()).getRelatedId());
            }
        }
        baseMapper.updateById(organization);
        return BaseResult.ofSuccess();
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public OrgEditDataVo getSealEditData(Long orgId) {

        SysOrganization sysOrganization = getById(orgId);

        OrgEditDataVo editDataVo = new OrgEditDataVo();
        editDataVo.setOrgId(orgId);
        editDataVo.setOrgCode(sysOrganization.getOrgCode());

        // TODO: 2024/10/6 文件关联性删除后，90天内可以继续查询旧文件，需变更为将修改记录与文件相关联生成新的关联关系，不在引用原关联关系
        Long officialSealRelatedId = sysOrganization.getOfficialSealRelatedId();
        Long contractualOfficialSealRelatedId = sysOrganization.getContractualOfficialSealRelatedId();
        Long financialSealRelatedId = sysOrganization.getFinancialSealRelatedId();
        Long customSeal1RelatedId = sysOrganization.getCustomSeal1RelatedId();
        Long customSeal2RelatedId = sysOrganization.getCustomSeal2RelatedId();
        Long customSeal3RelatedId = sysOrganization.getCustomSeal3RelatedId();

        Set<Long> fileRelatedIds = CollUtil.newHashSet(officialSealRelatedId, contractualOfficialSealRelatedId, financialSealRelatedId,
                customSeal1RelatedId, customSeal2RelatedId, customSeal3RelatedId);
        Map<Long, SysFileRelated> objIdFilePathMap = fileRelatedSearchService.getFileRelatedIdMap(fileRelatedIds);

        if (objIdFilePathMap.containsKey(sysOrganization.getOfficialSealRelatedId())) {
            editDataVo.setOfficialSeal(objIdFilePathMap.get(sysOrganization.getOfficialSealRelatedId()).getFileId().toString());
        }
        if (objIdFilePathMap.containsKey(sysOrganization.getContractualOfficialSealRelatedId())) {
            editDataVo.setContractualOfficialSeal(objIdFilePathMap.get(sysOrganization.getContractualOfficialSealRelatedId()).getFileId().toString());
        }
        if (objIdFilePathMap.containsKey(sysOrganization.getFinancialSealRelatedId())) {
            editDataVo.setFinancialSeal(objIdFilePathMap.get(sysOrganization.getFinancialSealRelatedId()).getFileId().toString());
        }
        if (objIdFilePathMap.containsKey(sysOrganization.getCustomSeal1RelatedId())) {
            editDataVo.setCustomSeal1(objIdFilePathMap.get(sysOrganization.getCustomSeal1RelatedId()).getFileId().toString());
        }
        if (objIdFilePathMap.containsKey(sysOrganization.getCustomSeal2RelatedId())) {
            editDataVo.setCustomSeal2(objIdFilePathMap.get(sysOrganization.getCustomSeal2RelatedId()).getFileId().toString());
        }
        if (objIdFilePathMap.containsKey(sysOrganization.getCustomSeal3RelatedId())) {
            editDataVo.setCustomSeal3(objIdFilePathMap.get(sysOrganization.getCustomSeal3RelatedId()).getFileId().toString());
        }
        return editDataVo;
    }


    public Map<Long, String> queryOrgNameMap() {
        List<SysOrganization> sysOrganizations = baseMapper.queryOrgNameMap();
        return sysOrganizations.stream().collect(Collectors.toMap(SysOrganization::getOrgId, SysOrganization::getOrgName));
    }
}
