package com.huake.erp.ad.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.ad.dao.BizAdApplyMapper;
import com.huake.erp.ad.dao.BizAdChannelMapper;
import com.huake.erp.ad.dao.BizAdChannelShopMapper;
import com.huake.erp.ad.dao.BizAdMaterialMapper;
import com.huake.erp.ad.entity.BizAdApply;
import com.huake.erp.ad.entity.BizAdChannel;
import com.huake.erp.ad.entity.BizAdChannelShop;
import com.huake.erp.ad.entity.BizAdMaterial;
import com.huake.erp.ad.enums.AdApplyStatusEnum;
import com.huake.erp.ad.vo.req.AdApplyReqVo;
import com.huake.erp.ad.vo.req.AdApplySaveReqVo;
import com.huake.erp.ad.vo.resp.AdApplyDetailVo;
import com.huake.erp.ad.vo.resp.AdApplyPageVo;
import com.huake.erp.ad.vo.resp.AdChannelCardVo;
import com.huake.erp.ad.vo.resp.AdFunnelOptionVo;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentApplyBillVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.AdErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 广告申请Service
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Slf4j
@Service
public class BizAdApplyService extends ServiceImpl<BizAdApplyMapper, BizAdApply> {

    @Resource
    private BizAdApplyMapper adApplyMapper;

    @Resource
    private BizAdMaterialMapper materialMapper;

    @Resource
    private BizAdChannelMapper channelMapper;

    @Resource
    private BizAdChannelShopMapper channelShopMapper;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;

