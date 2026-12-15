package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysTrialApply;
import com.huake.erp.user.vo.resp.SysTrialExpireUserVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author lwk
 * @date 2025/08/19
 */
@Mapper
public interface SysTrialApplyMapper extends BaseMapper<SysTrialApply> {

    @InterceptorIgnore(tenantLine = "true")
    int insertApply(SysTrialApply sysTrialApply);

    @InterceptorIgnore(tenantLine = "true")
    List<SysTrialApply> getAppliesByPhoneOrMail(@Param("phone") String phone,
                                                @Param("email") String email,
                                                @Param("pvId") Long pvId,
                                                @Param("auditStatusList") List<Integer> auditStatusList);

    @InterceptorIgnore(tenantLine = "true")
    SysTrialApply getApplyByUserId(@Param("userId") Long userId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysTrialExpireUserVo> getExpireApplies();

    @InterceptorIgnore(tenantLine = "true")
    void updateExpireStatus(@Param("applyIds") List<Long> applyIds);
}
