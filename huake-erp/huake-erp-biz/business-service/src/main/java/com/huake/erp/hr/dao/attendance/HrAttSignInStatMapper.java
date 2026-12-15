package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInStatQueryReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatAbnormalRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatRankRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatSummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInStatTrendRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 签到事实只读聚合，消费统一权限准备入口生成的用户范围，保留租户拦截和数据库分页。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Mapper
public interface HrAttSignInStatMapper {
    /**
     * 一次聚合五指标及可复算的时长分子、分母。
     */
    HrAttSignInStatSummaryRespVo summary(@Param("reqVo") HrAttSignInStatQueryReqVo reqVo);

    /**
     * 按签到时间归入自然周期。
     */
    List<HrAttSignInStatTrendRespVo> trend(@Param("reqVo") HrAttSignInStatQueryReqVo reqVo);

    /**
     * 按稳定标识分组，在数据库分页，total为分组数。
     */
    Page<HrAttSignInStatRankRespVo> rank(Page<HrAttSignInStatRankRespVo> page,
                                         @Param("reqVo") HrAttSignInStatQueryReqVo reqVo);

    /**
     * 最近十条最终异常，按业务终结时间排序。
     */
    List<HrAttSignInStatAbnormalRespVo> recentAbnormal(@Param("reqVo") HrAttSignInStatQueryReqVo reqVo);
}
