package com.huake.erp.risk.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskLimitOverride;
import com.huake.erp.risk.model.vo.req.RiskLimitOverrideReqVo;
import com.huake.erp.risk.model.vo.resp.RiskLimitOverrideRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 风控-覆盖限额表(RiskLimitOverride)数据库访问层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskLimitOverrideMapper extends JhBaseMapper<RiskLimitOverride> {

    /**
     * 覆盖限额分页查询（关联部门/角色/用户名称与模块名称）
     *
     * @param page 分页对象
     * @param vo   查询条件
     * @return 分页结果
     */
    Page<RiskLimitOverrideRespVo> selectOverridePage(Page<RiskLimitOverrideRespVo> page,
                                                     @Param("vo") RiskLimitOverrideReqVo vo);

    /**
     * 计算指定用户在各受控模块上的生效限额
     * <p>生效限额 = 命中的部门/角色/用户覆盖限额取最大（覆盖优先）；未配置覆盖时回落模块默认限额</p>
     *
     * @param userId    用户ID
     * @param moduleIds 模块ID集合，为空表示全部启用模块
     * @param orgId     组织ID，仅计算该组织的模块与覆盖
     * @return key: moduleId, defaultLimit, effectiveLimit
     */
    List<Map<String, Object>> selectEffectiveLimits(@Param("userId") Long userId,
                                                    @Param("moduleIds") List<Long> moduleIds,
                                                    @Param("orgId") Long orgId);

    /**
     * 批量计算多用户在各受控模块上的生效限额（使用量矩阵用）
     *
     * @param userIds   用户ID集合
     * @param moduleIds 模块ID集合
     * @return key: userId, moduleId, effectiveLimit
     */
    List<Map<String, Object>> selectBatchEffectiveLimits(@Param("userIds") List<Long> userIds,
                                                         @Param("moduleIds") List<Long> moduleIds);

}
