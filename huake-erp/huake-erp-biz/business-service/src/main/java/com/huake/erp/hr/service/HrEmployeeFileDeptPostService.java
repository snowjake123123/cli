package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.dao.HrEmployeeFileDeptPostMapper;
import com.huake.erp.hr.entity.HrEmployeeFileDeptPost;
import com.huake.erp.hr.vo.resp.HrEmployeeDeptVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileDeptPostRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileSelectRespVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2026-04-10
 */
@Slf4j
@Service
public class HrEmployeeFileDeptPostService extends ServiceImpl<HrEmployeeFileDeptPostMapper,
        HrEmployeeFileDeptPost> {

    @Resource
    private SysDeptService deptService;

    public List<HrEmployeeFileDeptPostRespVo> getDeptPostListByEmployeeId(Long employeeId) {
        return baseMapper.getDeptPostListByEmployeeId(employeeId);
    }

    /**
     * 获取员工主/非主部门
     *
     * @param employeeId 员工ID
     * @return {@link List }<{@link HrEmployeeFileDeptPost }>
     */
    List<HrEmployeeFileDeptPost> selectDeptPostByMain(Long employeeId, Boolean isMain) {
        return baseMapper.selectDeptPostByMain(employeeId, isMain);
    }

    /**
     * 新增员工部门岗位行
     *
     * @param mainDeptPost 部门岗位行
     */
    public void insert(HrEmployeeFileDeptPost mainDeptPost) {
        baseMapper.insertOne(mainDeptPost);
    }

    /**
     * 更新员工部门岗位行
     *
     * @param mainDeptPost 部门岗位行
     */
    public void updateOne(HrEmployeeFileDeptPost mainDeptPost) {
        baseMapper.updateOne(mainDeptPost);
    }

    /**
     * 批量刷新员工主岗冗余
     *
     * @param employeeIds 员工档案 id 集合
     */
    public void updateBatchMain(List<Long> employeeIds) {
        baseMapper.updateBatchMain(employeeIds);
    }

    List<HrEmployeeFileDeptPost> selectDeptPost(List<Long> employeeIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileDeptPost>().in(HrEmployeeFileDeptPost::getEmployeeId, employeeIds));
    }

    /**
     * 批量填充员工档案所属部门，无有效档案部门时清空部门信息，不回退绑定账号部门。
     *
     * @param employees 员工下拉集合，原地填充部门列表及空部门信息
     */
    public void fillEmployeeDepts(List<HrEmployeeFileSelectRespVo> employees) {
        List<Long> employeeIds = CollUtil.emptyIfNull(employees).stream()
                .map(HrEmployeeFileSelectRespVo::getId).filter(Objects::nonNull).collect(Collectors.toList());
        if (CollUtil.isEmpty(employeeIds)) {
            return;
        }
        // 该表历史数据 tenant_id 不全，走忽略租户的批量查询，避免被租户拦截器过滤后 depts 整体为空
        List<HrEmployeeFileDeptPost> deptPosts = baseMapper.selectByEmployeeIds(employeeIds);
        Map<Long, List<HrEmployeeFileDeptPost>> postsByEmployee = deptPosts.stream()
                .collect(Collectors.groupingBy(HrEmployeeFileDeptPost::getEmployeeId));
        Set<Long> deptIds = deptPosts.stream().map(HrEmployeeFileDeptPost::getDeptId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        Map<Long, String> deptNameMap = deptIds.isEmpty() ? Map.of()
                : deptService.listByIds(deptIds).stream()
                .collect(Collectors.toMap(SysDept::getDeptId, SysDept::getDeptName, (a, b) -> a));
        for (HrEmployeeFileSelectRespVo employee : employees) {
            List<HrEmployeeFileDeptPost> posts = postsByEmployee.get(employee.getId());
            // 已删除或不存在的档案部门不返回，避免前端裸显部门 ID。
            List<HrEmployeeFileDeptPost> validPosts = CollUtil.emptyIfNull(posts).stream()
                    .filter(post -> JHLongUtil.isNotNullOrZero(post.getDeptId()) && deptNameMap.containsKey(post.getDeptId()))
                    .collect(Collectors.toList());
            if (CollUtil.isNotEmpty(validPosts)) {
                List<HrEmployeeDeptVo> depts = validPosts.stream().map(post -> {
                    HrEmployeeDeptVo deptVo = new HrEmployeeDeptVo();
                    deptVo.setDeptId(post.getDeptId());
                    deptVo.setDeptName(deptNameMap.get(post.getDeptId()));
                    deptVo.setIsMain(Boolean.TRUE.equals(post.getIsMain()) ? 1 : 0);
                    return deptVo;
                }).collect(Collectors.toList());
                employee.setDepts(depts);
                continue;
            }
            // 无有效档案部门时同时清空冗余字段，所有调用方统一按无部门处理。
            employee.setDepts(List.of());
            employee.setDeptId(null);
            employee.setDeptName(null);
        }
    }
}
