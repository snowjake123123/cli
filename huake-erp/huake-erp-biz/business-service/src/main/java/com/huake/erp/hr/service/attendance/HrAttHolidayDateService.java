package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttHolidayDateMapper;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 行政考勤节假日日期明细服务。
 *
 * <p>日期明细随节假日版本行复制，先删后插维护；
 * 物理删除，不使用 delete_flag。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Service
public class HrAttHolidayDateService extends ServiceImpl<HrAttHolidayDateMapper, HrAttHolidayDate> {

    /**
     * 按节假日版本行ID集合查询日期明细（升序）。
     *
     * @param holidayIds 版本行ID集合
     * @param orgId      组织ID
     * @return 日期明细列表
     */
    public List<HrAttHolidayDate> listByHolidayIds(List<Long> holidayIds, Long orgId) {
        if (holidayIds == null || holidayIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<HrAttHolidayDate> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(HrAttHolidayDate::getHolidayId, holidayIds)
                .eq(HrAttHolidayDate::getOrgId, orgId)
                .orderByAsc(HrAttHolidayDate::getHolidayDate);
        return baseMapper.selectList(wrapper);
    }

    /**
     * 按节假日版本行ID集合与指定日期查询当天的日期明细（升序）。
     *
     * <p>供单日解析使用：只需判定当天是否为法定节假日，无需像批量那样拉取整个窗口的明细，
     * 故在 {@link #listByHolidayIds} 的条件基础上追加 holiday_date 等值条件缩小扫描范围。
     * 租户与物理删除语义（该表不使用 delete_flag）与既有查询保持一致。</p>
     *
     * @param holidayIds 版本行ID集合
     * @param orgId      组织ID
     * @param holidayDate 指定日期（当天零点）
     * @return 当天的日期明细列表，无命中时返回空列表
     */
    public List<HrAttHolidayDate> findByHolidayIdsAndDate(List<Long> holidayIds, Long orgId, Date holidayDate) {
        if (holidayIds == null || holidayIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<HrAttHolidayDate> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(HrAttHolidayDate::getHolidayId, holidayIds)
                .eq(HrAttHolidayDate::getOrgId, orgId)
                .eq(HrAttHolidayDate::getHolidayDate, holidayDate)
                .orderByAsc(HrAttHolidayDate::getHolidayDate);
        return baseMapper.selectList(wrapper);
    }

    /**
     * 按日期性质查询节假日版本行的日期明细（升序）。
     *
     * <p>走 Mapper 的显式忽略租户方法（条件自带 org_id），供法定生成任务在无登录上下文的
     * 批量场景下复用，同时免去手动路径对租户拦截器的依赖。</p>
     *
     * @param holidayId 版本行ID
     * @param orgId     组织ID
     * @param dateKind  日期性质：1节假日 2调休上班日 3休息日
     * @return 日期明细列表
     */
    public List<HrAttHolidayDate> listByHolidayIdAndKind(Long holidayId, Long orgId, Integer dateKind) {
        return baseMapper.selectByHolidayIdAndKind(holidayId, orgId, dateKind);
    }

    /**
     * 删除节假日版本行的全部日期明细（物理删除）。
     *
     * @param holidayId 版本行ID
     * @param orgId     组织ID
     */
    public void removeByHolidayId(Long holidayId, Long orgId) {
        baseMapper.deleteByHolidayId(holidayId, orgId);
    }

    /**
     * 批量新增日期明细（手写 SQL 不触发 MP 主键填充，ID 在此补齐）。
     *
     * @param list 日期明细集合
     */
    public void saveBatchDates(List<HrAttHolidayDate> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (HrAttHolidayDate item : list) {
            if (item.getId() == null) {
                item.setId(IdWorker.getId());
            }
        }
        baseMapper.insertBatch(list);
    }
}
