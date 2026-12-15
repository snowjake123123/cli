package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.dao.WmsInvWarningResultMapper;
import com.huake.erp.wms.enums.WmsInvWarningLevelTypeEnum;
import com.huake.erp.wms.vo.req.WmsInvWarningStatisticalReq;
import com.huake.erp.wms.vo.resp.WmsInvWarningProdCountResp;
import com.huake.erp.wms.vo.resp.WmsInvWarningStatisticalDetailsVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 库存预警统计Service（以 ERP 当前预警结果表数据库分页，禁止内存分页和请求内全量重算）
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Slf4j
@Service
public class WmsInvWarningStatisticalService {

    @Resource
    private WmsInvWarningResultMapper warningResultMapper;

    /**
     * 查询库存预警统计指标（六种级别计数）
     *
     * @param req 请求vo
     * @return 统计指标
     */
    public WmsInvWarningProdCountResp getWarningStats(WmsInvWarningStatisticalReq req) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        req.setOrgId(simpleUser.getOrgId());
        Map<Integer, Map<String, Object>> stats = warningResultMapper.selectWarningStats(req);
        WmsInvWarningProdCountResp resp = new WmsInvWarningProdCountResp();
        resp.setWarningOverstockCount(0);
        resp.setWarningShortageCount(0);
        resp.setUrgentOverstockCount(0);
        resp.setUrgentShortageCount(0);
        resp.setNormalOverstockCount(0);
        resp.setNormalShortageCount(0);
        if (CollUtil.isEmpty(stats)) {
            return resp;
        }
        stats.forEach((levelType, row) -> {
            Integer count = row == null || row.get("warningCount") == null ? 0
                    : ((Number) row.get("warningCount")).intValue();
            WmsInvWarningLevelTypeEnum levelTypeEnum =
                    WmsInvWarningLevelTypeEnum.getWarningLevelTypeByValue(levelType);
            if (levelTypeEnum == null) {
                return;
            }
            switch (levelTypeEnum) {
                case NORMAL_OVER_STOCK -> resp.setNormalOverstockCount(count);
                case NORMAL_LOW_STOCK -> resp.setNormalShortageCount(count);
                case URGENT_OVER_STOCK -> resp.setUrgentOverstockCount(count);
                case URGENT_LOW_STOCK -> resp.setUrgentShortageCount(count);
                case WARNING_OVER_STOCK -> resp.setWarningOverstockCount(count);
                case WARNING_LOW_STOCK -> resp.setWarningShortageCount(count);
                default -> {
                }
            }
        });
        return resp;
    }

    /**
     * 查询产品预警条形统计图数据（差异最大的前 20 条）
     *
     * @param req 请求vo
     * @return 命中明细列表
     */
    public List<WmsInvWarningStatisticalDetailsVo> getWarningChart(WmsInvWarningStatisticalReq req) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        req.setOrgId(simpleUser.getOrgId());
        List<WmsInvWarningStatisticalDetailsVo> warningList = warningResultMapper.selectWarningBarChart(req);
        if (CollUtil.isEmpty(warningList)) {
            return Collections.emptyList();
        }
        return warningList;
    }

    /**
     * 分页查询库存预警列表（结果表数据库分页）
     *
     * @param req 请求vo
     * @return 分页结果
     */
    public Page<WmsInvWarningStatisticalDetailsVo> getWarningList(WmsInvWarningStatisticalReq req) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        req.setOrgId(simpleUser.getOrgId());
        Page<WmsInvWarningStatisticalDetailsVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<WmsInvWarningStatisticalDetailsVo> result = warningResultMapper.selectWarningList(page, req);
        // 回填预警级别描述
        result.getRecords().forEach(this::fillWarningLevelDesc);
        return result;
    }

    /**
     * 回填预警级别描述
     *
     * @param vo 命中明细
     */
    private void fillWarningLevelDesc(WmsInvWarningStatisticalDetailsVo vo) {
        if (vo.getWarningLevel() == null) {
            return;
        }
        WmsInvWarningLevelTypeEnum levelTypeEnum =
                WmsInvWarningLevelTypeEnum.getWarningLevelTypeByValue(vo.getWarningLevel());
        if (levelTypeEnum != null) {
            vo.setWarningLevelDesc(levelTypeEnum.getDesc());
        }
    }
}