    /**
     * 分页查询广告申请列表
     */
    public BaseResult<Page<AdApplyPageVo>> listAdApply(AdApplyReqVo reqVo) {
        Page<AdApplyPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Long currentUserId = SecurityUtil.getSimpleUser().getUserId();
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        Page<AdApplyPageVo> result = adApplyMapper.listAdApply(page, reqVo, currentUserId, orgId);
        // 填充状态描述和渠道标签
        result.getRecords().forEach(vo -> {
            vo.setStatusDesc(AdApplyStatusEnum.getDescByCode(vo.getStatus()));
            // 流程状态描述
            PcsFlowStateEnum flowState = PcsFlowStateEnum.getByCode(vo.getFlowStatus());
            vo.setFlowStatusDesc(flowState != null ? flowState.getDesc() : "");
        });
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询广告申请详情（含素材）
     */
    public BaseResult<AdApplyDetailVo> getAdApplyDetail(Long applyId) {
        if (!JHLongUtil.isNotNullOrZero(applyId)) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_ID_NOT_NULL);
        }
        // 组织参与查询条件，其它组织的单号查不到即按不存在处理
        AdApplyDetailVo detail = adApplyMapper.getAdApplyDetail(applyId, SecurityUtil.getUser().getOrgId());
        if (detail == null) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_NOT_EXIST);
        }
        detail.setStatusDesc(AdApplyStatusEnum.getDescByCode(detail.getStatus()));
        PcsFlowStateEnum flowState = PcsFlowStateEnum.getByCode(detail.getFlowStatus());
        detail.setFlowStatusDesc(flowState != null ? flowState.getDesc() : "");
        // 查询素材列表
        List<BizAdMaterial> materials = materialMapper.selectList(
                new LambdaQueryWrapper<BizAdMaterial>()
                        .eq(BizAdMaterial::getApplyId, applyId)
                        .eq(BizAdMaterial::getDeleteFlag, 0)
                        .orderByAsc(BizAdMaterial::getSortOrder)
        );
        List<AdApplyDetailVo.MaterialItem> materialItems = materials.stream().map(m -> {
            AdApplyDetailVo.MaterialItem item = new AdApplyDetailVo.MaterialItem();
            BeanUtils.copyProperties(m, item);
            return item;
        }).collect(Collectors.toList());
        detail.setMaterials(materialItems);
        return BaseResult.ofSuccess(detail);
    }

    /**
     * 新增广告申请
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insertAdApply(AdApplySaveReqVo reqVo) {
        // 渠道归一化：投放渠道取自「客户来源」辅助资料，只有名称没有ID，channelId 允许为空
        resolveChannel(reqVo);

        BizAdApply entity = new BizAdApply();
        BeanUtils.copyProperties(reqVo, entity);
        entity.setChannelId(reqVo.getChannelId());
        entity.setChannelName(reqVo.getChannelName());
        // 先按草稿保存，提交审批时再流转状态并启动工作流
        entity.setStatus(AdApplyStatusEnum.DRAFT.getCode());
        entity.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        // 设置申请人信息
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        entity.setApplicantId(user.getUserId());
        entity.setApplicantName(user.getRealName());
        // 组织ID：必填字段，从当前登录用户上下文获取（MyBatis-Plus 不会自动填充该业务列）
        entity.setOrgId(user.getOrgId());
        // 部门名称：冗余存储，优先取请求传入的部门名称
        if (reqVo.getDeptName() != null) {
            entity.setDeptName(reqVo.getDeptName());
        }
        // 币种：未传时由数据库默认值（RMB）兜底
        if (reqVo.getCurrency() != null) {
            entity.setCurrency(reqVo.getCurrency());
        }
        // 申请编号走系统编码规则生成，须在 save 前完成：
        // marketing_ad_apply.apply_no 为 NOT NULL 且无默认值，若先 save 再回填会因缺省值报错。
        // apply_id 采用 ASSIGN_ID 策略（应用侧雪花ID），此处手动预置ID，generateApplyNo 依赖该ID做唯一校验。
        if (entity.getApplyId() == null) {
            entity.setApplyId(IdWorker.getId());
        }
        // 申请编号优先级：用户传且合法 > 编码规则自动生成。
        // 前端输入：去除两端空白后非空即视作用户自填；超 32 字符视为非法，校验失败由全局异常处理返回 500，
        // 此处先静态拦截返回业务错误（数据库列宽 VARCHAR(32)）。
        String userApplyNo = reqVo.getApplyNo() == null ? null : reqVo.getApplyNo().trim();
        if (StrUtil.isNotBlank(userApplyNo)) {
            if (userApplyNo.length() > 32) {
                return BaseResult.ofFail(AdErrorCode.AD_APPLY_NO_INVALID);
            }
            // 单据编号不允许中文（与现有编号规则一致，仅允许字母/数字/符号）
            if (containsChinese(userApplyNo)) {
                return BaseResult.ofFail(AdErrorCode.AD_APPLY_NO_INVALID);
            }
            // 租户+组织维度唯一性校验（参考表结构 uk_ten_org_apply_no）。
            SimpleUserInfo applyUser = SecurityUtil.getSimpleUser();
            Long dupCount = adApplyMapper.selectCount(new LambdaQueryWrapper<BizAdApply>()
                    .eq(BizAdApply::getTenantId, applyUser.getTenantId())
                    .eq(BizAdApply::getOrgId, applyUser.getOrgId())
                    .eq(BizAdApply::getApplyNo, userApplyNo));
            if (dupCount != null && dupCount > 0) {
                return BaseResult.ofFail(AdErrorCode.AD_APPLY_NO_REPEATED);
            }
            entity.setApplyNo(userApplyNo);
        } else {
            String applyNo = generateApplyNo(entity);
            entity.setApplyNo(applyNo);
        }
        save(entity);

        // 提交审批时校验资源明细费用金额（免费赠送不校验，其余费用类型金额必须大于0）
        BigDecimal submitRate = null;
        if (Boolean.TRUE.equals(reqVo.getSubmitForApproval())) {
            BaseResult<Object> amountCheck = validateDetailAmountOnSubmit(reqVo.getMaterials());
            if (amountCheck != null) {
                return amountCheck;
            }
            // 提交时按提交时汇率换算本位币：申请预算总额 + 费用明细（查不到汇率将抛异常阻止提交）
            submitRate = applyBaseCurrencyAmount(entity);
        }

        // 保存素材（提交审批时按提交时汇率换算费用明细本位币）
        saveMaterials(entity.getApplyId(), reqVo.getMaterials(), entity.getCurrency(), submitRate);

        // 提交审批：接入系统审批工作流
        if (Boolean.TRUE.equals(reqVo.getSubmitForApproval())) {
            submitApproval(entity);
        }

        log.info("新增广告申请成功");
        return BaseResult.ofSuccess(entity);
    }

    /**
     * 更新广告申请
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateAdApply(AdApplySaveReqVo reqVo) {
        if (!JHLongUtil.isNotNullOrZero(reqVo.getApplyId())) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_ID_NOT_NULL);
        }
        BizAdApply existing = getById(reqVo.getApplyId());
        // 组织隔离：禁止跨组织编辑广告申请
        if (existing == null || !Objects.equals(existing.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_NOT_EXIST);
        }
        // 草稿/未提交/已驳回/审批通过状态可编辑；审批中（流程已发起）必须先撤回
        // 需求（2026-09）：审批通过即出现在广告台账中并支持用户编辑，
        // 不再校验「关联的付款申请单是否已完成」，故放开审批通过态的编辑限制
        Integer curStatus = existing.getStatus();
        if (PcsFlowStateEnum.PENDING.getCode().equals(existing.getFlowStatus())) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_IN_APPROVAL_CANNOT_EDIT);
        }
        if (!AdApplyStatusEnum.DRAFT.getCode().equals(curStatus)
                && !AdApplyStatusEnum.PENDING.getCode().equals(curStatus)
                && !AdApplyStatusEnum.REJECTED.getCode().equals(curStatus)
                && !AdApplyStatusEnum.APPROVED.getCode().equals(curStatus)) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_STATUS_CANNOT_EDIT);
        }
        // 渠道归一化：与新增保持一致，channelName 为准、channelId 可空
        resolveChannel(reqVo);

        // 在已加载的持久化对象上叠加可编辑字段，保留 DB 中未随请求传递的 NOT NULL 列
        // （applicant_id / status / apply_no / org_id / tenant_id 等），避免 copyProperties 到空对象后
        // updateById 把这些列置空触发非空约束导致 500
        String originCurrency = existing.getCurrency();
        Long originInstanceId = existing.getInstanceId();
        String originApplyNo = existing.getApplyNo();
        BeanUtils.copyProperties(reqVo, existing);
        existing.setChannelId(reqVo.getChannelId());
        existing.setChannelName(reqVo.getChannelName());
        // apply_no：单据创建后通常不允许修改；编辑请求即便带了 applyNo 字段也保留原值，
        // 避免前端把字段清空后 BeanUtils 把 existing.applyNo 覆盖成 null/空字符串触发 NOT NULL 约束。
        existing.setApplyNo(originApplyNo);
        // currency 在 reqVo 中可空，未传时保留原值（避免覆盖为 null）
        if (reqVo.getCurrency() != null) {
            existing.setCurrency(reqVo.getCurrency());
        } else {
            existing.setCurrency(originCurrency);
        }
        // instanceId 在 reqVo 中可空，未传时保留原值
        if (reqVo.getInstanceId() == null) {
            existing.setInstanceId(originInstanceId);
        }
        updateById(existing);

        // 提交审批时校验资源明细费用金额（免费赠送不校验，其余费用类型金额必须大于0）
        BigDecimal submitRate = null;
        if (Boolean.TRUE.equals(reqVo.getSubmitForApproval())) {
            BaseResult<Object> amountCheck = validateDetailAmountOnSubmit(reqVo.getMaterials());
            if (amountCheck != null) {
                return amountCheck;
            }
            // 提交时按提交时汇率换算本位币：申请预算总额 + 费用明细（查不到汇率将抛异常阻止提交）
            submitRate = applyBaseCurrencyAmount(existing);
        }

        // 更新素材：先删除旧素材再重新保存（提交审批时按提交时汇率换算费用明细本位币）
        materialMapper.delete(
                new LambdaQueryWrapper<BizAdMaterial>()
                        .eq(BizAdMaterial::getApplyId, reqVo.getApplyId())
        );
        saveMaterials(reqVo.getApplyId(), reqVo.getMaterials(), existing.getCurrency(), submitRate);

        // 提交审批：接入系统审批工作流
        if (Boolean.TRUE.equals(reqVo.getSubmitForApproval())) {
            submitApproval(existing);
        }

        log.info("更新广告申请成功，编号：{}", existing.getApplyNo());
        return BaseResult.ofSuccess(existing);
    }

    /**
     * 撤回审批（取消提交）：仅审批中的单据可撤回，撤回后状态复位为草稿
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelSubmit(Long applyId) {
        if (!JHLongUtil.isNotNullOrZero(applyId)) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_ID_NOT_NULL);
        }
        BizAdApply existing = getById(applyId);
        // 组织隔离：禁止跨组织撤回广告申请
        if (existing == null || !Objects.equals(existing.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_NOT_EXIST);
        }
        if (!PcsFlowStateEnum.PENDING.getCode().equals(existing.getFlowStatus())) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_ONLY_PENDING_CAN_CANCEL);
        }
        existing.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        existing.setStatus(AdApplyStatusEnum.DRAFT.getCode());
        updateById(existing);
        log.info("撤回广告申请审批，编号：{}", existing.getApplyNo());
        // 取消工作流实例
        return processOperation.cancel(applyId);
    }

    /**
     * 审批通过回调（工作流触发）
     */
    public PcsBizEventResult approved(Long applyId) {
        BizAdApply apply = getById(applyId);
        apply.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        apply.setStatus(AdApplyStatusEnum.APPROVED.getCode());
        updateById(apply);
        log.info("广告申请审批通过，编号：{}", apply.getApplyNo());
        return PcsBizEventResult.success();
    }

    /**
     * 审批驳回回调（工作流触发）
     */
    public PcsBizEventResult rejected(Long applyId) {
        BizAdApply apply = getById(applyId);
        apply.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        apply.setStatus(AdApplyStatusEnum.REJECTED.getCode());
        updateById(apply);
        log.info("广告申请审批驳回，编号：{}", apply.getApplyNo());
        return PcsBizEventResult.success();
    }

    /**
     * 生成付款申请单（对接 FMS 付款申请单模块）
     * <p>仅对“审批通过”且“尚未生成付款申请单”的申请单生成 FMS 付款申请单。
     * 是否已生成通过实时查询关联关系（fms_apply_bill_relation_order）判断，不依赖主表存储列。</p>
     *
     * @param applyIds 广告申请ID集合
     * @return 处理结果（成功条数 / 跳过原因）
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> generatePaymentApply(List<Long> applyIds) {
        if (CollUtil.isEmpty(applyIds)) {
            return BaseResult.ofFail(AdErrorCode.AD_PAYMENT_SELECT_RECORD);
        }
        // 仅允许选择一条广告申请生成付款申请单（跳转新增页预填）
        if (applyIds.size() > 1) {
            return BaseResult.ofFail(AdErrorCode.AD_PAYMENT_ONLY_ONE_RECORD);
        }
        // 组织隔离：仅允许对当前登录组织的申请生成付款申请单
        List<BizAdApply> applies = baseMapper.selectList(new LambdaQueryWrapper<BizAdApply>()
                .in(BizAdApply::getApplyId, applyIds)
                .eq(BizAdApply::getOrgId, SecurityUtil.getSimpleUser().getOrgId()));
        if (CollUtil.isEmpty(applies)) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_NOT_EXIST);
        }
        List<FmsGeneratePaymentApplyBillVo> voList = new ArrayList<>();
        Map<Long, Long> applyToBillId = new HashMap<>();
        List<String> skipped = new ArrayList<>();
        for (BizAdApply apply : applies) {
            // 仅审批通过的申请单可生成付款申请单
            if (!AdApplyStatusEnum.APPROVED.getCode().equals(apply.getStatus())) {
                skipped.add(apply.getApplyNo() + "(非审批通过)");
                continue;
            }
            // 已生成付款申请单的申请单跳过（实时判断关联付款申请单是否存在，避免单据删除/撤回后仍被拦截）
            if (baseMapper.countPaymentApplyRelation(apply.getApplyId()) > 0) {
                skipped.add(apply.getApplyNo() + "(已生成付款申请单)");
                continue;
            }
            // 付款金额：取广告申请预算总额的本位币金额（历史数据本位币为 NULL/0 时回退原币）
            boolean useBaseAmount = apply.getBaseCurrencyAmount() != null
                    && apply.getBaseCurrencyAmount().compareTo(BigDecimal.ZERO) > 0;
            BigDecimal amount = useBaseAmount ? apply.getBaseCurrencyAmount() : apply.getTotalBudget();
            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                skipped.add(apply.getApplyNo() + "(付款金额为0)");
                continue;
            }
            // 币别随金额口径：本位币金额取组织本位币（GGXM-2285，随本位币切换），
            // 原币回退取申请单币别，申请单币别缺失时按组织本位币兜底
            String currencyEn = useBaseAmount || StrUtil.isBlank(apply.getCurrency())
                    ? OrgBaseCurrencyContext.currentBaseCurrency() : apply.getCurrency();
            MBaseData currencyData = orgBaseCurrencyService.findCurrencyData(currencyEn);
            Long billId = IdWorker.getId();
            FmsGeneratePaymentApplyBillVo vo = new FmsGeneratePaymentApplyBillVo();
            vo.setBillId(billId);
            vo.setSourceBillType(BizSourceBillTypeEnum.AD_APPLY.getValue());
            vo.setCurrencyId(currencyData == null ? null : currencyData.getBaseDataId());
            vo.setCurrencyName(currencyEn);
            vo.setTotalAmount(amount);
            // 关联订单（一条广告申请关联一条付款申请单）
            FmsApplyBillRelationOrder rb = new FmsApplyBillRelationOrder();
            rb.setId(IdWorker.getId());
            rb.setBillId(billId);
            rb.setBillType(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue());
            rb.setRelationId(apply.getApplyId());
            rb.setRelationCode(apply.getApplyNo());
            rb.setRelationBillType(BizSourceBillTypeEnum.AD_APPLY.getValue());
            rb.setRelationBy(apply.getApplicantName());
            rb.setRelationById(apply.getApplicantId());
            rb.setRelationAmount(amount);
            rb.setApplyAmount(amount);
            rb.setOrgId(apply.getOrgId());
            rb.setTenantId(apply.getTenantId());
            vo.setRelationBillList(CollUtil.toList(rb));
            voList.add(vo);
            applyToBillId.put(apply.getApplyId(), billId);
        }
        if (CollUtil.isEmpty(voList)) {
            // 占位参数 {0} 输出被跳过的单据及原因
            return BaseResult.ofFailWithArgs(AdErrorCode.AD_PAYMENT_NO_VALID_RECORD, String.join("，", skipped));
        }
        // 不在此处创建付款申请单，返回预填数据由前端跳转付款申请新增页填充
        // 付款申请单完成后由 FMS 模块回写付款申请单号与付款金额到广告申请单
        return BaseResult.ofSuccess(voList.get(0));
    }

    /**
     * 提交审批：更新单据状态并启动系统审批工作流
     */
    private void submitApproval(BizAdApply entity) {
        // 单据状态、流程状态置为审批中
        update(new LambdaUpdateWrapper<BizAdApply>()
                .set(BizAdApply::getStatus, AdApplyStatusEnum.PENDING.getCode())
                .set(BizAdApply::getFlowStatus, PcsFlowStateEnum.PENDING.getCode())
                .set(entity.getInstanceId() != null, BizAdApply::getInstanceId, entity.getInstanceId())
                .eq(BizAdApply::getApplyId, entity.getApplyId()));

        // 启动审批流程（若菜单未开启审批，框架默认 autoAgreeIfNoApprove=true 会自动回调 approved）
        processOperation.createProcess(buildPcsSubmitParam(entity))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(BizAdApply::getFlowStatus)
                .start();
    }

    /**
     * 构建工作流提交参数
     */
    private PcsSubmitParam buildPcsSubmitParam(BizAdApply entity) {
        PcsSubmitParam param = new PcsSubmitParam();
        // 前端流程选择组件回传的已部署流程模型ID
        param.setModelId(entity.getInstanceId());
        param.setFormId(entity.getApplyId());
        param.setFormCode(entity.getApplyNo());
        param.setPreparedBy(entity.getApplicantId());
        param.setPreparedName(entity.getApplicantName());
        param.setDeptId(entity.getDeptId());
        param.setDeptName(entity.getDeptName());
        param.setBillDate(entity.getApplyDate());
        param.setBillType(BizSourceBillTypeEnum.AD_APPLY.getValue());
        param.setBizFormData(entity);
        return param;
    }

    /**
     * 删除广告申请（逻辑删除，仅草稿/驳回状态可删）
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteAdApply(Long applyId) {
        if (!JHLongUtil.isNotNullOrZero(applyId)) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_ID_NOT_NULL);
        }
        BizAdApply existing = getById(applyId);
        // 组织隔离：禁止跨组织删除广告申请
        if (existing == null || !Objects.equals(existing.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_NOT_EXIST);
        }
        // 仅草稿、已驳回可删；审批中/已通过/执行中/已完成的单据需先撤回或作废
        if (!AdApplyStatusEnum.DRAFT.getCode().equals(existing.getStatus())
                && !AdApplyStatusEnum.REJECTED.getCode().equals(existing.getStatus())) {
            return BaseResult.ofFail(AdErrorCode.AD_APPLY_STATUS_CANNOT_DELETE);
        }
        // 逻辑删除主表：deleteFlag 带 @TableLogic，updateById 会忽略该字段，必须走 removeById
        removeById(applyId);
        // 级联逻辑删除资源明细
        materialMapper.delete(
                new LambdaQueryWrapper<BizAdMaterial>()
                        .eq(BizAdMaterial::getApplyId, applyId)
        );
        log.info("删除广告申请成功，编号：{}", existing.getApplyNo());
        return BaseResult.ofSuccess();
    }

    /**
     * 查询渠道×店铺概览卡片数据（台账页面顶部）
     * 粒度：一个渠道 + 一个店铺/服务商 = 一张卡片（原型 PRD 4.2.1）
     * <p>含数据权限过滤：按角色配置的数据权限过滤（申请人维度），审批人参与的单据仍可见。</p>
     */
    public BaseResult<List<AdChannelCardVo>> listChannelCards() {
        // 查询所有已审批通过/执行中的广告申请（有实际投放数据的），按角色数据权限过滤
        //    @DataScope 切面从 reqVo.params 注入 dataScope（申请人维度），审批人参与的单据仍可见
        //    组织隔离：只统计当前登录组织的申请
        AdApplyReqVo reqVo = new AdApplyReqVo();
        Long currentUserId = SecurityUtil.getSimpleUser().getUserId();
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        List<BizAdApply> applies = adApplyMapper.listAppliesForCards(reqVo, currentUserId, orgId);
        return buildChannelCards(applies, orgId);
    }

    /**
     * 查询渠道×店铺概览卡片数据（无数据权限过滤）。
     * <p>用于消费台账渠道卡片：数据源与 {@link #listChannelCards()} 一致（均来自 marketing_ad_apply
     * 已审批通过/执行中/已完成的广告申请，status IN (2,4,5)），但不按角色数据权限过滤，
     * 确保卡片数量与广告台账一致。租户隔离仍由 TenantLineInnerInterceptor 自动生效。</p>
     * <p>实现说明：使用 LambdaQueryWrapper 直接查询，避免依赖 XML 映射文件
     * （MyBatis XML 不支持热加载，dev 环境修改 XML 需重启）。</p>
     */
    public BaseResult<List<AdChannelCardVo>> listChannelCardsNoDataScope() {
        // status IN (2,4,5) 对应：审核通过/执行中/已完成，与 listAppliesForCards XML 口径一致
        // 需求（2026-09）：广告申请审批通过后即出现在台账/卡片中，
        // 已去除「仅保留关联了已完成付款申请单」的 EXISTS 校验（不再依赖付款申请单完成状态）
        // 组织隔离：与广告台账渠道卡片同口径，仅统计当前登录组织的申请
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        List<BizAdApply> applies = adApplyMapper.selectList(
                new LambdaQueryWrapper<BizAdApply>()
                        .eq(BizAdApply::getDeleteFlag, 0)
                        .eq(BizAdApply::getOrgId, orgId)
                        .in(BizAdApply::getStatus,
                                AdApplyStatusEnum.APPROVED.getCode(),
                                AdApplyStatusEnum.EXECUTING.getCode(),
                                AdApplyStatusEnum.COMPLETED.getCode())
                        .orderByAsc(BizAdApply::getChannelName));
        return buildChannelCards(applies, orgId);
    }

    /**
     * 渠道卡片构建核心逻辑（共享）：按 (channelName, shopAccountId) 分组，批量查询关联数据，构建卡片列表。
     *
     * @param applies 广告申请单列表（已由调用方决定是否做数据权限过滤，组织隔离由调用方保证）
     * @param orgId   当前登录组织ID（用于匹配本组织的店铺配置）
     */
    private BaseResult<List<AdChannelCardVo>> buildChannelCards(List<BizAdApply> applies, Long orgId) {
        if (CollUtil.isEmpty(applies)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }

        // 1. 按 (channelName, shopAccountId) 分组 —— 一个渠道+一个店铺=一张卡片
        //    渠道现取自客户来源辅助资料，以 channelName 为主关联字段（channel_id 可能为空，不能作为分组键）
        //    注意：不按 serviceProvider 分组，否则同一渠道同一店铺因服务商不同会拆成多张卡片
        //    分组键归一化（去首尾空格 / 全角空格转半角 / 连续空白合并 / 转小写），
        //    避免 “Facebook”/“facebook”/“Facebook ”（首尾空格）被误拆成多张卡片。
        //    卡片回传的过滤值仍用组内首条【原始】值（与列表 LOWER(TRIM()) 过滤口径一致，可命中全部变体）。
        Map<String, List<BizAdApply>> groupMap = new java.util.LinkedHashMap<>();
        for (BizAdApply apply : applies) {
            String cnKey = StrUtil.isNotBlank(apply.getChannelName())
                    ? normalizeCardKey(apply.getChannelName()) : "null";
            String saKey = apply.getShopAccountId() != null
                    ? normalizeCardKey(apply.getShopAccountId()) : "null";
            String key = cnKey + "_" + saKey;
            groupMap.computeIfAbsent(key, k -> new ArrayList<>()).add(apply);
        }

        // 3. 批量查询渠道信息 & 店铺配置（减少 N+1）
        List<Long> channelIds = applies.stream()
                .map(BizAdApply::getChannelId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, BizAdChannel> channelMap = CollUtil.isEmpty(channelIds) ? Collections.emptyMap()
                : channelMapper.selectList(
                new LambdaQueryWrapper<BizAdChannel>().in(BizAdChannel::getChannelId, channelIds)
        ).stream().collect(Collectors.toMap(BizAdChannel::getChannelId, c -> c, (a, b) -> a));

        // shop_account_id 在库中为 VARCHAR，存的是 marketing_ad_channel_shop.shop_id（店铺编号）；
        // 店铺编号支持字符串/前导0（如 00123），不再做数字过滤，直接按字符串匹配
        List<String> shopAccountIds = applies.stream()
                .map(BizAdApply::getShopAccountId)
                .filter(StrUtil::isNotBlank)
                .distinct().collect(Collectors.toList());
        // 店铺配置必须按 (channel_name, shop_id) 联合匹配：
        // shop_id 在不同渠道下可能重复（如 Google 和中国制造都可能有 shop_id=12321321），
        // 只按 shop_id 查 shop_name 会取错渠道名称，导致卡片显示与实际数据对不上。
        List<String> channelNames = applies.stream()
                .map(BizAdApply::getChannelName)
                .filter(StrUtil::isNotBlank)
                .distinct().collect(Collectors.toList());
        Map<String, String> shopNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(shopAccountIds) && CollUtil.isNotEmpty(channelNames)) {
            List<BizAdChannelShop> shops = channelShopMapper.selectList(
                    new LambdaQueryWrapper<BizAdChannelShop>()
                            .in(BizAdChannelShop::getShopId, shopAccountIds)
                            .in(BizAdChannelShop::getChannelName, channelNames)
                            .eq(BizAdChannelShop::getStatus, 1)
                            // 组织隔离：店铺配置按组织维护，仅取当前组织的配置
                            .eq(BizAdChannelShop::getOrgId, orgId)
            );
            shopNameMap = shops.stream()
                    .collect(Collectors.toMap(
                            s -> s.getChannelName() + "_" + s.getShopId(),
                            BizAdChannelShop::getShopName, (a, b) -> a));
        }

        // 4. 批量查询各申请单的素材数（避免循环内 N+1 查询）
        List<Long> applyIds = applies.stream()
                .map(BizAdApply::getApplyId).filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, Long> materialCountMap = new HashMap<>();
        if (CollUtil.isNotEmpty(applyIds)) {
            List<BizAdMaterial> materials = materialMapper.selectList(
                    new LambdaQueryWrapper<BizAdMaterial>()
                            .in(BizAdMaterial::getApplyId, applyIds)
                            .eq(BizAdMaterial::getDeleteFlag, 0)
                            .select(BizAdMaterial::getMaterialId, BizAdMaterial::getApplyId)
            );
            materialCountMap = materials.stream()
                    .collect(Collectors.groupingBy(BizAdMaterial::getApplyId, Collectors.counting()));
        }

        // 5. 构建卡片列表
        List<AdChannelCardVo> cards = new ArrayList<>();
        for (Map.Entry<String, List<BizAdApply>> entry : groupMap.entrySet()) {
            List<BizAdApply> group = entry.getValue();
            BizAdApply first = group.get(0);
            BizAdChannel ch = first.getChannelId() != null ? channelMap.get(first.getChannelId()) : null;

            AdChannelCardVo card = new AdChannelCardVo();
            card.setChannelId(first.getChannelId());
            card.setChannelName(first.getChannelName());
            card.setChannelCode(ch != null ? ch.getChannelCode() : "");
            card.setIcon(ch != null ? ch.getIcon() : "?");
            card.setPlatformType(ch != null ? ch.getPlatformType() : "");
            card.setShopAccountId(first.getShopAccountId());

            // 店铺名：优先按 (channel_name, shop_id) 从 marketing_ad_channel_shop 取
            String shopNameKey = first.getChannelName() + "_" + first.getShopAccountId();
            if (StrUtil.isNotBlank(first.getShopAccountId()) && shopNameMap.containsKey(shopNameKey)) {
                card.setShopName(shopNameMap.get(shopNameKey));
            } else {
                card.setShopName(first.getShopAccountId() != null ? first.getShopAccountId() : "-");
            }

            // 服务商：取组内第一个非空值（同一渠道同一店铺可能有不同服务商，合并后只显示一个）
            String serviceProvider = group.stream()
                    .map(BizAdApply::getServiceProvider)
                    .filter(StrUtil::isNotBlank)
                    .findFirst()
                    .orElse("-");
            card.setServiceProvider(serviceProvider);

            // 资源数量 = 该组所有申请单的素材明细总数（批量查询，避免 N+1）
            int resourceCount = 0;
            BigDecimal contractAmount = BigDecimal.ZERO;
            for (BizAdApply apply : group) {
                Long cnt = materialCountMap.get(apply.getApplyId());
                resourceCount += cnt != null ? cnt.intValue() : 0;
                // 合同金额按本位币统计（历史数据本位币为 NULL/0 时回退原币，避免金额变 0）
                if (apply.getBaseCurrencyAmount() != null
                        && apply.getBaseCurrencyAmount().compareTo(BigDecimal.ZERO) > 0) {
                    contractAmount = contractAmount.add(apply.getBaseCurrencyAmount());
                } else if (apply.getTotalBudget() != null) {
                    contractAmount = contractAmount.add(apply.getTotalBudget());
                }
            }
            card.setResourceCount(resourceCount);
            card.setTotalAmount(contractAmount);

            cards.add(card);
        }

        return BaseResult.ofSuccess(cards);
    }

    /**
     * 卡片分组键归一化：去首尾空格、全角空格转半角、连续空白合并、转小写。
     * 用于把 “Facebook”/“facebook”/“Facebook ” 等同一渠道的不同写法合并为一张卡片。
     */
    private static String normalizeCardKey(String s) {
        if (s == null) {
            return "null";
        }
        return s.trim()
                .replace('\u3000', ' ')
                .replaceAll("\\s+", " ")
                .toLowerCase();
    }

    /**
     * 生成申请编号（走系统编码规则，与内销订单一致：SysRuleBillCodeEnum.AD_APPLY）
     * 规则模板见 ad_apply_approval_init.sql（m_code_rule_bill / m_code_rule_segment，预置模板对所有组织生效）
     */
    private String generateApplyNo(BizAdApply entity) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.AD_APPLY,
                BizSourceBillTypeEnum.AD_APPLY,
                entity.getApplyId(),
                null,
                user.getOrgId(),
                user.getTenantId());
        return codeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 判断字符串是否包含中文字符
     *
     * @param s 待检查字符串
     * @return true-包含中文
     */
    private boolean containsChinese(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (Character.UnicodeScript.of(s.charAt(i)) == Character.UnicodeScript.HAN) {
                return true;
            }
        }
        return false;
    }

    /**
     * 动态漏斗：查询去重的字段值（申请人/部门/服务商）
     */
    public BaseResult<List<AdFunnelOptionVo>> listFunnelOptions(String fieldType, String keyword) {
        // 构造 reqVo 以承载数据权限（@DataScope 切面从 PermissionParamVo.params 注入 dataScope）
        AdApplyReqVo reqVo = new AdApplyReqVo();
        reqVo.setKeyword(keyword);
        reqVo.getParams().put("fieldType", fieldType);
        Long currentUserId = SecurityUtil.getSimpleUser().getUserId();
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        return BaseResult.ofSuccess(adApplyMapper.listFunnelOptions(reqVo, currentUserId, orgId));
    }

    /**
     * 渠道字段归一化。
     * <p>
     * 页面「投放渠道」下拉取自客户来源辅助资料（sourceName），只有名称没有渠道ID，
     * 因此 marketing_ad_apply.channel_name 必须以请求传入的 channelName 为准落库：
     * <ul>
     *   <li>传了 channelId（预置渠道 marketing_ad_channel）→ 名称以回查结果为准，保证冗余列一致；</li>
     *   <li>只有名称 → 尝试按名称反查预置渠道补全 channelId（供列表 icon 关联），查不到则置空。</li>
     * </ul>
     */
    private void resolveChannel(AdApplySaveReqVo reqVo) {
        if (JHLongUtil.isNotNullOrZero(reqVo.getChannelId())) {
            String name = getChannelName(reqVo.getChannelId());
            if (StrUtil.isNotBlank(name)) {
                reqVo.setChannelName(name);
                return;
            }
        }
        if (StrUtil.isBlank(reqVo.getChannelName())) {
            reqVo.setChannelId(null);
            return;
        }
        BizAdChannel channel = channelMapper.selectOne(new LambdaQueryWrapper<BizAdChannel>()
                .eq(BizAdChannel::getChannelName, reqVo.getChannelName())
                .last("LIMIT 1"));
        reqVo.setChannelId(channel != null ? channel.getChannelId() : null);
    }

    /**
     * 获取渠道名称
     */
    private String getChannelName(Long channelId) {
        if (channelId == null) {
            return null;
        }
        BizAdChannel channel = channelMapper.selectById(channelId);
        return channel != null ? channel.getChannelName() : null;
    }

    /**
     * 校验资源明细费用金额（仅提交审批时校验，保存草稿跳过）：
     * 「免费赠送(free)」不校验金额，其余费用类型（一次性/预付）金额必须大于 0。
     *
     * @param items 资源明细列表
     * @return 校验失败时返回错误结果，通过时返回 null
     */
    private BaseResult<Object> validateDetailAmountOnSubmit(List<AdApplySaveReqVo.AdMaterialSaveItem> items) {
        if (items == null || items.isEmpty()) {
            return null;
        }
        for (int i = 0; i < items.size(); i++) {
            AdApplySaveReqVo.AdMaterialSaveItem item = items.get(i);
            // 免费赠送不校验金额
            if ("free".equals(item.getCostType())) {
                continue;
            }
            // 其余费用类型金额必须大于 0
            if (item.getCostAmount() == null || item.getCostAmount().compareTo(BigDecimal.ZERO) <= 0) {
                return BaseResult.ofFailWithArgs(AdErrorCode.AD_APPLY_DETAIL_AMOUNT_INVALID, String.valueOf(i + 1));
            }
        }
        return null;
    }

    /**
     * 提交审批时按提交时汇率换算申请单本位币金额并落库。
     * <p>
     * 换算规则：
     * - 提交时汇率 = {@code CurrencyRateConvertUtil#getCurrencyRate}（CNY 为 1，外币取实时汇率；查不到汇率抛异常阻止提交）；
     * - 申请预算总额（原币 totalBudget）→ base_currency_amount（本位币），并存储 exchange_rate（提交时汇率）。
     *
     * @param entity 广告申请（持久化对象，含币种与预算）
     * @return 提交时汇率（供费用明细换算使用）
     */
    private BigDecimal applyBaseCurrencyAmount(BizAdApply entity) {
        String currency = StrUtil.isNotBlank(entity.getCurrency()) ? entity.getCurrency() : "CNY";
        // 提交时汇率：原币与本位币相同为1，跨币取实时交叉率；不支持币种/无汇率时抛异常，阻止提交
        BigDecimal rate = CurrencyRateConvertUtil.getCurrencyRate(currency);
        entity.setExchangeRate(rate);
        // 申请预算总额本位币（原币为 null 时按 0 处理）
        entity.setBaseCurrencyAmount(entity.getTotalBudget() != null
                ? CurrencyRateConvertUtil.newRuleConvertByFixedRate(currency, entity.getTotalBudget(), rate)
                : BigDecimal.ZERO);
        updateById(entity);
        log.info("广告申请提交时按汇率{}换算本位币，申请编号：{}，币种：{}，原币：{}，本位币：{}",
                rate, entity.getApplyNo(), currency, entity.getTotalBudget(), entity.getBaseCurrencyAmount());
        return rate;
    }

    private void saveMaterials(Long applyId, List<AdApplySaveReqVo.AdMaterialSaveItem> items,
                               String currency, BigDecimal rate) {
        if (items == null || items.isEmpty()) {
            return;
        }
        // 组织ID：必填字段，从当前登录用户上下文获取（MyBatis-Plus 不会自动填充该业务列）
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        for (int i = 0; i < items.size(); i++) {
            AdApplySaveReqVo.AdMaterialSaveItem item = items.get(i);
            // 资源类型为空视为无效空行，跳过不保存（前端已过滤空行，此处后端防御，
            // 避免空行被兜底存成 text，保持资源类型为空）
            if (item.getMaterialType() == null || item.getMaterialType().isEmpty()) {
                continue;
            }
            BizAdMaterial material = new BizAdMaterial();
            material.setApplyId(applyId);
            material.setMaterialType(item.getMaterialType());
            material.setMaterialName(item.getMaterialName());
            material.setMaterialUrl(item.getMaterialUrl());
            material.setMaterialSize(item.getMaterialSize());
            // 资源明细扩展字段（费用类型/金额/计划起止日期/备注）；币别已上移至申请基本信息，资源明细不再存币种
            material.setCostType(item.getCostType());
            material.setCostAmount(item.getCostAmount());
            // 提交审批时按提交时汇率换算费用明细本位币金额（免费赠送/无金额 → 0）；草稿保存(rate 为 null)不换算
            material.setCurrency(StrUtil.isNotBlank(currency) ? currency : "CNY");
            if (rate != null) {
                if ("free".equals(item.getCostType()) || item.getCostAmount() == null) {
                    material.setBaseCurrencyAmount(BigDecimal.ZERO);
                } else {
                    material.setBaseCurrencyAmount(
                            CurrencyRateConvertUtil.newRuleConvertByFixedRate(currency, item.getCostAmount(), rate));
                }
            }
            material.setPlanStartDate(item.getPlanStartDate());
            material.setPlanEndDate(item.getPlanEndDate());
            material.setRemark(item.getRemark());
            // 投放终端：pc-电脑端，mobile-移动端，pc_mobile-电脑+移动
            material.setTerminal(item.getTerminal());
            material.setSortOrder(item.getSortOrder() != null ? item.getSortOrder() : i + 1);
            material.setStatus(1);
            material.setOrgId(orgId);
            materialMapper.insert(material);
        }
    }
}
