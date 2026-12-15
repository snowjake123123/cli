package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/**
 * 客户公共服务类
 *
 * @author heyangyang
 * @since 2025-10-22
 */
@Service
public class CrmCommonService {

    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 用户数据处理
     *
     * @param pageVO        查询参数
     * @param allUserIdList 用户ID列表
     * @return 处理结果
     */
    public Page<SysUser> getPageUserResult(PageVO pageVO, List<String> allUserIdList) {
        if (CollUtil.isEmpty(allUserIdList)) {
            return emptyPage(pageVO);
        }

        List<SysUser> userList = getUserListByIds(allUserIdList);
        processNullUser(allUserIdList, userList);
        applySorting(pageVO, userList, SysUser::getUserId);
        applyKeywordFilter(pageVO, userList, SysUser::getRealName);
        return PageUtil.getPage(userList, pageVO.getPageNum(), pageVO.getPageSize());
    }

    /**
     * 部门数据处理 - 基于用户ID
     *
     * @param pageVO     查询参数
     * @param allUserIds 用户ID集合
     * @return 处理结果
     */
    public Page<SysDept> getPageDeptResult(PageVO pageVO, List<String> allUserIds) {
        if (CollUtil.isEmpty(allUserIds)) {
            return emptyPage(pageVO);
        }

        List<Long> userIdList = allUserIds.stream()
                .filter(StringUtils::isNotBlank)
                .map(Long::parseLong)
                .toList();

        Set<Long> userIdSet = new HashSet<>(userIdList);
        List<SysUserDeptRespVo> userDeptList = sysDeptService.getUserDeptByUserIds(pageVO.getOrgId(), userIdSet);

        Map<Long, SysUserDeptRespVo> userDeptRespVoMap = userDeptList.stream().collect(Collectors.toMap(SysUserDeptRespVo::getUserId, Function.identity()));
        int index = 0;
        SysDept nullDept = new SysDept();
        nullDept.setDeptId(NullDefaultConstants.NULL_LONG);
        nullDept.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale()));
        for (Long userId : userIdList) {
            SysUserDeptRespVo sysUserDeptRespVo = userDeptRespVoMap.get(userId);
            if (Objects.nonNull(sysUserDeptRespVo)) {
                userDeptList.remove(sysUserDeptRespVo);
                userDeptList.add(index++, sysUserDeptRespVo);
            } else {
                SysUserDeptRespVo respVo = new SysUserDeptRespVo();
                respVo.setUserId(userId);
                respVo.setDepts(CollUtil.toList(nullDept));
                userDeptList.add(index++, respVo);
            }
        }

        List<SysDept> deptList = userDeptList
                .stream().map(SysUserDeptRespVo::getDepts)
                .flatMap(List::stream)
                .toList()
                .stream()
                .filter(SysDeptService.distinctByDeptId(SysDept::getDeptId))
                .collect(Collectors.toList());

        return processDeptList(pageVO, deptList, allUserIds);
    }

    /**
     * 部门数据处理 - 基于部门ID
     *
     * @param pageVO     查询参数
     * @param allDeptIds 部门ID集合
     * @return 处理结果
     */
    public Page<SysDept> getPageDeptDeptIdResult(PageVO pageVO, List<String> allDeptIds) {
        if (CollUtil.isEmpty(allDeptIds)) {
            return emptyPage(pageVO);
        }

        List<SysDept> deptList = sysDeptService.listByIds(allDeptIds);
        return processDeptList(pageVO, deptList, allDeptIds);
    }

    /**
     * 获取用户列表
     */
    private List<SysUser> getUserListByIds(List<String> userIds) {
        List<Long> userIdList = userIds.stream()
                .filter(userId -> !StringUtils.equals(StringUtils.EMPTY, userId))
                .map(Long::parseLong)
                .toList();

        List<SysUser> users = sysUserService.getUserByIds(userIdList);
        return new ArrayList<>(users);
    }

    /**
     * 处理空用户
     */
    private void processNullUser(List<String> allUserIdList, List<SysUser> userList) {
        int index = 0;
        if (allUserIdList.contains(StringUtils.EMPTY)) {
            SysUser sysUser = new SysUser();
            sysUser.setUserId(NullDefaultConstants.NULL_LONG);
            sysUser.setRealName(StringUtils.EMPTY);
            userList.add(index++, sysUser);
        }

        // 按照查询出的用户进行排序处理
        Map<Long, SysUser> userMap = userList.stream().collect(Collectors.toMap(SysUser::getUserId, Function.identity()));
        for (String userIdStr : allUserIdList) {
            if (StringUtils.equals(StringUtils.EMPTY, userIdStr)) {
                continue;
            }
            Long userId = Long.valueOf(userIdStr);
            SysUser sysUser = userMap.get(userId);
            if (Objects.nonNull(sysUser)) {
                userList.remove(sysUser);
                userList.add(index++, sysUser);
            }
        }
    }

    /**
     * 处理空部门
     *
     * @param allDeptIds 部门ID列表
     * @param deptList   部门列表
     */
    private void processNullDept(List<String> allDeptIds, List<SysDept> deptList) {
        if (allDeptIds.contains(StringUtils.EMPTY)) {
            SysDept sysDept = new SysDept();
            sysDept.setDeptId(NullDefaultConstants.NULL_LONG);
            sysDept.setDeptName(StringUtils.EMPTY);
            deptList.add(0, sysDept);
        }
    }

    /**
     * 处理部门列表
     */
    private Page<SysDept> processDeptList(PageVO pageVO, List<SysDept> deptList, List<String> allQueryIdList) {
//        processNullDept(allQueryIdList, deptList);
        applySorting(pageVO, deptList, SysDept::getDeptId);
        applyKeywordFilter(pageVO, deptList, SysDept::getDeptName);
        return PageUtil.getPage(deptList, pageVO.getPageNum(), pageVO.getPageSize());
    }

    /**
     * 应用关键词过滤
     */
    private <T> void applyKeywordFilter(PageVO pageVO, List<T> list, Function<T, String> nameExtractor) {
        if (StringUtils.isNotBlank(pageVO.getFunnelKeyword())) {
            list.removeIf(item -> !StringUtils.contains(nameExtractor.apply(item), pageVO.getFunnelKeyword()));
        }
    }

    /**
     * 返回空分页
     */
    private <T> Page<T> emptyPage(PageVO pageVO) {
        return PageUtil.getPage(Lists.newArrayList(), pageVO.getPageNum(), pageVO.getPageSize());
    }

    /**
     * 应用排序
     */
    private <T> void applySorting(PageVO pageVO, List<T> list, ToLongFunction<T> idExtractor) {
        if (CollUtil.isEmpty(pageVO.getFunnelSorts())) {
            return;
        }

        List<T> sortedList = new ArrayList<>(list.size());
        List<T> remainingList = new ArrayList<>(list);

        // 排序处理
        Iterator<T> iterator = remainingList.iterator();
        while (iterator.hasNext()) {
            T t = iterator.next();
            Long id = idExtractor.applyAsLong(t);
            if (Objects.nonNull(id) && pageVO.getFunnelSorts().contains(String.valueOf(id))) {
                iterator.remove();
                sortedList.add(t);
            }
        }
        // 添加剩余未排序的项目
        sortedList.addAll(remainingList);
        list.clear();
        list.addAll(sortedList);
    }
}
