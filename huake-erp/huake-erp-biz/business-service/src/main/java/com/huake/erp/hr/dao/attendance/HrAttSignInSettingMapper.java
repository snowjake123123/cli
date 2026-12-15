package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttSignInSetting;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行政考勤签到设置 Mapper。
 *
 * <p>单行就地更新模型：id 即设置行ID；version_no 作并发 CAS 防覆盖凭据。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Mapper
public interface HrAttSignInSettingMapper extends BaseMapper<HrAttSignInSetting> {

    /**
     * 查询组织当前设置行（组织内仅一行，直接取首行）。
     *
     * <p>租户条件由拦截器统一处理。</p>
     *
     * @param orgId 组织ID
     * @return 当前设置行；组织无设置时返回 null
     */
    HrAttSignInSetting selectCurrentByOrg(@Param("orgId") Long orgId);
}