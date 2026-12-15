package com.huake.erp.hr.service.attendance;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttOverviewMapper;
import com.huake.erp.hr.enums.attendance.HrAttGuideStepEnum;
import com.huake.erp.hr.enums.attendance.HrAttRiskTypeEnum;
import com.huake.erp.hr.vo.resp.attendance.HrAttOverviewCountsVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOverviewGuideStepVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOverviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOverviewRiskVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 基础设置总览服务（配置指引 + 风险提示，一条 SQL 多列标量组装）。
 *
 * <p>风险卡文案取自 {@link HrAttRiskTypeEnum#getTemplate()}，动态数据用 {@code {}} 占位，
 * 组装时替换为实时数据后整段返回，前端直接展示。</p>
 *
 * <p>风险 type 5/6/7（未加入考勤组、未决同级归属、加班规则待确认）依赖员工归属
 * 裁决引擎，本期不返回（PRD《PRD-考勤管理-考勤设置-PC-v2.19.md》§3.1.3）。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Service
public class HrAttOverviewService {

    @Resource
    private HrAttOverviewMapper hrAttOverviewMapper;

    /**
     * 查询配置指引与风险提示。
     *
     * @return 总览
     */
    public BaseResult<HrAttOverviewRespVo> overview() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        int thisYear = LocalDate.now().getYear();
        HrAttOverviewCountsVo counts =
                hrAttOverviewMapper.selectOverviewCounts(user.getOrgId(), thisYear, thisYear + 1);
        HrAttOverviewRespVo respVo = new HrAttOverviewRespVo();
        respVo.setGuideSteps(buildGuideSteps(counts));
        respVo.setRisks(buildRisks(counts, thisYear));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 组装 7 步配置指引。
     *
     * @param counts 统计值
     * @return 指引列表
     */
    private List<HrAttOverviewGuideStepVo> buildGuideSteps(HrAttOverviewCountsVo counts) {
        List<HrAttOverviewGuideStepVo> steps = new ArrayList<>();
        addStep(steps, HrAttGuideStepEnum.ADMIN, positive(counts.getAdminTotalCnt()));
        addStep(steps, HrAttGuideStepEnum.SHIFT, positive(counts.getShiftCnt()));
        addStep(steps, HrAttGuideStepEnum.GROUP, positive(counts.getGroupCnt()));
        addStep(steps, HrAttGuideStepEnum.LEAVE, positive(counts.getLeaveCnt()));
        addStep(steps, HrAttGuideStepEnum.OVERTIME, positive(counts.getOvertimeCnt()));
        // 节假日：当年或次年任一年有启用数据即视为已配置（风险卡则按年单独判定）
        addStep(steps, HrAttGuideStepEnum.HOLIDAY,
                positive(counts.getHolidayThisYearCnt()) || positive(counts.getHolidayNextYearCnt()));
        addStep(steps, HrAttGuideStepEnum.ANTI_CHEAT, positive(counts.getAntiCheatCnt()));
        return steps;
    }

    /**
     * 组装触发的风险卡（未触发的风险不返回）。
     *
     * @param counts   统计值
     * @param thisYear 当前年份
     * @return 风险列表
     */
    private List<HrAttOverviewRiskVo> buildRisks(HrAttOverviewCountsVo counts, int thisYear) {
        List<HrAttOverviewRiskVo> risks = new ArrayList<>();
        if (!positive(counts.getAdminTotalCnt())) {
            addRisk(risks, HrAttRiskTypeEnum.NO_ADMIN);
        }
        addRiskIfPositive(risks, HrAttRiskTypeEnum.ADMIN_INVALID, counts.getAdminInvalidCnt());
        if (!positive(counts.getShiftCnt())) {
            addRisk(risks, HrAttRiskTypeEnum.NO_SHIFT);
        }
        if (!positive(counts.getGroupCnt())) {
            addRisk(risks, HrAttRiskTypeEnum.NO_GROUP);
        }
        addRiskIfPositive(risks, HrAttRiskTypeEnum.GROUP_LEADER_INVALID, counts.getLeaderInvalidCnt());
        addRiskIfPositive(risks, HrAttRiskTypeEnum.PUNCH_METHOD_MISSING, counts.getPunchMissingCnt());
        addRiskIfPositive(risks, HrAttRiskTypeEnum.REST_SHIFT_MISSING, counts.getRestShiftMissingCnt());
        // 节假日缺失：一年一张卡——当年缺报当年，当年已有而次年缺报次年
        if (!positive(counts.getHolidayThisYearCnt())) {
            addRisk(risks, HrAttRiskTypeEnum.HOLIDAY_MISSING, thisYear);
        } else if (!positive(counts.getHolidayNextYearCnt())) {
            addRisk(risks, HrAttRiskTypeEnum.HOLIDAY_MISSING, thisYear + 1);
        }
        addRiskIfPositive(risks, HrAttRiskTypeEnum.DEVICE_TO_CLEAN, counts.getDeviceInvalidCnt());
        return risks;
    }

    /**
     * 追加指引步骤。
     *
     * @param steps    目标列表
     * @param stepEnum 步骤枚举
     * @param finished 是否完成
     */
    private void addStep(List<HrAttOverviewGuideStepVo> steps, HrAttGuideStepEnum stepEnum, boolean finished) {
        HrAttOverviewGuideStepVo vo = new HrAttOverviewGuideStepVo();
        vo.setStep(stepEnum.getCode());
        vo.setName(stepEnum.getName());
        vo.setFinished(finished);
        steps.add(vo);
    }

    /**
     * 数量大于 0 时追加风险卡（动态数据取该数量）。
     *
     * @param risks    目标列表
     * @param typeEnum 风险类型
     * @param count    数量
     */
    private void addRiskIfPositive(List<HrAttOverviewRiskVo> risks, HrAttRiskTypeEnum typeEnum, Integer count) {
        if (count != null && count > 0) {
            addRisk(risks, typeEnum, count);
        }
    }

    /**
     * 追加风险卡：按枚举模板替换 {} 占位后作为提示文案。
     *
     * @param risks    目标列表
     * @param typeEnum 风险类型
     * @param values   占位符动态数据，按顺序填充；无占位时可不传
     */
    private void addRisk(List<HrAttOverviewRiskVo> risks, HrAttRiskTypeEnum typeEnum, Object... values) {
        HrAttOverviewRiskVo vo = new HrAttOverviewRiskVo();
        vo.setType(typeEnum.getCode());
        vo.setMessage(StrUtil.format(typeEnum.getTemplate(), values));
        risks.add(vo);
    }

    /**
     * 是否存在（数量大于 0）。
     *
     * @param count 数量
     * @return true 表示存在
     */
    private boolean positive(Integer count) {
        return count != null && count > 0;
    }
}
