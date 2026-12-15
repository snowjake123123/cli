package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleProductReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleProductsQueryReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleQueryReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningStatisticalReq;
import com.huake.erp.wms.vo.resp.WmsInvWarningChartResp;
import com.huake.erp.wms.vo.resp.WmsInvWarningRuleRespVo;
import com.huake.erp.wms.vo.resp.WmsRealTimeWarningPdVo;

import java.util.Date;
import java.util.List;

/**
 * 库存预警服务接口
 *
 * @author system
 * @since 2023-04-03
 */
public interface WmsInvWarningService {

    /**
     * 新增预警规则
     *
     * @param req 规则信息
     * @return 操作结果
     */
    BaseResult<Long> addWarningRule(WmsInvWarningRuleReqVo req);

    /**
     * 更新预警规则
     *
     * @param req 规则信息
     * @return 操作结果
     */
    BaseResult<Object> updateWarningRule(WmsInvWarningRuleReqVo req);

    /**
     * 删除预警规则（支持批量）
     *
     * @param ids 规则ID列表
     * @return 操作结果
     */
    BaseResult<Object> deleteWarningRule(List<Long> ids);

    /**
     * 查询规则详情
     *
     * @param id 规则ID
     * @return 规则详情
     */
    BaseResult<WmsInvWarningRuleRespVo> getWarningRuleDetail(Long id);

    /**
     * 查询规则列表（分页）
     *
     * @param req 查询条件
     * @return 规则列表
     */
    BaseResult<Page<WmsInvWarningRuleRespVo>> getWarningRuleList(WmsInvWarningRuleQueryReqVo req);

    /**
     * 启用/禁用预警规则
     *
     * @param id       规则ID
     * @param isEnable 是否启用
     * @return 操作结果
     */
    BaseResult<Object> updateRuleStatus(Long id, Integer isEnable);

    /**
     * 批量启用/禁用预警规则
     *
     * @param req 请求参数
     * @return 操作结果
     */
    BaseResult<Object> batchUpdateRuleStatus(com.huake.erp.wms.vo.req.WmsInvWarningRuleToggleReqVo req);

    /**
     * 批量添加预警产品
     *
     * @param req 产品关联信息
     * @return 操作结果
     */
    BaseResult<Object> addWarningProducts(WmsInvWarningRuleProductReqVo req);

    /**
     * 删除预警产品关联
     *
     * @param ruleId 规则ID
     * @param pdId   产品ID
     * @return 操作结果
     */
    BaseResult<Object> deleteWarningProduct(Long ruleId, Long pdId);

    /**
     * 检查库存预警
     *
     * @return 检查结果
     */
    BaseResult<Object> checkInventoryWarning();

    /**
     * 查询所有启用的库存预警规则和关联的产品
     *
     * @return {@link List }<{@link WmsInvWarningRuleRespVo }>
     */
    List<WmsInvWarningRuleRespVo> queryEnableRulesAndProducts(WmsInvWarningStatisticalReq req);

    /**
     * 根据规则ID查询关联的产品列表（分页）
     *
     * @param req 查询条件
     * @return 产品列表
     */
    BaseResult<Page<WmsInvWarningRuleRespVo.ProductInfo>> getProductsByRuleId(WmsInvWarningRuleProductsQueryReqVo req);

    BaseResult<WmsInvWarningChartResp> getWarningChart(Long ruleId);


    void generateInventoryWarning(Long objectId, Date triggerTime);
    void realTimeInventoryWarning(List<WmsRealTimeWarningPdVo> warningPdVos);

}
