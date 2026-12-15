package com.huake.erp.hr.service.attendance;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttSignInStatMapper;
import com.huake.erp.hr.enums.attendance.HrAttSignInAbnormalReasonEnum;
import com.huake.erp.hr.util.attendance.HrAttSignInDurationUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInStatQueryReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatAbnormalRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatRankRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatSummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatTrendRespVo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * PC签到统计，只读当前事实，不在查询中关单或重算历史规则。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Service
public class HrAttSignInStatService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    @Resource
    private HrAttSignInPermissionService permissionService;
    @Resource
    private HrAttSignInStatMapper statMapper;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 五指标，零分钟与缺失时长分别处理。
     */
    public HrAttSignInStatSummaryRespVo summary(HrAttSignInStatQueryReqVo reqVo) {
        prepare(reqVo);
        HrAttSignInStatSummaryRespVo result = statMapper.summary(reqVo);
        result.setStartDate(reqVo.getStartDate());
        result.setEndDate(reqVo.getEndDate());
        result.setScope(Boolean.TRUE.equals(reqVo.getOnlySelf()) ? 1 : 2);
        result.setAvailableRankTypes(Boolean.TRUE.equals(reqVo.getOnlySelf()) ? List.of(2) : List.of(1, 2, 3));
        if (result.getNormalDurationCount() > 0) {
            result.setAverageDurationMinutes(result.getNormalDurationMinutes() / result.getNormalDurationCount());
        }
        result.setAverageDurationText(HrAttSignInDurationUtil.format(result.getAverageDurationMinutes(), i18nConverter));
        return result;
    }

    /**
     * 周期首尾裁剪到请求范围，跨日签退仍归签到日。
     */
    public List<HrAttSignInStatTrendRespVo> trend(HrAttSignInStatQueryReqVo reqVo) {
        prepare(reqVo);
        List<HrAttSignInStatTrendRespVo> result = statMapper.trend(reqVo);
        for (HrAttSignInStatTrendRespVo item : result) {
            LocalDate start = item.getPeriodStart();
            LocalDate end = switch (reqVo.getPeriodType()) {
                case 2 -> start.plusWeeks(1).minusDays(1);
                case 3 -> start.plusMonths(1).minusDays(1);
                case 4 -> start.plusMonths(3).minusDays(1);
                default -> start;
            };
            item.setStartDate(start.isBefore(reqVo.getStartDate()) ? reqVo.getStartDate() : start);
            item.setEndDate(end.isAfter(reqVo.getEndDate()) ? reqVo.getEndDate() : end);
        }
        return result;
    }

    /**
     * 仅本人不可查询人员和部门排行，所有排序和分页均在数据库完成。
     */
    public Page<HrAttSignInStatRankRespVo> rank(HrAttSignInStatQueryReqVo reqVo) {
        prepare(reqVo);
        Page<HrAttSignInStatRankRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (reqVo.getRankType() == null) {
            reqVo.setRankType(Boolean.TRUE.equals(reqVo.getOnlySelf()) ? 2 : 1);
        }
        if (reqVo.getRankType() < 1 || reqVo.getRankType() > 3
                || Boolean.TRUE.equals(reqVo.getOnlySelf()) && reqVo.getRankType() != 2) {
            return page;
        }
        return statMapper.rank(page, reqVo);
    }

    /**
     * 最多十条异常；原因输出枚举编码，由前端翻译。
     */
    public List<HrAttSignInStatAbnormalRespVo> recentAbnormal(HrAttSignInStatQueryReqVo reqVo) {
        prepare(reqVo);
        List<HrAttSignInStatAbnormalRespVo> result = statMapper.recentAbnormal(reqVo);
        for (HrAttSignInStatAbnormalRespVo item : result) {
            item.setAbnormalReasons(Arrays.stream(StrUtil.nullToEmpty(item.getAbnormalReason()).split(","))
                    .map(String::trim).map(HrAttSignInAbnormalReasonEnum::fromName)
                    .filter(Objects::nonNull).map(HrAttSignInAbnormalReasonEnum::getCode).distinct().toList());
        }
        return result;
    }

    /**
     * 统一菜单、人员和UTC+8半开区间；客户端伪造的权限上下文在apply内重置。
     */
    private void prepare(HrAttSignInStatQueryReqVo reqVo) {
        permissionService.checkStatMenu();
        permissionService.apply(reqVo, false);
        if (reqVo.getEndDate() == null) {
            reqVo.setEndDate(LocalDate.now(BUSINESS_ZONE));
        }
        // 先限定数据库支持范围，避免极端入参在日期运算时溢出。
        if (reqVo.getEndDate().getYear() < 1000 || reqVo.getEndDate().getYear() > 9998) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (reqVo.getStartDate() == null) {
            reqVo.setStartDate(reqVo.getEndDate().minusDays(6));
        }
        if (reqVo.getStartDate().isAfter(reqVo.getEndDate())
                || reqVo.getStartDate().getYear() < 1000
                || reqVo.getPeriodType() == null || reqVo.getPeriodType() < 1 || reqVo.getPeriodType() > 4
                || reqVo.getPageNum() == null || reqVo.getPageNum() < 1
                || reqVo.getPageSize() == null || reqVo.getPageSize() < 1 || reqVo.getPageSize() > 200) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        reqVo.setRangeStart(Date.from(reqVo.getStartDate().atStartOfDay(BUSINESS_ZONE).toInstant()));
        reqVo.setRangeEnd(Date.from(reqVo.getEndDate().plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant()));
    }
}
