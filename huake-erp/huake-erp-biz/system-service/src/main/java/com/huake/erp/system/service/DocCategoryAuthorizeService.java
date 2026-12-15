package com.huake.erp.system.service;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.system.entity.DocCategoryAuthorize;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.model.system.vo.req.DocCategoryAuthUpsertVo;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.DocCategoryAuthorizeMapper;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 文档分类授权关联表----部门用户一体(DocCategoryAuthorize)表服务实现类
 *
 * @author kimi
 * @since 2023-11-20
 */
@Service
@Slf4j
public class DocCategoryAuthorizeService extends ServiceImpl<DocCategoryAuthorizeMapper, DocCategoryAuthorize> {

    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 获取拥有权限的类别ID列表
     *
     * @return 用户授权类别ID列表
     */
    public List<Long> getUserCategoryIds(DocCategoryAuthTypeEnum docCategoryAuthTypeEnum) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> categoryIds = baseMapper.selectCategoryIds(user.getUserId(),
                user.getOrgId(), docCategoryAuthTypeEnum.getType(),
                user.isOrgGeneralManager());
        if (CollUtil.isNotEmpty(categoryIds)) {
            return categoryIds;
        }
        // 为空认为当前登录人未拥有任何分类权限，此时给默认值-999，调用处太多避免代码中再判空
        return CollUtil.toList(CommonConstants.SYSTEM_REDUNDANCY);
    }


    public List<Long> selectCategoryObjIds(List<Long> categoryIds, DocCategoryAuthTypeEnum docCategoryAuthTypeEnum) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.selectCategoryObjIds(categoryIds, user.getUserId(),
                user.getOrgId(), docCategoryAuthTypeEnum.getType());
    }

    /**
     * 判断分类是否授权
     *
     * @param categoryIds 分类ID
     * @return true：已授权
     */
    public Boolean checkCateGoryAuth(List<Long> categoryIds, DocCategoryAuthTypeEnum docCategoryAuthTypeEnum) {
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return true;
        }
        return CollUtil.containsAll(getUserCategoryIds(docCategoryAuthTypeEnum), categoryIds);
    }

    /**
     * 通过用户ID查询被授权主体id(库中有数据的，并非全部有权限的)
     *
     * @return 实例对象
     */
    public List<Long> selectUserAuthObjIds(SecurityUserInfo userInfo,
                                           DocCategoryAuthTypeEnum docCategoryAuthTypeEnum) {
        return baseMapper.selectUserAuthObjIds(userInfo.getUserId(),
                userInfo.getOrgId(),
                docCategoryAuthTypeEnum.getType());
    }

    /**
     * 批量查询分类授权
     *
     * @return 实例对象
     */
    public Map<Long, DocCategoryAuthRespVo> selectCategoryAuth(List<Long> objIds, Integer categoryType) {
        if (CollUtil.isEmpty(objIds)) {
            return MapUtil.newHashMap();
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<DocCategoryAuthorize> authorizes = baseMapper.selectAuth(objIds, user.getOrgId(), categoryType);
        if (CollUtil.isEmpty(authorizes)) {
            return MapUtil.newHashMap();
        }

        Map<Long, List<DocCategoryAuthorize>> authorizeMap = authorizes.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(DocCategoryAuthorize::getObjId));
        SysUserReqVo reqVo = new SysUserReqVo();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserStatus(EnableDisableEnum.ENABLE.getValue());
        List<SysUserListVo> userList = sysUserQueryService.selectUserList(reqVo);
        Map<Long, SysUserListVo> userListVoMap = userList.stream().collect(Collectors.toMap(SysUserListVo::getUserId, Function.identity(), (c1, c2) -> c1));
        List<SysDeptListVo> depts = deptService.getOrgDeptListVo();
        Map<Long, SysDeptListVo> deptListVoMap = depts.stream().collect(Collectors.toMap(SysDeptListVo::getDeptId, Function.identity(), (c1, c2) -> c1));
        Locale locale = UserLocaleContextHolder.getLocale();
        return CollUtil.trans(authorizeMap.keySet(), objId -> {
            List<DocCategoryAuthorize> docCategoryAuthorizes = authorizeMap.get(objId);
            return buildAuth(userListVoMap, deptListVoMap, objId, docCategoryAuthorizes, locale);
        }).stream().collect(Collectors.toMap(DocCategoryAuthRespVo::getObjId, Function.identity(), (c1, c2) -> c1));
    }

    @NotNull
    private DocCategoryAuthRespVo buildAuth(Map<Long, SysUserListVo> userListVoMap,
                                            Map<Long, SysDeptListVo> deptListVoMap,
                                            Long categoryId,
                                            List<DocCategoryAuthorize> docCategoryAuthorizes,
                                            Locale locale) {
        DocCategoryAuthRespVo docCategoryAuthRespVo = new DocCategoryAuthRespVo();
        if (CollUtil.isEmpty(docCategoryAuthorizes)) {
            String all = i18nConverter.convertConstant(CommonConstants.ALL, locale);
            docCategoryAuthRespVo.setAuthDeptName(all);
            docCategoryAuthRespVo.setAuthUserName(all);
            return docCategoryAuthRespVo;
        }
        docCategoryAuthRespVo.setObjId(categoryId);
        List<DocCategoryAuthorize> authUser = docCategoryAuthorizes.stream().filter(c -> Objects.equals(c.getDeptOrUser(), 0)).toList();
        List<DocCategoryAuthorize> authDept = docCategoryAuthorizes.stream().filter(c -> Objects.equals(c.getDeptOrUser(), 1)).toList();
        if (CollUtil.isNotEmpty(authUser)) {
            Set<Long> userIds = authUser.stream().map(DocCategoryAuthorize::getDeptOrUserId).collect(Collectors.toSet());
            List<SysUserListVo> users = MapUtil.valuesOfKeys(userListVoMap, userIds.iterator()).stream().filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(users)) {
                docCategoryAuthRespVo.setUsers(users);
                docCategoryAuthRespVo.setAuthUserName(CollUtil.join(users.stream().map(SysUserListVo::getRealName).toList(),
                        StrPool.COMMA));
            }
        }
        if (CollUtil.isNotEmpty(authDept)) {
            Set<Long> deptIds = authDept.stream().map(DocCategoryAuthorize::getDeptOrUserId).collect(Collectors.toSet());
            List<SysDeptListVo> depts = MapUtil.valuesOfKeys(deptListVoMap, deptIds.iterator()).stream().filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(depts)) {
                docCategoryAuthRespVo.setDepts(depts);
                docCategoryAuthRespVo.setAuthDeptName(CollUtil.join(depts.stream().map(SysDeptListVo::getDeptName).toList(),
                        StrPool.COMMA));
            }
        }
        return docCategoryAuthRespVo;
    }

    /**
     * 通过分类ID查询分类授权
     *
     * @param objId 分类
     * @return 实例对象
     */
    public DocCategoryAuthRespVo selectCategoryAuth(Long objId, Integer type) {
        List<DocCategoryAuthorize> docCategoryAuthorizes = baseMapper.selectAuth(CollUtil.newArrayList(objId), SecurityUtil.getUser().getOrgId(), type);
        if (CollUtil.isEmpty(docCategoryAuthorizes)) {
            return null;
        }
        DocCategoryAuthRespVo docCategoryAuthRespVo = new DocCategoryAuthRespVo();
        docCategoryAuthRespVo.setObjId(objId);
        List<DocCategoryAuthorize> authUser = docCategoryAuthorizes.stream().filter(c -> Objects.equals(c.getDeptOrUser(), 0)).toList();
        if (CollUtil.isNotEmpty(authUser)) {
            Set<Long> userIds = authUser.stream().map(DocCategoryAuthorize::getDeptOrUserId).collect(Collectors.toSet());
            List<SysUserListVo> users = sysUserQueryService.getUserListByIds(userIds).stream().filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(users)) {
                docCategoryAuthRespVo.setUsers(users);
                docCategoryAuthRespVo.setAuthUserName(CollUtil.join(users.stream().map(SysUserListVo::getRealName).toList(),
                        StrPool.COMMA));
            }
        }
        List<DocCategoryAuthorize> authDept = docCategoryAuthorizes.stream().filter(c -> Objects.equals(c.getDeptOrUser(), 1)).toList();
        if (CollUtil.isNotEmpty(authDept)) {
            Set<Long> deptIds = authDept.stream().map(DocCategoryAuthorize::getDeptOrUserId).collect(Collectors.toSet());
            List<SysDeptListVo> depts = deptService.getDeptListByIds(deptIds).stream().filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(depts)) {
                docCategoryAuthRespVo.setDepts(depts);
                docCategoryAuthRespVo.setAuthDeptName(CollUtil.join(depts.stream().map(SysDeptListVo::getDeptName).toList(),
                        StrPool.COMMA));
            }
        }
        return docCategoryAuthRespVo;
    }

    /**
     * 授权（新增修改时调用）
     *
     * @param upsertVo 入参
     */
    @Transactional(rollbackFor = Exception.class)
    public void categoryAuth(DocCategoryAuthUpsertVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> userIds = upsertVo.getUserIds();
        List<Long> deptIds = upsertVo.getDeptIds();
        List<Long> categoryIds = upsertVo.getObjIds();
        LambdaQueryWrapper<DocCategoryAuthorize> wrapper = new LambdaQueryWrapper<DocCategoryAuthorize>()
                .in(DocCategoryAuthorize::getObjId, upsertVo.getObjIds())
                .eq(DocCategoryAuthorize::getOrgId, user.getOrgId());
        if (CollUtil.isNotEmpty(list(wrapper))) {
            remove(wrapper);
        }
        if (CollUtil.isEmpty(userIds) && CollUtil.isEmpty(deptIds)) {
            return;
        }
        List<DocCategoryAuthorize> authorizes = new ArrayList<>();
        for (Long categoryId : categoryIds) {
            if (CollUtil.isNotEmpty(userIds)) {
                authorizes.addAll(CollUtil.trans(userIds, userId -> {
                    DocCategoryAuthorize docCategoryAuthorize = new DocCategoryAuthorize();
                    docCategoryAuthorize.setObjId(categoryId);
                    docCategoryAuthorize.setObjType(upsertVo.getObjType());
                    docCategoryAuthorize.setDeptOrUser(0);
                    docCategoryAuthorize.setDeptOrUserId(userId);
                    docCategoryAuthorize.setId(IdWorker.getId());
                    docCategoryAuthorize.setOrgId(user.getOrgId());
                    docCategoryAuthorize.setTenantId(user.getTenantId());
                    return docCategoryAuthorize;
                }));
            }
            if (CollUtil.isNotEmpty(deptIds)) {
                authorizes.addAll(CollUtil.trans(deptIds, deptId -> {
                    DocCategoryAuthorize docCategoryAuthorize = new DocCategoryAuthorize();
                    docCategoryAuthorize.setObjId(categoryId);
                    docCategoryAuthorize.setObjType(upsertVo.getObjType());
                    docCategoryAuthorize.setDeptOrUser(1);
                    docCategoryAuthorize.setDeptOrUserId(deptId);
                    docCategoryAuthorize.setId(IdWorker.getId());
                    docCategoryAuthorize.setOrgId(user.getOrgId());
                    docCategoryAuthorize.setTenantId(user.getTenantId());
                    return docCategoryAuthorize;
                }));
            }
        }
        if (CollUtil.isNotEmpty(authorizes)) {
            saveBatch(authorizes);
        }
    }
}
