package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttGroupWorkdayMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttGroupWorkday;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupWorkdayReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWorkdayRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 行政考勤组工作周服务。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Slf4j
@Service
public class HrAttGroupWorkdayService extends ServiceImpl<HrAttGroupWorkdayMapper, HrAttGroupWorkday> {

    @Resource
    private HrAttShiftMapper shiftMapper;

    /**
     * 单条SQL查询工作周列表（LEFT JOIN班次主表获取timeSummary）。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return 工作周响应列表
     */
    public List<HrAttGroupWorkdayRespVo> selectWorkdayRespVo(Long groupId, Long orgId) {
        return baseMapper.selectWorkdayRespVo(groupId, orgId);
    }

    /**
     * 按考勤组ID集合批量查询工作周（LEFT JOIN 班次一次带出名称与时间段摘要）。
     *
     * @param groupIds 考勤组行ID集合
     * @param orgId    组织ID
     * @return 工作周响应列表，为空集合时直接返回空列表
     */
    public List<HrAttGroupWorkdayRespVo> listVoByGroupIds(Collection<Long> groupIds, Long orgId) {
        if (CollUtil.isEmpty(groupIds)) {
            return Collections.emptyList();
        }
        return baseMapper.selectWorkdayRespVoByGroupIds(groupIds, orgId);
    }

    /**
     * 按考勤组查询工作周（周一至周日顺序）。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return 工作周列表
     */
    public List<HrAttGroupWorkday> listByGroupId(Long groupId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttGroupWorkday>()
                .eq(HrAttGroupWorkday::getGroupVersionId, groupId)
                .eq(HrAttGroupWorkday::getOrgId, orgId)
                .orderByAsc(HrAttGroupWorkday::getWeekDay));
    }

    /**
     * 按考勤组与周几精确查询工作周（单日解析用，避免拉取整组 7 条）。
     *
     * <p>过滤条件与 {@link #listByGroupId} 保持一致（考勤组 + 组织，租户与软删除由框架追加），
     * 仅额外增加 week_day 等值条件。</p>
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @param weekDay 周几：1周一 至 7周日
     * @return 工作周配置；该周几未配置时返回 null
     */
    public HrAttGroupWorkday findByGroupIdAndWeekDay(Long groupId, Long orgId, Integer weekDay) {
        return getOne(new LambdaQueryWrapper<HrAttGroupWorkday>()
                .eq(HrAttGroupWorkday::getGroupVersionId, groupId)
                .eq(HrAttGroupWorkday::getOrgId, orgId)
                .eq(HrAttGroupWorkday::getWeekDay, weekDay), false);
    }

    /**
     * 按考勤组ID集合批量查询工作周（列表页聚合用，避免逐行查询）。
     *
     * @param groupIds 考勤组ID集合
     * @param orgId    组织ID
     * @return 工作周列表
     */
    public List<HrAttGroupWorkday> listByGroupIds(List<Long> groupIds, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttGroupWorkday>()
                .in(HrAttGroupWorkday::getGroupVersionId, groupIds)
                .eq(HrAttGroupWorkday::getOrgId, orgId)
                .orderByAsc(HrAttGroupWorkday::getWeekDay));
    }

    /**
     * 按考勤组删除工作周（重写子表前调用）。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     */
    public void removeByGroupId(Long groupId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttGroupWorkday>()
                .eq(HrAttGroupWorkday::getGroupVersionId, groupId)
                .eq(HrAttGroupWorkday::getOrgId, orgId));
    }

    /**
     * 保存考勤组工作周（固定 7 条）。
     *
     * @param version  尚未提交的新组版本
     * @param requests 完整明细请求
     * @param user     当前操作人
     * @param basis    原始完整版本，用于保留未改变的班次引用
     */
    public void saveByVersion(HrAttGroupVersion version, List<HrAttGroupWorkdayReqVo> requests,
                              SimpleUserInfo user, HrAttGroupSnapshot basis) {
        if (requests == null || requests.isEmpty()) {
            return;
        }
        List<Long> ids = requests.stream().filter(row -> Integer.valueOf(1).equals(row.getDateType()))
                .map(HrAttGroupWorkdayReqVo::getShiftId).filter(Objects::nonNull).distinct().toList();
        Map<Long, HrAttShift> latest = ids.isEmpty() ? Map.of() : shiftMapper.selectLatestByIds(ids).stream()
                .collect(Collectors.toMap(HrAttShift::getId, Function.identity()));
        List<HrAttGroupWorkday> rows = requests.stream().map(request -> {
            HrAttGroupWorkday row = BeanUtil.copyProperties(request, HrAttGroupWorkday.class);
            row.setId(null);
            row.setGroupVersionId(version.getId());
            if (Integer.valueOf(1).equals(request.getDateType())) {
                HrAttShift shift = request.getShiftId() == null ? null : latest.get(request.getShiftId());
                if (shift == null || !Objects.equals(shift.getOrgId(), user.getOrgId())) {
                    throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
                }
                Long pinned = basis == null ? null : basis.getWorkdays().stream()
                        .filter(old -> Objects.equals(old.getWeekDay(), request.getWeekDay())
                                && Objects.equals(old.getShiftId(), request.getShiftId()))
                        .map(HrAttGroupWorkday::getShiftVersionId).findFirst().orElse(null);
                row.setShiftVersionId(pinned == null ? shift.getShiftVersionId() : pinned);
            } else {
                row.setShiftVersionId(null);
            }
            row.setOrgId(user.getOrgId());
            row.setTenantId(user.getTenantId());
            return row;
        }).toList();
        baseMapper.insert(rows);
    }
}
