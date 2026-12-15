package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttOut;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInOutApplyRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 外出主表 Mapper。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Mapper
public interface HrAttOutMapper extends BaseMapper<HrAttOut> {

    /**
     * 联查外出申请公共表与外出差异表，取回签到详情展示所需的全部字段。
     *
     * <p>不按业务状态过滤，已取消的申请同样返回。hr_att_out 无逻辑删除列，
     * 删除条件只加在 hr_att_apply 侧。</p>
     *
     * @param applyId 外出申请ID
     * @param orgId   组织ID
     * @return 外出申请详情；不存在或已删除时为空
     */
    HrAttSignInOutApplyRespVo selectOutApplyById(@Param("applyId") Long applyId, @Param("orgId") Long orgId);
}
