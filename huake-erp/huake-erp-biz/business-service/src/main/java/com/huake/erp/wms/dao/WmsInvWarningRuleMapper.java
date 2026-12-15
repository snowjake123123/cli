package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsInvWarningRule;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleQueryReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningStatisticalReq;
import com.huake.erp.wms.vo.resp.WmsInvWarningRuleRespVo;
import com.huake.erp.wms.vo.resp.WmsRealTimeWarningRuleVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 库存预警规则表(WmsInvWarningRule)表数据库访问层
 *
 * @author system
 * @since 2023-04-03
 */
@Mapper
public interface WmsInvWarningRuleMapper extends BaseMapper<WmsInvWarningRule> {

    /**
     * 查询规则列表（分页）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 规则列表
     */
    Page<WmsInvWarningRuleRespVo> queryRuleList(Page<WmsInvWarningRuleRespVo> page, @Param("reqVo") WmsInvWarningRuleQueryReqVo reqVo);

    /**
     * 查询规则详情
     *
     * @param id 规则ID
     * @return 规则详情
     */
    WmsInvWarningRuleRespVo queryRuleDetail(@Param("id") Long id);

    /**
     * 检查规则名称是否存在
     *
     * @param ruleName 规则名称
     * @param id       规则ID（更新时排除自身）
     * @return 存在数量
     */
    Integer checkRuleNameExist(@Param("ruleName") String ruleName, @Param("id") Long id);

    /**
     * 查询所有启用的规则
     *
     * @param orgId 组织id
     * @return 启用的规则列表
     */
    List<WmsInvWarningRule> queryAllEnableRules(@Param("orgId") Long orgId);

    /**
     * 查询所有启用的规则与产品信息
     *
     * @param reqVo 查询条件
     * @return 启用的规则列表
     */
    List<WmsInvWarningRuleRespVo> queryEnableRulesAndProducts(@Param("reqVo") WmsInvWarningStatisticalReq reqVo);

    /**
     * 批量更新规则状态
     *
     * @param list 规则列表
     * @return 影响行数
     */
    Integer updateBatchById(@Param("list") List<WmsInvWarningRule> list);

    List<WmsRealTimeWarningRuleVO> queryWarningRulesByPdIds(@Param("pdIds") List<Long> pdIds,
                                                            @Param("orgId") Long orgId);
    @InterceptorIgnore(tenantLine = "true")
    WmsInvWarningRule getByIdForJob(@Param("id") Long objectId);
}
