package com.huake.erp.ad.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.ad.dao.BizAdLedgerMapper;
import com.huake.erp.ad.dao.BizAdMaterialMapper;
import com.huake.erp.ad.entity.BizAdLedger;
import com.huake.erp.ad.entity.BizAdMaterial;
import com.huake.erp.ad.enums.AdResourceStatusEnum;
import com.huake.erp.ad.vo.req.AdLedgerReqVo;
import com.huake.erp.ad.vo.req.AdLedgerUpdateReqVo;
import com.huake.erp.ad.vo.resp.AdBrandCardVo;
import com.huake.erp.ad.vo.resp.AdFunnelOptionVo;
import com.huake.erp.ad.vo.resp.AdLedgerPageVo;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.AdErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 广告台账Service（PRD 4.2）
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Slf4j
@Service
public class BizAdLedgerService extends ServiceImpl<BizAdLedgerMapper, BizAdLedger> {

    @Resource
    private BizAdLedgerMapper ledgerMapper;

    @Resource
    private BizAdMaterialMapper materialMapper;

    /**
     * 分页查询广告台账执行列表（PRD 4.2.2）
     * <p>组织隔离：仅查询当前登录组织的数据。</p>
     */
    public BaseResult<Page<AdLedgerPageVo>> listAdLedger(AdLedgerReqVo reqVo) {
        Page<AdLedgerPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Long currentUserId = SecurityUtil.getSimpleUser().getUserId();
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        Page<AdLedgerPageVo> result = ledgerMapper.listAdLedger(page, reqVo, currentUserId, orgId);
        // 填充资源状态描述
        result.getRecords().forEach(vo ->
                vo.setResourceStatusDesc(AdResourceStatusEnum.getDescByCode(vo.getResourceStatus()))
        );
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询品牌卡片数据（PRD 4.2.3：品牌名称、资源数量、合同金额）
     * <p>组织隔离：与台账列表同口径，仅统计当前登录组织的数据。</p>
     */
    public BaseResult<List<AdBrandCardVo>> listBrandCards(AdLedgerReqVo reqVo) {
        Long currentUserId = SecurityUtil.getSimpleUser().getUserId();
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        return BaseResult.ofSuccess(ledgerMapper.listBrandCards(reqVo, currentUserId, orgId));
    }

    /**
     * 动态漏斗：查询去重的字段值（品牌/渠道/申请人）。
     * <p>复用列表同源筛选条件（listLedgerCondition + 物料关联），
     * 使漏斗选项只展示列表实际查询出的数据，而非全库所有值。
     * <p>组织隔离：与列表同口径，仅统计当前登录组织的数据。</p>
     * <p>数据权限：按角色配置过滤（申请人维度），审批人参与的单据仍可见（由 Mapper @DataScope 注入）。</p>
     */
    public BaseResult<List<AdFunnelOptionVo>> listFunnelOptions(AdLedgerReqVo reqVo) {
        Long currentUserId = SecurityUtil.getSimpleUser().getUserId();
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        return BaseResult.ofSuccess(ledgerMapper.listFunnelOptions(reqVo, currentUserId, orgId));
    }

    /**
     * 编辑台账行（实际开始/结束日期、备注）并联动资源状态（PRD 资源状态联动规则）
     * <p>
     * 联动规则：
     * - 填写实际开始日期：未开始 → 执行中（实际月均摊 = 计划月均摊）
     * - 填写实际结束日期：执行中 → 已完成（计算实际执行月数，重算实际月均摊）
     * </p>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateLedgerRow(AdLedgerUpdateReqVo reqVo) {
        if (!JHLongUtil.isNotNullOrZero(reqVo.getMaterialId())) {
            return BaseResult.ofFail(AdErrorCode.AD_MATERIAL_ID_NOT_NULL);
        }
        BizAdMaterial material = materialMapper.selectById(reqVo.getMaterialId());
        // 组织隔离：禁止跨组织编辑台账行（materialId 由前端传入，必须校验归属组织）
        if (material == null || !Objects.equals(material.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())) {
            return BaseResult.ofFail(AdErrorCode.AD_LEDGER_NOT_EXIST);
        }

        // 资源状态联动：完全根据实际开始/结束日期判定，规则见 PRD 资源状态联动规则
        // 1) 有实际开始 + 实际结束 → 已完成
        // 2) 只有实际开始 → 执行中
        // 3) 只有实际结束 / 都为空 → 未开始
        Integer resourceStatus;
        if (reqVo.getActualStartDate() != null && reqVo.getActualEndDate() != null) {
            resourceStatus = AdResourceStatusEnum.COMPLETED.getCode();
        } else if (reqVo.getActualStartDate() != null) {
            resourceStatus = AdResourceStatusEnum.EXECUTING.getCode();
        } else {
            resourceStatus = AdResourceStatusEnum.NOT_STARTED.getCode();
        }

        materialMapper.update(null,
                new LambdaUpdateWrapper<BizAdMaterial>()
                        .eq(BizAdMaterial::getMaterialId, reqVo.getMaterialId())
                        .set(BizAdMaterial::getActualStartDate, reqVo.getActualStartDate())
                        .set(BizAdMaterial::getActualEndDate, reqVo.getActualEndDate())
                        .set(BizAdMaterial::getResourceStatus, resourceStatus)
                        .set(reqVo.getRemark() != null, BizAdMaterial::getRemark, reqVo.getRemark())
        );
        log.info("更新广告台账行成功，materialId={}，资源状态={}", reqVo.getMaterialId(),
                AdResourceStatusEnum.getDescByCode(resourceStatus));
        return BaseResult.ofSuccess();
    }
}
