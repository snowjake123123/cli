package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.InvoiceResolveResult;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.ZXingUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsConfirmedInvoiceInfoMapper;
import com.huake.erp.fms.dao.FmsExpenseApplyMapper;
import com.huake.erp.fms.dao.FmsExpenseApplyTravelItemMapper;
import com.huake.erp.fms.dao.FmsInputInvoiceMapper;
import com.huake.erp.fms.dao.FmsInvoiceStubMapper;
import com.huake.erp.fms.dao.FmsOutputInvoiceInfoMapper;
import com.huake.erp.fms.dao.FmsOutputInvoiceMapper;
import com.huake.erp.fms.entity.FmsConfirmedInvoiceInfo;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelItem;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsInputInvoiceOld;
import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.entity.FmsInvoiceStubDetail;
import com.huake.erp.fms.entity.FmsInvoiceStubWriteOffDetail;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.entity.FmsOutputInvoiceInfo;
import com.huake.erp.fms.enums.FmsInvoiceKindEnum;
import com.huake.erp.fms.enums.FmsInvoiceRedReverseStatusEnum;
import com.huake.erp.fms.enums.FmsInvoiceSourceEnum;
import com.huake.erp.fms.enums.FmsSourceBizTypeEnum;
import com.huake.erp.fms.enums.FmsStubInvoiceFlowEnum;
import com.huake.erp.fms.enums.FmsWriteOffStatusEnum;
import com.huake.erp.fms.vo.req.FmsInvoiceStubRedRushBaseVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubRedRushVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubReqVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubInputSelectQueryVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubSelectQueryVo;
import com.huake.erp.fms.vo.req.FmsInvoiceStubUpsertVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubDetailContentsVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubSimpleVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubPageVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubSelectRespVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubWriteOffSourceOrderVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceStubEditVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelationOrder;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubEditVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubFlatDTO;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubViewVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 发票存根主表(FmsInvoiceStub)表服务实现类
 *
 * @author kimi
 * @since 2026-06-11
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.INVOICE_STUB})
public class FmsInvoiceStubService extends ServiceImpl<FmsInvoiceStubMapper, FmsInvoiceStub>
        implements IFileObjService {

    @Resource
    private FmsInvoiceStubDetailService invoiceStubDetailService;

    @Resource
    private FmsInvoiceStubWriteOffDetailService invoiceStubWriteOffDetailService;
    @Resource
    private com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService filingMaterialTriggerService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private FmsExpenseApplyMapper expenseApplyMapper;
    @Resource
    private FmsExpenseApplyTravelItemMapper expenseApplyTravelItemMapper;
    @Resource
    private FmsInputInvoiceMapper inputInvoiceMapper;
    @Resource
    private FmsInputInvoiceRelationOrderService inputInvoiceRelationOrderService;
    @Resource
    private FmsOutputInvoiceMapper outputInvoiceMapper;
    @Resource
    private FmsOutputInvoiceInfoMapper outputInvoiceInfoMapper;
    @Resource
    private FmsConfirmedInvoiceInfoMapper confirmedInvoiceInfoMapper;
    // 建议提取为类常量，避免魔法值
    private static final BigDecimal WRITE_OFF_TOLERANCE = new BigDecimal("0.01");
    /**
     * 批量插入单批最大条数
     */
    private static final int BATCH_INSERT_SIZE = 10;

    private void setQueryParams(FmsInvoiceStubReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        if (Objects.nonNull(reqVo.getInvoiceDateStart())) {
            reqVo.setInvoiceDateStart(DateUtil.beginOfDay(reqVo.getInvoiceDateStart()));
        }
        if (Objects.nonNull(reqVo.getInvoiceDateEnd())) {
            reqVo.setInvoiceDateEnd(DateUtil.endOfDay(reqVo.getInvoiceDateEnd()));
        }
        if (Objects.nonNull(reqVo.getCreateDateStart())) {
            reqVo.setCreateDateStart(DateUtil.beginOfDay(reqVo.getCreateDateStart()));
        }
        if (Objects.nonNull(reqVo.getCreateDateEnd())) {
            reqVo.setCreateDateEnd(DateUtil.endOfDay(reqVo.getCreateDateEnd()));
        }
        reqVo.setSubordinatesUserIdList(sysUserQueryService.selectUserAsImmediateLeader(user.getUserId(), user.getOrgId()));
    }

    @Resource
    private SysOrganizationService sysOrganizationService;

    /**
     * 查询发票存根详情
     *
     * @param id 主键
     * @return 详情
     */
    public BaseResult<FmsInvoiceStubDetailVo> getDetail(Long id) {
        log.info("发票存根查询详情, id:{}", id);
        FmsInvoiceStub stub = baseMapper.getDetailById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(stub)
                || !Objects.equals(stub.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        FmsInvoiceStubDetailVo detailVo = new FmsInvoiceStubDetailVo();
        // 查询发票内容明细
        List<FmsInvoiceStubDetail> detailList = invoiceStubDetailService.listByStubId(id);
        if (CollUtil.isNotEmpty(detailList)) {
            // 计算发票内容明细的税额总和
            BigDecimal invoiceContentTaxAmountTotal = BigDecimal.ZERO;
            // 计算发票内容明细的不含税金额总和
            BigDecimal invoiceContentAmountWithoutTaxTotal = BigDecimal.ZERO;
            // 计算发票内容明细的金额总和
            for (FmsInvoiceStubDetail detail : detailList) {
                invoiceContentTaxAmountTotal = AmountUtil.add(invoiceContentTaxAmountTotal,
                        Objects.nonNull(detail.getTaxAmount()) ? detail.getTaxAmount() : BigDecimal.ZERO);
                invoiceContentAmountWithoutTaxTotal = AmountUtil.add(invoiceContentAmountWithoutTaxTotal,
                        Objects.nonNull(detail.getAmountWithoutTax()) ? detail.getAmountWithoutTax() : BigDecimal.ZERO);
            }
            stub.setInvoiceContentTaxAmountTotal(invoiceContentTaxAmountTotal);
            stub.setInvoiceContentAmountWithoutTaxTotal(invoiceContentAmountWithoutTaxTotal);
            stub.setInvoiceContentAmountTotal(AmountUtil.add(invoiceContentAmountWithoutTaxTotal, invoiceContentTaxAmountTotal));
            detailVo.setStubDetailList(detailList);
        }
        detailVo.setStub(stub);

        // 查询核销明细
        List<FmsInvoiceStubWriteOffDetail> writeOffDetailList = invoiceStubWriteOffDetailService.listByStubIdOnlyValid(id);
        detailVo.setWriteOffDetailList(writeOffDetailList);
        detailVo.setFileResp(fileRelatedSearchService.getFullFileByObjId(id));
        return BaseResult.ofSuccess(detailVo);
    }

    public BaseResult<List<FmsInvoiceStubDetailContentsVo>> getDetailContents(List<Long> idList) {
        List<FmsInvoiceStubDetail> fmsInvoiceStubDetails = invoiceStubDetailService.selectContentsByStubIds(idList);
        List<FmsInvoiceStubDetailContentsVo> contentsVo = fmsInvoiceStubDetails.stream().map(detail -> {
            FmsInvoiceStubDetailContentsVo vo = new FmsInvoiceStubDetailContentsVo();
            BeanUtils.copyProperties(detail, vo);
            return vo;
        }).collect(Collectors.toList());
        return BaseResult.ofSuccess(contentsVo);
    }


    /**
     * 新增发票存根
     *
     * @param upsertVo 新增参数
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(FmsInvoiceStubUpsertVo upsertVo) {
        log.info("发票存根新增, upsertVo:{}", upsertVo);
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsInvoiceStub stub = upsertVo.getStub();
        List<BizFileReq> fileReq = upsertVo.getFileReq();

        List<FmsInvoiceStubDetail> detailList = upsertVo.getStubDetailList();
        saveCheck(stub, user, fileReq, true);
        stub.setInvoiceStubId(IdWorker.getId());
        stub.setOrgId(user.getOrgId());
        stub.setTenantId(user.getTenantId());
        stub.setSourceBizType(FmsSourceBizTypeEnum.MANUAL.getType());
        // 初始化核销金额
        stub.setWrittenOffAmount(java.math.BigDecimal.ZERO);
        stub.setUnwrittenOffAmount(stub.getTotalAmount());
        stub.setWriteOffStatus(FmsWriteOffStatusEnum.NOT_WRITTEN_OFF.getStatus());

        baseMapper.insert(stub);
        // 保存发票存根文件关系
        sysFileService.updateFileRelated(upsertVo.getFileReq(), stub.getInvoiceStubId());
        // ── 备案库资料同步触发点 4：发票存根附件变更（存根→进项发票→采购订单→出口订单→电子报关单→备案库）
        filingMaterialTriggerService.syncOnSourceAttachmentChanged(
                com.huake.erp.model.base.enums.FileObjTypeEnum.INVOICE_STUB.getObjType(),
                List.of(stub.getInvoiceStubId()));
        // 保存发票内容明细
        if (CollUtil.isNotEmpty(detailList)) {
            detailList.forEach(detail -> {
                detail.setDetailId(IdWorker.getId());
                detail.setInvoiceStubId(stub.getInvoiceStubId());
                detail.setOrgId(user.getOrgId());
                detail.setTenantId(user.getTenantId());
            });
            invoiceStubDetailService.saveBatch(detailList);
        }
        return BaseResult.ofSuccess(stub.getInvoiceStubId());
    }

    private void saveCheck(FmsInvoiceStub stub, SecurityUserInfo user, List<BizFileReq> fileReq, boolean isCheckFile) {
        if (isCheckFile) {
            if (CollUtil.isEmpty(fileReq)) {
                throw new ServiceException(FmsErrorCode.E70986);
            }
            BizFileReq bizFileReq = fileReq.get(0);
            List<SysFileRelated> addFileList = bizFileReq.getAddFileList();
            if (CollUtil.isNotEmpty(addFileList)) {
                List<SysFile> sysFiles = sysFileService.selectFileByFileIds(
                        Collections.singletonList(addFileList.get(0).getFileId()));
                if (CollUtil.isEmpty(sysFiles)) {
                    throw new ServiceException(FmsErrorCode.E70985);
                }
                SysFile file = sysFiles.get(0);
                stub.setInvoiceFileMd5(file.getMd5Code());
                stub.setInvoiceFileName(file.getFileRealName());
                stub.setInvoiceFileSuffix(file.getFileExt());
            }
        }

        if (checkExistingInvoiceNumber(stub.getInvoiceNum(), stub.getInvoiceStubId(),
                user.getOrgId())) {
            throw new ServiceException(FmsErrorCode.E70964);
        }
        if (checkExistingInvoiceMD5(stub.getInvoiceFileMd5(), stub.getInvoiceStubId(),
                user.getOrgId())) {
            // 带出占用该原件的存根信息，便于用户定位（原提示仅「发票原件已存在」）
            FmsInvoiceStub occupiedStub = getOccupiedStubByMd5(stub.getInvoiceFileMd5(),
                    stub.getInvoiceStubId(), user.getOrgId());
            throw new ServiceException(FmsErrorCode.FMS_STUB_INVOICE_FILE_OCCUPIED,
                    Objects.nonNull(occupiedStub) ? buildOccupiedStubRef(occupiedStub) : "-");
        }
        BigDecimal totalAmount = Objects.nonNull(stub.getTotalAmount()) ? stub.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal writtenOffAmount = Objects.nonNull(stub.getWrittenOffAmount()) ? stub.getWrittenOffAmount() : BigDecimal.ZERO;
        BigDecimal redReversedAmount = Objects.nonNull(stub.getRedReversedAmount()) ? stub.getRedReversedAmount() : BigDecimal.ZERO;
        if (stub.getPositiveFlag()) {
            // 检查核销金额是否大于总金额
            if (NumberUtil.isGreater(writtenOffAmount, totalAmount)) {
                throw new ServiceException(FmsErrorCode.E70975);
            }
            // 检查红冲金额是否大于总金额
            if (NumberUtil.isGreater(redReversedAmount, totalAmount)) {
                throw new ServiceException(FmsErrorCode.E70972);
            }
        } else {
            if (CharSequenceUtil.isNotBlank(stub.getRelatedPositiveInvoiceNum())) {
                List<FmsInvoiceStub> list = list(new LambdaQueryWrapper<FmsInvoiceStub>()
                        .eq(FmsInvoiceStub::getInvoiceNum, stub.getRelatedPositiveInvoiceNum())
                        .eq(FmsInvoiceStub::getOrgId, user.getOrgId())
                        .last("limit 1"));
                if (CollUtil.isEmpty(list)) {
                    throw new ServiceException(FmsErrorCode.E70966);
                }
                FmsInvoiceStub fmsInvoiceStub = list.get(0);
                log.info("发票存根关联正票, relatedPositiveInvoiceNum:{}, relatedPositiveInvoiceId:{}",
                        stub.getRelatedPositiveInvoiceNum(), fmsInvoiceStub.getInvoiceStubId());
                if (!fmsInvoiceStub.getPositiveFlag()) {
                    throw new ServiceException(FmsErrorCode.E70973);
                }
                BigDecimal positiveAmount = Objects.nonNull(fmsInvoiceStub.getTotalAmount()) ? fmsInvoiceStub.getTotalAmount() : BigDecimal.ZERO;
                // 检查
                BigDecimal positiveRedReversedAmount = Objects.nonNull(fmsInvoiceStub.getRedReversedAmount())
                        ? fmsInvoiceStub.getRedReversedAmount() : BigDecimal.ZERO;
                // 检查正数票红冲金额是否等于正票金额
                if (NumberUtil.equals(positiveRedReversedAmount, positiveAmount)) {
                    throw new ServiceException(FmsErrorCode.E70974);
                }
                // 检查总红冲金额是否大于正票金额
                if (NumberUtil.isGreater(AmountUtil.add(positiveRedReversedAmount, totalAmount), positiveAmount)) {
                    throw new ServiceException(FmsErrorCode.E70976);
                }
                // 检查红冲金额是否大于正票未核销金额
                BigDecimal unwrittenOffAmount = Objects.nonNull(fmsInvoiceStub.getUnwrittenOffAmount())
                        ? fmsInvoiceStub.getUnwrittenOffAmount() : BigDecimal.ZERO;
                if (NumberUtil.isGreater(redReversedAmount, unwrittenOffAmount)) {
                    throw new ServiceException(FmsErrorCode.E70977);
                }
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> redRush(FmsInvoiceStubRedRushVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsInvoiceStubRedRushBaseVo stub = upsertVo.getStub();
        // 获取对应的正数发票
        FmsInvoiceStub existStub = baseMapper.getDetailById(stub.getRelatedPositiveInvoiceId());
        if (Objects.isNull(existStub)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        if (!existStub.getPositiveFlag()) {
            throw new ServiceException(FmsErrorCode.E70991);
        }
        // 发票存根被核销，则不能红冲
        if (NumberUtil.isGreater(existStub.getWrittenOffAmount(), BigDecimal.ZERO)) {
            throw new ServiceException(FmsErrorCode.E70990);
        }

        // 本次红冲的负数发票id与负票价税合计（负值）
        Long negativeStubId;
        BigDecimal redTotalAmount;
        FmsInvoiceStub selectedNegativeStub = null;
        // 已导入的负数发票是否已有发票原件（无原件时允许本次上传，未上传则阻断）
        boolean selectedNegativeHasFile = false;
        if (Objects.nonNull(stub.getSelectNegativeInvoiceId())) {
            // 已选择导入的负数发票：不再入库，直接查询后执行红冲
            selectedNegativeStub = baseMapper.getDetailById(stub.getSelectNegativeInvoiceId());
            if (Objects.isNull(selectedNegativeStub)
                    || !Objects.equals(selectedNegativeStub.getOrgId(), user.getOrgId())
                    || selectedNegativeStub.getPositiveFlag()
                    || Objects.nonNull(selectedNegativeStub.getRelatedPositiveInvoiceId())) {
                throw new ServiceException(FmsErrorCode.E71903);
            }
            negativeStubId = selectedNegativeStub.getInvoiceStubId();
            // 已入库负票以库内价税合计为准
            redTotalAmount = selectedNegativeStub.getTotalAmount();
            // 已导入负票必须已有发票原件；无原件时允许本次上传，未上传则阻断
            selectedNegativeHasFile = CollUtil.isNotEmpty(
                    fileRelatedSearchService.getFullFileByObjId(negativeStubId));
            if (!selectedNegativeHasFile && CollUtil.isEmpty(upsertVo.getFileReq())) {
                throw new ServiceException(FmsErrorCode.FMS_STUB_NEGATIVE_FILE_REQUIRED);
            }
        } else {
            if (checkExistingInvoiceNumber(stub.getInvoiceNum(), null,
                    user.getOrgId())) {
                throw new ServiceException(FmsErrorCode.E70964);
            }
            if (checkExistingInvoiceMD5(stub.getInvoiceFileMd5(), null,
                    user.getOrgId())) {
                throw new ServiceException(FmsErrorCode.E70965);
            }
            // 手工录入负票必须上传发票原件
            if (CollUtil.isEmpty(upsertVo.getFileReq())) {
                throw new ServiceException(FmsErrorCode.E70986);
            }
            negativeStubId = IdWorker.getId();
            redTotalAmount = stub.getTotalAmount();
        }
        if (redTotalAmount != null && NumberUtil.isGreaterOrEqual(redTotalAmount, BigDecimal.ZERO)) {
            throw new ServiceException(FmsErrorCode.E71902);
        }

        // 负票价税合计为负值，取绝对值用于校验和更新正数票累计红冲
        BigDecimal redTotalAbs = Objects.nonNull(redTotalAmount) ? redTotalAmount.abs() : BigDecimal.ZERO;
        // 获取对应的正数发票的价税合计
        BigDecimal positiveAmount = Objects.nonNull(existStub.getTotalAmount()) ? existStub.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal positiveRedReversedAmount = Objects.nonNull(existStub.getRedReversedAmount())
                ? existStub.getRedReversedAmount() : BigDecimal.ZERO;
        // 检查正数票红冲金额是否等于正票金额
        if (NumberUtil.equals(positiveRedReversedAmount, positiveAmount)) {
            throw new ServiceException(FmsErrorCode.E70974);
        }
        // 检查总红冲金额是否大于正票金额 (正数已红冲金额+ 本次红冲金额，对比正票金额)
        if (NumberUtil.isGreater(AmountUtil.add(positiveRedReversedAmount, redTotalAbs), positiveAmount)) {
            throw new ServiceException(FmsErrorCode.E70976);
        }


        if (Objects.isNull(selectedNegativeStub)) {
            // 校验通过，组装新数据（除了核销金额等，全部负值对应正数发票）
            FmsInvoiceStub newStub = new FmsInvoiceStub();
            newStub.setInvoiceStubId(negativeStubId);
            newStub.setInvoiceNum(stub.getInvoiceNum());
            newStub.setPositiveFlag(false);
            newStub.setAmountWithoutTax(stub.getAmountWithoutTax());
            newStub.setTaxAmount(stub.getTaxAmount());
            newStub.setTotalAmount(stub.getTotalAmount());
            newStub.setRelatedPositiveInvoiceId(stub.getRelatedPositiveInvoiceId());
            newStub.setRelatedPositiveInvoiceNum(stub.getRelatedPositiveInvoiceNum());
            newStub.setInvoiceFileMd5(stub.getInvoiceFileMd5());
            newStub.setInvoiceFileName(stub.getInvoiceFileName());
            newStub.setInvoiceFileSuffix(stub.getInvoiceFileSuffix());
            newStub.setWriteOffStatus(FmsWriteOffStatusEnum.RED_NO_WRITE_OFF.getStatus());
            newStub.setOrgId(user.getOrgId());
            newStub.setRemark(stub.getRedRushReason());

            // 复制对应正数发票数据（负数发票应完整继承正票的发票类型/来源/票种/代码/开票人/开票日期/购销方）
            newStub.setInvoiceType(existStub.getInvoiceType());
            newStub.setInvoiceSource(existStub.getInvoiceSource());
            newStub.setInvoiceKind(existStub.getInvoiceKind());
            newStub.setInvoiceCode(existStub.getInvoiceCode());
            newStub.setInvoiceDate(existStub.getInvoiceDate());
            newStub.setDrawerName(existStub.getDrawerName());
            newStub.setBuyerName(existStub.getBuyerName());
            newStub.setSellerName(existStub.getSellerName());
            baseMapper.insert(newStub);

            // 保存发票存根文件关系
            sysFileService.updateFileRelated(upsertVo.getFileReq(), newStub.getInvoiceStubId());
            // ── 备案库资料同步触发点 4：发票存根附件变更
            filingMaterialTriggerService.syncOnSourceAttachmentChanged(
                    FileObjTypeEnum.INVOICE_STUB.getObjType(),
                    List.of(newStub.getInvoiceStubId()));

            List<FmsInvoiceStubDetail> stubDetailList = upsertVo.getStubDetailList();
            // 保存发票内容明细
            if (CollUtil.isNotEmpty(stubDetailList)) {
                stubDetailList.forEach(detail -> {
                    detail.setDetailId(IdWorker.getId());
                    detail.setInvoiceStubId(newStub.getInvoiceStubId());
                    detail.setOrgId(newStub.getOrgId());
                    detail.setTenantId(newStub.getTenantId());
                });
                invoiceStubDetailService.saveBatch(stubDetailList);
            }
        }

        // 修改正数发票
        BigDecimal newRedReversedAmount = AmountUtil.add(positiveRedReversedAmount, redTotalAbs);
        existStub.setRedReversedAmount(newRedReversedAmount);
        // 红冲金额不可再核销，统一重算未核销金额与核销状态
        recalcWriteOffFields(existStub);
        if (NumberUtil.equals(newRedReversedAmount, BigDecimal.ZERO)) {
            existStub.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.NOT_REVERSE.getCode());
        } else if (NumberUtil.equals(newRedReversedAmount, positiveAmount)) {
            existStub.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.FULL_REVERSE.getCode());
        } else {
            existStub.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.PART_REVERSE.getCode());
        }
        boolean updateRow = updateById(existStub);
        if (!updateRow) {
            throw new ServiceException(FmsErrorCode.E70987);
        }

        if (Objects.nonNull(selectedNegativeStub)) {
            // 绑定已导入负票到正数发票：关联正票id/号码以库内正票为准填充，不依赖前端传参
            // 红字票不参与核销，核销字段清空与手工红冲保持一致
            boolean negativeUpdateRow = update(new LambdaUpdateWrapper<FmsInvoiceStub>()
                    .eq(FmsInvoiceStub::getInvoiceStubId, negativeStubId)
                    .set(FmsInvoiceStub::getRelatedPositiveInvoiceId, existStub.getInvoiceStubId())
                    .set(FmsInvoiceStub::getRelatedPositiveInvoiceNum, existStub.getInvoiceNum())
                    .set(FmsInvoiceStub::getRemark, stub.getRedRushReason())
                    .set(FmsInvoiceStub::getWriteOffStatus, FmsWriteOffStatusEnum.RED_NO_WRITE_OFF.getStatus())
                    .set(FmsInvoiceStub::getWrittenOffAmount, null)
                    .set(FmsInvoiceStub::getUnwrittenOffAmount, null));
            if (!negativeUpdateRow) {
                throw new ServiceException(FmsErrorCode.E70987);
            }
            // 已导入负票原件缺失时，保存本次上传的发票原件
            if (!selectedNegativeHasFile && CollUtil.isNotEmpty(upsertVo.getFileReq())) {
                sysFileService.updateFileRelated(upsertVo.getFileReq(), negativeStubId);
                // ── 备案库资料同步触发点 4：发票存根附件变更（已导入负票补传原件）
                filingMaterialTriggerService.syncOnSourceAttachmentChanged(
                        FileObjTypeEnum.INVOICE_STUB.getObjType(),
                        List.of(negativeStubId));
            }
        }

        // 其他附件，暂时不做

        return BaseResult.ofSuccess(negativeStubId);
    }


    public BaseResult<Object> editCheck(Long id) {
        log.info("发票存根修改校验, id:{}", id);
        FmsInvoiceStub existStub = baseMapper.getDetailById(id);
        if (Objects.isNull(existStub)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        updateCheck(existStub, null, null, false);
        return BaseResult.ofSuccess(existStub);
    }

    /**
     * 修改发票存根
     *
     * @param id       主键
     * @param upsertVo 修改参数
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> update(Long id, FmsInvoiceStubUpsertVo upsertVo) {
        log.info("发票存根修改, id:{}, upsertVo:{}", id, upsertVo);
        // 数据库原始数据
        FmsInvoiceStub existStub = baseMapper.getDetailById(id);
        if (existStub == null) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        FmsInvoiceStub stub = upsertVo.getStub();
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BizFileReq> fileReq = upsertVo.getFileReq();

        // 修改前置校验
        updateCheck(existStub, stub, fileReq, true);
        // 不允许修改发票正负类型（正数/红字一旦创建不可变更）
        if (!Objects.equals(existStub.getPositiveFlag(), stub.getPositiveFlag())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_STUB_BILL_TYPE_CANNOT_MODIFY);
        }
        // 以数据库existStub作为更新基底，只拷贝允许修改的业务字段，保护positiveFlag等关键字段不会被置null
        FmsInvoiceStub updateEntity = new FmsInvoiceStub();
        BeanUtils.copyProperties(existStub, updateEntity);
        // 拷贝业务字段，按需复制，不要copyProperties全量复制
        updateEntity.setInvoiceNum(stub.getInvoiceNum());
        updateEntity.setInvoiceSource(stub.getInvoiceSource());
        updateEntity.setInvoiceCode(stub.getInvoiceCode());
        updateEntity.setInvoiceKind(stub.getInvoiceKind());
        updateEntity.setInvoiceType(stub.getInvoiceType());
        updateEntity.setBuyerName(stub.getBuyerName());
        updateEntity.setSellerName(stub.getSellerName());
        updateEntity.setAmountWithoutTax(stub.getAmountWithoutTax());
        updateEntity.setTaxAmount(stub.getTaxAmount());
        updateEntity.setTotalAmount(stub.getTotalAmount());
        updateEntity.setRelatedPositiveInvoiceId(stub.getRelatedPositiveInvoiceId());
        updateEntity.setDrawerName(stub.getDrawerName());
        updateEntity.setInvoiceDate(stub.getInvoiceDate());
        updateEntity.setRemark(stub.getRemark());

        updateEntity.setInvoiceFileMd5(stub.getInvoiceFileMd5());
        updateEntity.setInvoiceFileName(stub.getInvoiceFileName());
        updateEntity.setInvoiceFileSuffix(stub.getInvoiceFileSuffix());
        if (Objects.isNull(stub.getVersion())) {
            stub.setVersion(existStub.getVersion());
        }
        updateEntity.setVersion(stub.getVersion());

        // 负数不允许修改关联正数ID
        if (Boolean.FALSE.equals(existStub.getPositiveFlag())
                && !Objects.equals(existStub.getRelatedPositiveInvoiceId(), stub.getRelatedPositiveInvoiceId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_STUB_NEGATIVE_CANNOT_MODIFY_RELATED);
        }

        // 负数发票：如果修改了totalAmount，联动更新原有正数发票redReversedAmount
        List<FmsInvoiceStub> needUpdatePositiveList = new ArrayList<>();
        if (Boolean.FALSE.equals(existStub.getPositiveFlag())) {
            Long relatePositiveId = existStub.getRelatedPositiveInvoiceId();

            // 【校验】修改后负数发票金额必须严格小于0
            BigDecimal newTotal = updateEntity.getTotalAmount();
            if (newTotal == null || NumberUtil.isGreaterOrEqual(newTotal, BigDecimal.ZERO)) {
                return BaseResult.ofFail(FmsErrorCode.E71902);
            }
            BigDecimal oldRedAmt = existStub.getTotalAmount() == null ? BigDecimal.ZERO : existStub.getTotalAmount().abs();
            BigDecimal newRedAmt = updateEntity.getTotalAmount() == null ? BigDecimal.ZERO : updateEntity.getTotalAmount().abs();

            // 只有新旧金额不一样才做联动
            if (oldRedAmt.compareTo(newRedAmt) != 0) {
                FmsInvoiceStub positiveStub = baseMapper.selectById(relatePositiveId);
                if (positiveStub != null) {
                    BigDecimal redReversed = positiveStub.getRedReversedAmount() == null ? BigDecimal.ZERO : positiveStub.getRedReversedAmount();
                    // 旧红字金额扣掉，加上新红字金额
                    redReversed = redReversed.subtract(oldRedAmt).add(newRedAmt);
                    if (redReversed.compareTo(BigDecimal.ZERO) < 0) {
                        redReversed = BigDecimal.ZERO;
                    }
                    BigDecimal positiveTotalAmt = positiveStub.getTotalAmount() == null ? BigDecimal.ZERO : positiveStub.getTotalAmount();
                    if (NumberUtil.isGreater(redReversed, positiveTotalAmt)) {
                        throw new ServiceException(FmsErrorCode.E70976);
                    }
                    positiveStub.setRedReversedAmount(redReversed);

                    // 重算红冲状态
                    if (NumberUtil.equals(redReversed, BigDecimal.ZERO)) {
                        positiveStub.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.NOT_REVERSE.getCode());
                    } else if (NumberUtil.equals(redReversed, positiveTotalAmt)) {
                        positiveStub.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.FULL_REVERSE.getCode());
                    } else {
                        positiveStub.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.PART_REVERSE.getCode());
                    }
                    // 红冲金额变化联动重算未核销金额与核销状态
                    recalcWriteOffFields(positiveStub);
                    needUpdatePositiveList.add(positiveStub);
                }
            }
        }

        // ==========仅正数发票执行核销状态计算；红字跳过核销状态==========
        calcWriteOffAmountAndStatus(updateEntity);

        // =========更新红字关联的正数发票（带乐观锁version）=========
        if (CollUtil.isNotEmpty(needUpdatePositiveList)) {
            boolean batchOk = updateBatchById(needUpdatePositiveList);
            if (!batchOk) {
                throw new ServiceException(FmsErrorCode.E70987);
            }
        }

        // 执行更新，MP插件自动拼接 AND version = ? 条件
        int updated = baseMapper.updateById(updateEntity);
        if (updated == 0) {
            // 行数为0说明版本号不匹配，数据已被其他人修改
            throw new ServiceException(FmsErrorCode.E70987);
        }
        // 关联文件
        if (CollUtil.isNotEmpty(fileReq)) {
            sysFileService.updateFileRelated(fileReq, updateEntity.getInvoiceStubId());
            // ── 备案库资料同步触发点 4：发票存根附件变更
            filingMaterialTriggerService.syncOnSourceAttachmentChanged(
                    com.huake.erp.model.base.enums.FileObjTypeEnum.INVOICE_STUB.getObjType(),
                    List.of(updateEntity.getInvoiceStubId()));
        }
        // 先删除旧明细，再保存新明细
        invoiceStubDetailService.deleteByStubId(id);
        List<FmsInvoiceStubDetail> detailList = upsertVo.getStubDetailList();
        if (CollUtil.isNotEmpty(detailList)) {
            detailList.forEach(detail -> {
                detail.setDetailId(IdWorker.getId());
                detail.setInvoiceStubId(id);
                detail.setOrgId(user.getOrgId());
                detail.setTenantId(user.getTenantId());
            });
            invoiceStubDetailService.saveBatch(detailList);
        }
        return BaseResult.ofSuccess(id);
    }

    private void updateCheck(FmsInvoiceStub existStub, FmsInvoiceStub stub,
                             List<BizFileReq> fileReq, boolean isCheckFile) {
        if (Objects.isNull(existStub)) {
            throw new ServiceException(AdminErrorCode.NOT_EXIST);
        }
        if (!Objects.equals(existStub.getWriteOffStatus(), FmsWriteOffStatusEnum.NOT_WRITTEN_OFF.getStatus())) {
            throw new ServiceException(FmsErrorCode.E70967);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(stub)) {
            saveCheck(stub, user, fileReq, isCheckFile);
            //检查此发票是否已被核销
            if (invoiceStubWriteOffDetailService.checkExistingWriteOffRecord(stub.getInvoiceStubId())) {
                throw new ServiceException(FmsErrorCode.E70967);
            }
//            //检查此发票是否已被引用/排除掉已反核销的
//            if (CharSequenceUtil.isNotBlank(stub.getInvoiceNum())
//                    && invoiceStubDetailService.checkReferencedRecordWithOut(
//                    Collections.singletonList(stub.getInvoiceNum()), user.getOrgId())) {
//                throw new ServiceException(FmsErrorCode.E70968);
//            }
        }
    }

    /**
     * 批量删除发票存根
     *
     * @param idList 主键列表
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> idList) {
        log.info("发票存根删除, idList:{}", idList);
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        List<FmsInvoiceStub> fmsInvoiceStubs = baseMapper.selectByIds(idList);
        Map<Boolean, List<FmsInvoiceStub>> invoiceStubMap = fmsInvoiceStubs.stream().collect(Collectors.groupingBy(FmsInvoiceStub::getPositiveFlag));
        // 获取整数发票
        List<FmsInvoiceStub> positiveInvoiceStubs = invoiceStubMap.get(Boolean.TRUE);
        if (CollUtil.isNotEmpty(positiveInvoiceStubs)) {
            List<Long> positiveIds = positiveInvoiceStubs.stream().map(FmsInvoiceStub::getInvoiceStubId).toList();
            doDeleteCheck(positiveInvoiceStubs);
            // 逻辑删除主表
            removeByIds(positiveIds);
            // 逻辑删除明细表
            invoiceStubDetailService.deleteByStubIds(positiveIds);
            // 逻辑删除核销明细表
            invoiceStubWriteOffDetailService.deleteByStubIds(positiveIds);
        }

        // 获取负数发票
        List<FmsInvoiceStub> negativeInvoiceStubs = invoiceStubMap.get(Boolean.FALSE);
        if (CollUtil.isNotEmpty(negativeInvoiceStubs)) {
            // 查询出对应的正数发票
            List<Long> negativeIds = negativeInvoiceStubs.stream().map(FmsInvoiceStub::getInvoiceStubId).toList();
            List<Long> relatePositiveInvoiceIds = negativeInvoiceStubs.stream()
                    .map(FmsInvoiceStub::getRelatedPositiveInvoiceId)
                    .filter(Objects::nonNull).toList();
            List<FmsInvoiceStub> needUpdatePositiveList = new ArrayList<>();
            Set<Long> processedPositiveIdSet = new HashSet<>();

            if (CollUtil.isNotEmpty(relatePositiveInvoiceIds)) {
                // 批量查询被红冲的正数发票存根
                List<FmsInvoiceStub> positiveStubs = baseMapper.selectByIds(relatePositiveInvoiceIds);
                Map<Long, FmsInvoiceStub> positiveStubMap = positiveStubs.stream()
                        .collect(Collectors.toMap(FmsInvoiceStub::getInvoiceStubId, Function.identity()));

                // 遍历红字负数发票，回退对应正数发票已红冲金额
                for (FmsInvoiceStub negativeStub : negativeInvoiceStubs) {
                    Long positiveId = negativeStub.getRelatedPositiveInvoiceId();
                    FmsInvoiceStub positiveStub = positiveStubMap.get(positiveId);
                    if (positiveStub == null) {
                        continue;
                    }
                    // 负数发票的红冲金额：取totalAmount本身（红字本身totalAmount是负数）
                    BigDecimal redAmt = negativeStub.getTotalAmount() == null ? BigDecimal.ZERO : negativeStub.getTotalAmount().abs();

                    // 原已红冲金额，null保护
                    BigDecimal oldRedReversedAmt = positiveStub.getRedReversedAmount() == null ? BigDecimal.ZERO : positiveStub.getRedReversedAmount();

                    // 回退：减去本次红字对应的红冲金额
                    BigDecimal newRedReversedAmt = oldRedReversedAmt.subtract(redAmt);
                    // 保护：已红冲金额不能小于0
                    if (newRedReversedAmt.compareTo(BigDecimal.ZERO) < 0) {
                        newRedReversedAmt = BigDecimal.ZERO;
                    }
                    positiveStub.setRedReversedAmount(newRedReversedAmt);

                    // 根据回退后金额重新计算红冲状态
                    BigDecimal positiveTotalAmt = positiveStub.getTotalAmount() == null ? BigDecimal.ZERO : positiveStub.getTotalAmount();
                    if (NumberUtil.equals(newRedReversedAmt, BigDecimal.ZERO)) {
                        positiveStub.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.NOT_REVERSE.getCode());
                    } else if (NumberUtil.equals(newRedReversedAmt, positiveTotalAmt)) {
                        positiveStub.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.FULL_REVERSE.getCode());
                    } else {
                        positiveStub.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.PART_REVERSE.getCode());
                    }
                    // 红冲金额回退联动重算未核销金额与核销状态
                    recalcWriteOffFields(positiveStub);
                    if (!processedPositiveIdSet.contains(positiveId)) {
                        processedPositiveIdSet.add(positiveId);
                        needUpdatePositiveList.add(positiveStub);
                    }
                }

                // 只更新真正需要变更的正数，乐观锁自动处理version
                if (CollUtil.isNotEmpty(needUpdatePositiveList)) {
                    boolean batchOk = updateBatchById(needUpdatePositiveList);
                    if (!batchOk) {
                        throw new ServiceException(FmsErrorCode.E70987);
                    }
                }
            }
            // 删除主表
            removeByIds(negativeIds);
            // 删除明细表
            invoiceStubDetailService.deleteByStubIds(negativeIds);
        }
        // 删除对应附件
        sysFileRelatedService.deleteFileRelatedByObjIds(idList);
        filingMaterialTriggerService.syncOnSourceAttachmentChanged(FileObjTypeEnum.INVOICE_STUB.getObjType(), idList);

        return BaseResult.ofSuccess(null);
    }

    public void deleteCheck(List<Long> idList) {
        List<FmsInvoiceStub> stubs = listByIds(idList);
        doDeleteCheck(stubs);
    }

    /**
     * 统一重算发票存根核销字段（仅正数存根，红字存根不参与核销）
     * <p>未核销金额 = 价税合计 - 已核销 - 已红冲（红冲部分不可再核销），负值钳0</p>
     * <p>核销状态：从未发生核销（已核销金额<=0，含0元发票/明细清空后金额为0的发票）为未核销；
     * 已核销金额>0且未核销金额在0.01容差内为已核销；否则为部分核销</p>
     */
    public static void recalcWriteOffFields(FmsInvoiceStub stub) {
        BigDecimal totalAmount = Optional.ofNullable(stub.getTotalAmount()).orElse(BigDecimal.ZERO);
        BigDecimal writtenOffAmount = Optional.ofNullable(stub.getWrittenOffAmount()).orElse(BigDecimal.ZERO);
        BigDecimal redReversedAmount = Optional.ofNullable(stub.getRedReversedAmount()).orElse(BigDecimal.ZERO);

        BigDecimal unwrittenOffAmount = totalAmount.subtract(writtenOffAmount).subtract(redReversedAmount);
        if (unwrittenOffAmount.compareTo(BigDecimal.ZERO) < 0) {
            unwrittenOffAmount = BigDecimal.ZERO;
        }
        stub.setWrittenOffAmount(writtenOffAmount);
        stub.setUnwrittenOffAmount(unwrittenOffAmount);
        // 先判是否发生过核销：0元发票（如明细全部删除后金额合计为0）不应被误判为已核销
        stub.setWriteOffStatus(
                writtenOffAmount.compareTo(BigDecimal.ZERO) <= 0
                        ? FmsWriteOffStatusEnum.NOT_WRITTEN_OFF.getStatus()
                        : unwrittenOffAmount.compareTo(WRITE_OFF_TOLERANCE) <= 0
                        ? FmsWriteOffStatusEnum.WRITTEN_OFF.getStatus()
                        : FmsWriteOffStatusEnum.PART_WRITTEN_OFF.getStatus()
        );
    }

    /**
     * 计算核销金额与核销状态：仅正数发票参与核销；红字清空核销字段（不参与核销）
     */
    private void calcWriteOffAmountAndStatus(FmsInvoiceStub updateEntity) {
        if (Boolean.TRUE.equals(updateEntity.getPositiveFlag())) {
            recalcWriteOffFields(updateEntity);
        } else {
            //红字不参与核销，清空核销相关状态
            updateEntity.setWrittenOffAmount(null);
            updateEntity.setUnwrittenOffAmount(null);
            updateEntity.setWriteOffStatus(FmsWriteOffStatusEnum.RED_NO_WRITE_OFF.getStatus());
        }
    }

    private void doDeleteCheck(List<FmsInvoiceStub> stubs) {
        if (CollUtil.isEmpty(stubs)) {
            throw new ServiceException(FmsErrorCode.E70969);
        }

        if (stubs.stream().anyMatch(stub ->
                Objects.equals(stub.getWriteOffStatus(), FmsWriteOffStatusEnum.RED_NO_WRITE_OFF.getStatus()))) {
            throw new ServiceException(FmsErrorCode.FMS_STUB_NEGATIVE_CANNOT_DELETE);
        }

        if (stubs.stream().anyMatch(stub ->
                !Objects.equals(stub.getWriteOffStatus(), FmsWriteOffStatusEnum.NOT_WRITTEN_OFF.getStatus()))) {
            throw new ServiceException(FmsErrorCode.E70970);
        }

        // ==========新增：校验是否存在对应负数/红字发票==========
        // 拿到待删除存根ID集合
        List<Long> stubIdList = stubs.stream().map(FmsInvoiceStub::getInvoiceStubId).toList();
        // 查询是否存在引用这些存根ID的负数发票（自己写mapper方法）
        boolean existNegativeInvoice = existNegativeInvoiceByStubIds(stubIdList);
        if (existNegativeInvoice) {
            // E70992 该正数发票已关联负数发票，不能删除
            throw new ServiceException(FmsErrorCode.E70992);
        }
    }

    private boolean existNegativeInvoiceByStubIds(List<Long> stubIdList) {
        long count = baseMapper.selectCount(new LambdaQueryWrapper<FmsInvoiceStub>()
                .in(FmsInvoiceStub::getRelatedPositiveInvoiceId, stubIdList));
        return count > 0;
    }

    public boolean checkExistingInvoiceNumber(String code, Long stubId, Long orgId) {
        if (CharSequenceUtil.isBlank(code)) {
            return false;
        }
        return baseMapper.checkExistingInvoiceNumber(code.trim(), stubId, orgId) > 0;
    }

    public boolean checkExistingInvoiceMD5(String md5, Long stubId, Long orgId) {
        if (CharSequenceUtil.isBlank(md5)) {
            return false;
        }
        return baseMapper.checkExistingInvoiceMD5(md5, stubId, orgId) > 0;
    }

    /**
     * 查询占用指定发票原件（MD5）的其它存根，用于冲突提示定位
     *
     * @param md5    发票原件 MD5
     * @param stubId 当前存根ID（编辑场景需排除自身）
     * @param orgId  组织ID
     * @return 占用该原件的存根，不存在返回 null
     */
    private FmsInvoiceStub getOccupiedStubByMd5(String md5, Long stubId, Long orgId) {
        if (CharSequenceUtil.isBlank(md5)) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<FmsInvoiceStub>()
                .eq(FmsInvoiceStub::getOrgId, orgId)
                .eq(FmsInvoiceStub::getInvoiceFileMd5, md5)
                .ne(Objects.nonNull(stubId), FmsInvoiceStub::getInvoiceStubId, stubId)
                .last("limit 1"), false);
    }

    /**
     * 拼装冲突存根的可读标识：优先发票号，缺失时回落存根ID
     */
    private String buildOccupiedStubRef(FmsInvoiceStub stub) {
        if (CharSequenceUtil.isNotBlank(stub.getInvoiceNum())) {
            return "发票号 " + stub.getInvoiceNum();
        }
        return "存根ID " + stub.getInvoiceStubId();
    }

    /**
     * 开票人漏斗：根据当前筛选条件返回去重开票人
     *
     * @param reqVo 筛选条件
     * @return 去重开票人列表
     */
    public Page<DownListVo> drawerNameFunnel(FmsInvoiceStubReqVo reqVo) {
        setQueryParams(reqVo);
        Page<DownListVo> data = baseMapper.drawerNameFunnel(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        if (data.getTotal() > 0) {
            data.getRecords().forEach(r -> {
                if (Objects.equals(r.getId(), NullDefaultConstants.NULL_LONG)) {
                    r.setId(null);
                    r.setValue(nullStr);
                }
            });
        }
        return data;
    }

    /**
     * 购买方漏斗
     *
     * @param reqVo 与列表接口一致的筛选参数
     * @return 去重购买方漏斗列表
     */
    public Page<DownListVo> sellerFunnel(FmsInvoiceStubReqVo reqVo) {
        setQueryParams(reqVo);
        Page<DownListVo> data = baseMapper.sellerFunnel(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        if (data.getTotal() > 0) {
            data.getRecords().forEach(r -> {
                if (Objects.equals(r.getId(), NullDefaultConstants.NULL_LONG)) {
                    r.setId(null);
                    r.setValue(nullStr);
                }
            });
        }
        return data;
    }

    /**
     * 购买方漏斗
     *
     * @param reqVo 与列表接口一致的筛选参数
     * @return 去重购买方漏斗列表
     */
    public Page<DownListVo> buyerFunnel(FmsInvoiceStubReqVo reqVo) {
        setQueryParams(reqVo);
        Page<DownListVo> data = baseMapper.buyerFunnel(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        if (data.getTotal() > 0) {
            data.getRecords().forEach(r -> {
                if (Objects.equals(r.getId(), NullDefaultConstants.NULL_LONG)) {
                    r.setId(null);
                    r.setValue(nullStr);
                }
            });
        }
        return data;
    }

    /**
     * 创建人漏斗：根据当前筛选条件返回去重创建人
     *
     * @param reqVo 筛选条件
     * @return 去重创建人列表
     */
    public Page<SysUserListVo> createUserFunnel(FmsInvoiceStubReqVo reqVo) {
        setQueryParams(reqVo);
        return baseMapper.createUserFunnel(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
    }

    /**
     * 根据文件ID识别发票二维码信息
     *
     * @param fileId 文件ID
     * @return 发票扫描识别结果
     */
    public BaseResult<FmsInvoiceStub> scanInvoiceByFileId(Long fileId, boolean isSyncFailure) {
        SysFile file = sysFileService.getFileByFileId(fileId);
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsInvoiceStub stub = new FmsInvoiceStub();
        if (ObjectUtil.isNull(file)) {
            return BaseResult.ofSuccess(stub);
        }
        try {
            InvoiceResolveResult qrResult = ZXingUtil.parseInvoiceQrCode(file);
            if (ObjectUtil.isNull(qrResult) && !isSyncFailure) {
                return BaseResult.ofFail(FmsErrorCode.QR_CODE_RECOGNITION_FAILED);
            }
            stub.setInvoiceFileMd5(file.getMd5Code());
            stub.setInvoiceFileName(file.getFileRealName());
            stub.setInvoiceFileSuffix(file.getFileExt());
            if (Objects.nonNull(qrResult)) {
                stub.setInvoiceSource(qrResult.convertInvoiceSource());
                stub.setInvoiceKind(qrResult.convertInvoiceKind());
                stub.setInvoiceCode(qrResult.getInvoiceCode());
                stub.setInvoiceNum(CharSequenceUtil.trim(qrResult.getInvoiceNumber()));
                stub.setAmountWithoutTax(qrResult.getTotalWithoutTax());
                stub.setTaxAmount(qrResult.getTaxAmount());
                stub.setTotalAmount(qrResult.getTotalTaxIncludedAmount());
                stub.setInvoiceDate(DateUtil.parse(qrResult.getInvoiceDateStr()));
                stub.setTotalAmount(qrResult.getTotalTaxIncludedAmount());
                stub.setBuyerName(qrResult.getBuyerName());
                stub.setSellerName(qrResult.getSellerName());
                stub.setDrawerName(qrResult.getDrawerName());
                // 根据组织名称判断发票类型
                // 1进项发票：组织名称等于买家名称
                // 2销项发票：组织名称等于卖家名称
                // 3其他：组织名称既不等于卖家名称也不等于买家名称
                Integer invoiceType;
                if (CharSequenceUtil.isNotBlank(qrResult.getSellerName())
                        && CharSequenceUtil.equals(user.getOrgName(), qrResult.getSellerName())) {
                    invoiceType = 2;
                } else if (CharSequenceUtil.isNotBlank(qrResult.getBuyerName())
                        && CharSequenceUtil.equals(user.getOrgName(), qrResult.getBuyerName())) {
                    invoiceType = 1;
                } else if (CharSequenceUtil.isBlank(qrResult.getBuyerName())
                        && CharSequenceUtil.isBlank(qrResult.getSellerName())) {
                    invoiceType = null;
                } else {
                    invoiceType = 3;
                }
                stub.setInvoiceType(invoiceType);
            } else {
                stub.setInvoiceSource(3);
                stub.setInvoiceKind(6);
            }
            return BaseResult.ofSuccess(stub);
        } catch (Exception e) {
            log.error(">>>>发票存根二维码识别失败, fileId:{}, 原因:{}>>>>", fileId, e.toString());
            return BaseResult.ofFail(FmsErrorCode.QR_CODE_RECOGNITION_FAILED);
        }
    }

    /**
     * 仅同步发票基础信息到存根（不处理核销逻辑）
     * 已存在则跳过，不存在则新增存根并同步文件关联
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncStub(List<BizFileResp> fileResps,
                         Long applyId,
                         String applyCode,
                         Integer billType,
                         Long createBy) {
        if (CollUtil.isEmpty(fileResps)) {
            return;
        }

        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser.getOrgId();
        Long tenantId = simpleUser.getTenantId();

        // 1. 批量识别文件，封装发票信息
        Map<Long, InvoiceStubFile> stubFileList = scanInvoiceFiles(fileResps);
        if (CollUtil.isEmpty(stubFileList)) {
            return;
        }

        // 2. 批量查询已存在存根，过滤出尚未存在的发票
        List<InvoiceStubFile> newStubFileList = filterNotExistStubs(stubFileList, orgId);
        if (CollUtil.isEmpty(newStubFileList)) {
            return;
        }

        // 3. 构建待新增的存根实体和文件关联请求
        List<FmsInvoiceStub> newStubList = new ArrayList<>();
        List<BizFileReq> fileReqList = buildNewStubAndFileReq(
                newStubFileList, applyId, applyCode, billType, orgId, tenantId, createBy, newStubList);

        // 4. 统一批量落库
        if (CollUtil.isNotEmpty(newStubList)) {
            saveBatch(newStubList);
        }
        if (CollUtil.isNotEmpty(fileReqList)) {
            sysFileService.updateFileRelated(fileReqList);
            // ── 备案库资料同步触发点 4：发票文件批量关联（syncStub 同步链）——涉及的存根逐个触发
            java.util.Set<Long> stubIds = fileReqList.stream()
                    .map(BizFileReq::getObjId).filter(Objects::nonNull).collect(Collectors.toSet());
            filingMaterialTriggerService.syncDocuments(
                    com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum.VAT_INVOICE, stubIds, orgId);
        }
    }

// ====================== 同步专用子方法 ======================

    /**
     * 批量识别发票文件，返回封装后的发票文件对象列表
     */
    private Map<Long, InvoiceStubFile> scanInvoiceFiles(List<BizFileResp> fileResps) {
        Map<Long, InvoiceStubFile> result = new HashMap<>();
        for (BizFileResp fileResp : fileResps) {
            FmsInvoiceStub stub = scanTravelInvoiceFiles(fileResp);
            // 发票号为空则无法匹配去重，跳过
            result.put(fileResp.getFileId(), new InvoiceStubFile(fileResp.getFileId(), stub.getInvoiceNum(), stub.getInvoiceFileMd5(), stub, fileResp));
        }
        return result;
    }

    private @NonNull FmsInvoiceStub scanTravelInvoiceFiles(BizFileResp fileResp) {
        SysFile file = sysFileService.getFileByFileId(fileResp.getFileId());
        FmsInvoiceStub stub = new FmsInvoiceStub();
        stub.setInvoiceFileMd5(file.getMd5Code());
        stub.setInvoiceFileName(file.getFileRealName());
        stub.setInvoiceFileSuffix(file.getFileExt());
        InvoiceResolveResult qrResult = ZXingUtil.parseInvoiceQrCode(file);
        if (Objects.nonNull(qrResult)) {
            stub.setInvoiceSource(qrResult.convertInvoiceSource());
            stub.setInvoiceKind(qrResult.convertInvoiceKind());
            stub.setInvoiceCode(qrResult.getInvoiceCode());
            stub.setInvoiceNum(CharSequenceUtil.trim(qrResult.getInvoiceNumber()));
            stub.setAmountWithoutTax(qrResult.getTotalWithoutTax());
            stub.setTaxAmount(qrResult.getTaxAmount());
            stub.setTotalAmount(qrResult.getTotalTaxIncludedAmount());
            stub.setInvoiceDate(DateUtil.parse(qrResult.getInvoiceDateStr()));
            stub.setTotalAmount(qrResult.getTotalTaxIncludedAmount());
            stub.setBuyerName(qrResult.getBuyerName());
            stub.setSellerName(qrResult.getSellerName());
            stub.setDrawerName(qrResult.getDrawerName());
        }
        stub.setInvoiceSource(3);
        stub.setInvoiceKind(null);
        return stub;
    }

    /**
     * 批量查询已存在存根，过滤出尚未存在的发票文件
     */
    private List<InvoiceStubFile> filterNotExistStubs(Map<Long, InvoiceStubFile> stubFileMap, Long orgId) {
        List<InvoiceStubFile> stubFileList = new ArrayList<>(stubFileMap.values());
        // 收集匹配维度
        Set<String> invoiceNumSet = stubFileList.stream()
                .map(InvoiceStubFile::getInvoiceNum)
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.toSet());
        Set<String> md5Set = stubFileList.stream()
                .map(InvoiceStubFile::getInvoiceFileMd5)
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.toSet());

        // 批量查询已存在存根
        List<FmsInvoiceStub> existStubs = getStubByNumsOrMd5Codes(invoiceNumSet, md5Set, orgId);
        Set<String> existNumSet = existStubs.stream()
                .map(FmsInvoiceStub::getInvoiceNum)
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.toSet());
        Set<String> existMd5Set = existStubs.stream()
                .map(FmsInvoiceStub::getInvoiceFileMd5)
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.toSet());

        // 过滤规则：发票号或MD5任一已存在则跳过
        return stubFileList.stream()
                .filter(item -> !existNumSet.contains(item.getInvoiceNum()))
                .filter(item -> CharSequenceUtil.isBlank(item.getInvoiceFileMd5())
                        || !existMd5Set.contains(item.getInvoiceFileMd5()))
                .collect(Collectors.toList());
    }

    /**
     * 构建待新增的存根实体 + 文件关联请求
     */
    private List<BizFileReq> buildNewStubAndFileReq(List<InvoiceStubFile> newStubFileList,
                                                    Long applyId,
                                                    String applyCode,
                                                    Integer billType,
                                                    Long orgId,
                                                    Long tenantId,
                                                    Long userId,
                                                    List<FmsInvoiceStub> newStubList) {
        List<BizFileReq> fileReqList = new ArrayList<>();
        for (InvoiceStubFile stubFile : newStubFileList) {
            FmsInvoiceStub stub = stubFile.getStub();
            Long stubId = IdWorker.getId();

            // 补全存根基础字段
            stub.setInvoiceType(1);
            stub.setInvoiceStubId(stubId);
            stub.setSourceBillId(applyId);
            stub.setSourceBillCode(applyCode);
            stub.setOrgId(orgId);
            stub.setTenantId(tenantId);
            stub.setCreateBy(userId);
            // 初始化核销字段
            stub.setWrittenOffAmount(BigDecimal.ZERO);
            stub.setUnwrittenOffAmount(stub.getTotalAmount());
            stub.setWriteOffStatus(FmsWriteOffStatusEnum.NOT_WRITTEN_OFF.getStatus());
            stub.setRedReversedAmount(BigDecimal.ZERO);
            // 按单据类型设置存根来源
            if (Objects.equals(billType, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())) {
                stub.setSourceBizType(FmsSourceBizTypeEnum.TRAVEL_EXPENSE.getType());
            }

            newStubList.add(stub);

            // 组装文件关联
            BizFileResp fileResp = stubFile.getFileResp();
            BizFileReq fileReq = new BizFileReq();
            fileReq.setObjId(stubId);
            fileReq.setObjType(FileObjTypeEnum.INVOICE_STUB.getObjType());
            fileReq.copyFileRelated(Collections.singletonList(fileResp),
                    FileObjTypeEnum.INVOICE_STUB.getObjType(),
                    stubId,
                    fileResp.getCreateBy() == null ? userId : fileResp.getCreateBy());
            fileReqList.add(fileReq);
        }
        return fileReqList;
    }

    @Transactional(rollbackFor = Exception.class)
    public void writeOffAndSyncStub(List<FmsOutputInvoiceInfo> invoiceInfos,
                                    List<FmsInvoiceStubWriteOffSourceOrderVo> orderVos,
                                    String sellerName,
                                    String buyerName, Long createBy, Date billDate) {
        if (CollUtil.isEmpty(invoiceInfos) || CollUtil.isEmpty(orderVos)) {
            return;
        }

        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser.getOrgId();

        // 1. 前置数据准备：构建源单索引、文件关联索引
        Map<Long, FmsInvoiceStubWriteOffSourceOrderVo> sourceOrderMap = buildSourceOrderMap(orderVos);
        Map<Long, SysFileRelated> relatedMap = getFileRelatedMap(invoiceInfos);
        Map<String, BigDecimal> writeOffAmountMap = new HashMap<>();
        // 2. 按物理发票维度聚合并做前置校验
        List<InvoiceStubWrap> stubWrapList = aggregateInvoiceByPhysical(invoiceInfos,
                sourceOrderMap, relatedMap, sellerName, buyerName, createBy, billDate, writeOffAmountMap);
        if (CollUtil.isEmpty(stubWrapList)) {
            return;
        }

        // 3. 批量查询存根，按「已存在/待新增」分组
        StubGroupResult groupResult = queryAndGroupStubs(stubWrapList, orgId);

        // 4. 分别处理两类存根，收集所有待落库数据
        List<FmsInvoiceStubWriteOffDetail> writeOffList = new ArrayList<>();
        List<FmsInvoiceStub> updateStubList = processExistStubs(groupResult.getExistList(),
                writeOffList,
                sourceOrderMap,
                simpleUser,
                billDate,
                writeOffAmountMap);

        List<FmsInvoiceStub> saveStubList = new ArrayList<>();
        List<SysFileRelated> fileRelatedList = processNewStubs(
                groupResult.getNewList(),
                saveStubList,
                writeOffList,
                relatedMap,
                sourceOrderMap,
                simpleUser,
                billDate, writeOffAmountMap);

        // 5. 统一批量落库
        batchSaveAll(updateStubList, saveStubList, fileRelatedList, writeOffList);
    }

// ====================== 子方法：按职责拆分 ======================

    /**
     * 构建源单数据索引（key=源单ID）
     */
    private Map<Long, FmsInvoiceStubWriteOffSourceOrderVo> buildSourceOrderMap(List<FmsInvoiceStubWriteOffSourceOrderVo> orderVos) {
        return orderVos.stream()
                .collect(Collectors.toMap(
                        FmsInvoiceStubWriteOffSourceOrderVo::getSourceOrderId,
                        Function.identity()
                ));
    }

    /**
     * 批量获取发票文件关联信息
     */
    private Map<Long, SysFileRelated> getFileRelatedMap(List<FmsOutputInvoiceInfo> invoiceInfos) {
        List<Long> fileRelatedIds = invoiceInfos.stream()
                .map(FmsOutputInvoiceInfo::getInvoiceFileId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        return fileRelatedSearchService.getFileRelatedIdMap(fileRelatedIds);
    }

    /**
     * 按物理发票维度聚合发票记录 + 前置校验
     */
    private List<InvoiceStubWrap> aggregateInvoiceByPhysical(List<FmsOutputInvoiceInfo> invoiceInfos,
                                                             Map<Long, FmsInvoiceStubWriteOffSourceOrderVo> sourceOrderMap,
                                                             Map<Long, SysFileRelated> relatedMap,
                                                             String sellerName,
                                                             String buyerName,
                                                             Long createBy,
                                                             Date billDate,
                                                             Map<String, BigDecimal> writeOffAmountMap) {
        Map<String, InvoiceStubWrap> stubWrapMap = new LinkedHashMap<>();
        for (FmsOutputInvoiceInfo invoice : invoiceInfos) {
            // 无对应源单核销金额的记录报错
            if (!sourceOrderMap.containsKey(invoice.getSourceOrderId())) {
                throw new ServiceException(FmsErrorCode.E70978);
            }

            SysFileRelated fileRelated = relatedMap.get(invoice.getInvoiceFileId());
            if (Objects.isNull(fileRelated)) {
                throw new ServiceException(FmsErrorCode.E70979);
            }
            String groupKey = invoice.getInvoiceNum().trim() + "_" + fileRelated.getMd5Code();
            InvoiceStubWrap wrap = stubWrapMap.computeIfAbsent(groupKey, k -> {
                InvoiceStubWrap w = new InvoiceStubWrap();
                w.setInvoiceNum(invoice.getInvoiceNum().trim());
                w.setInvoiceType(invoice.getInvoiceSource()); // 组装时在转换
                w.setInvoiceSource(invoice.getBillType()); // 组装时在转换
                if (Objects.equals(invoice.getInvoiceSource(), BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue())) {
                    w.setSellerName(sellerName);
                    w.setBuyerName(buyerName);
                } else {
                    w.setBuyerName(invoice.getBuyerName());
                    w.setSellerName(invoice.getSellerName());
                }
                w.setCreateBy(createBy);
                w.setCreateTime(billDate);

                w.setInvoiceCode(invoice.getInvoiceName());
                w.setInvoiceFileId(invoice.getInvoiceFileId());
                w.setInvoiceDate(invoice.getInvoiceDate());
                w.setTotalAmount(invoice.getTotalAmount().setScale(2, RoundingMode.UP));
//                // 如果不含税，则发票金额为不含税金额
//                if (Boolean.FALSE.equals(invoice.getIsTax())) {
//                    w.setTotalNoTaxAmount(invoice.getInvoiceAmount().setScale(2, RoundingMode.HALF_UP));
//                    w.setTotalTaxAmount(invoice.getTotalAmount().subtract(invoice.getInvoiceAmount()).setScale(2, RoundingMode.HALF_UP));
//                }
                w.setMd5Code(relatedMap.containsKey(invoice.getInvoiceFileId())
                        ? relatedMap.get(invoice.getInvoiceFileId()).getMd5Code() : null);
                w.setTotalWriteOffAmount(BigDecimal.ZERO);
                w.setSourceOrderIds(new ArrayList<>());
                return w;
            });
            writeOffAmountMap.put(invoice.getSourceOrderId() + "" + invoice.getInvoiceNum().trim(), invoice.getWrittenOffAmount());
            // 累加该发票本次总核销金额
            wrap.setTotalWriteOffAmount(wrap.getTotalWriteOffAmount().add(invoice.getWrittenOffAmount()));
            // 收集关联的源单ID
            wrap.getSourceOrderIds().add(invoice.getSourceOrderId());
        }
        return new ArrayList<>(stubWrapMap.values());
    }

    /**
     * 批量查询存根 + 按是否存在分组
     */
    private StubGroupResult queryAndGroupStubs(List<InvoiceStubWrap> stubWrapList, Long orgId) {
        // 批量查询所有匹配的存根
        Set<String> invoiceNumList = stubWrapList.stream()
                .map(InvoiceStubWrap::getInvoiceNum)
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.toSet());
        Set<String> md5List = stubWrapList.stream()
                .map(InvoiceStubWrap::getMd5Code)
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.toSet());

        List<FmsInvoiceStub> allMatchStubs = getStubByNumsOrMd5Codes(invoiceNumList, md5List, orgId);

        // 内存建立索引，快速匹配
        Map<String, FmsInvoiceStub> numStubMap = allMatchStubs.stream()
                .filter(stub -> CharSequenceUtil.isNotBlank(stub.getInvoiceNum()))
                .collect(Collectors.toMap(FmsInvoiceStub::getInvoiceNum, s -> s, (a, b) -> a));
        Map<String, FmsInvoiceStub> md5StubMap = allMatchStubs.stream()
                .filter(stub -> CharSequenceUtil.isNotBlank(stub.getInvoiceFileMd5()))
                .collect(Collectors.toMap(FmsInvoiceStub::getInvoiceFileMd5, s -> s, (a, b) -> a));

        // 内存分组
        List<InvoiceStubWrap> existList = new ArrayList<>();
        List<InvoiceStubWrap> newList = new ArrayList<>();
        for (InvoiceStubWrap wrap : stubWrapList) {
            FmsInvoiceStub stub = numStubMap.get(wrap.getInvoiceNum());
            if (stub == null && wrap.getMd5Code() != null) {
                stub = md5StubMap.get(wrap.getMd5Code());
            }
            if (stub != null) {
                wrap.setStub(stub);
                existList.add(wrap);
            } else {
                newList.add(wrap);
            }
        }

        StubGroupResult result = new StubGroupResult();
        result.setExistList(existList);
        result.setNewList(newList);
        return result;
    }

    /**
     * 处理已存在的存根：校验一致性 + 校验金额 + 计算更新值 + 收集核销流水
     *
     * @return 待更新的存根列表
     */
    private List<FmsInvoiceStub> processExistStubs(List<InvoiceStubWrap> existWrapList,
                                                   List<FmsInvoiceStubWriteOffDetail> writeOffList,
                                                   Map<Long, FmsInvoiceStubWriteOffSourceOrderVo> sourceOrderMap,
                                                   SimpleUserInfo userInfo,
                                                   Date billDate,
                                                   Map<String, BigDecimal> writeOffAmountMap) {
        List<FmsInvoiceStub> updateList = new ArrayList<>();
        Map<String, String> invoiceNumMd5Map = new HashMap<>();
        for (InvoiceStubWrap wrap : existWrapList) {
            FmsInvoiceStub stub = wrap.getStub();
            BigDecimal currentWriteOffAmount = wrap.getTotalWriteOffAmount();

            // 强校验：发票号码必须同时一致
            boolean numMatch = Objects.equals(stub.getInvoiceNum(), wrap.getInvoiceNum());
            if (!numMatch) {
                throw new ServiceException(FmsErrorCode.E70980, wrap.getInvoiceNum());
            }

            // 校验核销金额是否超额（未核销金额已扣除红冲部分，无需再减redReversedAmount）
            BigDecimal availableAmount = stub.getUnwrittenOffAmount() == null
                    ? BigDecimal.ZERO : stub.getUnwrittenOffAmount();
            if (currentWriteOffAmount.compareTo(availableAmount) > 0) {
                throw new ServiceException(FmsErrorCode.E70981,
                        wrap.getInvoiceNum(), availableAmount, currentWriteOffAmount);
            }
            if (invoiceNumMd5Map.containsKey(stub.getInvoiceNum())) {
                throw new ServiceException(FmsErrorCode.E70989, stub.getInvoiceNum());
            }
            invoiceNumMd5Map.put(stub.getInvoiceNum(), stub.getInvoiceFileMd5());
            // 发票类型必须一致
            if ((Objects.equals(wrap.getInvoiceType(), BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue())
                    && Objects.equals(stub.getInvoiceType(), 1))
                    || Objects.equals(wrap.getInvoiceType(), BizSourceBillTypeEnum.INPUT_INVOICE.getValue())
                    && Objects.equals(stub.getInvoiceType(), 2)) {
                throw new ServiceException(FmsErrorCode.E70988, wrap.getInvoiceNum());
            }
            // 计算新的核销字段
            BigDecimal newWrittenOff = Optional.ofNullable(stub.getWrittenOffAmount()).orElse(BigDecimal.ZERO)
                    .add(currentWriteOffAmount);
            stub.setWrittenOffAmount(newWrittenOff);
            // 统一重算未核销金额与核销状态
            recalcWriteOffFields(stub);
            updateList.add(stub);

            // 收集核销流水
            writeOffList.addAll(buildWriteOffDetails(stub.getInvoiceStubId(), wrap, sourceOrderMap,
                    userInfo.getOrgId(), userInfo.getTenantId(), billDate, writeOffAmountMap));
        }
        return updateList;
    }

    /**
     * 分页查询发票存根列表
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<FmsInvoiceStubPageVo>> findPage(FmsInvoiceStubReqVo reqVo) {
        log.info("发票存根分页查询, reqVo:{}", reqVo);
        setQueryParams(reqVo);
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        if (CollUtil.isNotEmpty(reqVo.getDrawerNameList()) && reqVo.getDrawerNameList().contains(nullStr)) {
            reqVo.getDrawerNameList().remove(nullStr);
            reqVo.getDrawerNameList().add("");
        }
        if (CollUtil.isNotEmpty(reqVo.getSellerNameList()) && reqVo.getSellerNameList().contains(nullStr)) {
            reqVo.getSellerNameList().remove(nullStr);
            reqVo.getSellerNameList().add("");
        }
        if (CollUtil.isNotEmpty(reqVo.getBuyerNameList()) && reqVo.getBuyerNameList().contains(nullStr)) {
            reqVo.getBuyerNameList().remove(nullStr);
            reqVo.getBuyerNameList().add("");
        }
        Page<FmsInvoiceStubPageVo> page = baseMapper.findPage(reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        List<FmsInvoiceStubPageVo> records = page.getRecords();
        Locale locale = UserLocaleContextHolder.getLocale();
        Map<String, String> sourceI18nMap = i18nConverter.getEnumI18nMap(locale, FmsInvoiceSourceEnum.class);
        Map<String, String> typeI18nMap = i18nConverter.getEnumI18nMap(locale, FmsStubInvoiceFlowEnum.class);
        Map<String, String> kindI18nMap = i18nConverter.getEnumI18nMap(locale, FmsInvoiceKindEnum.class);
        if (CollUtil.isNotEmpty(records)) {
            // 填充枚举名称字段
            records.forEach(r -> {
                r.setInvoiceSourceName(sourceI18nMap.getOrDefault(Objects.nonNull(r.getInvoiceSource())
                        ? FmsInvoiceSourceEnum.getI18nKeyByValue(r.getInvoiceSource()) : null, null));
                r.setInvoiceTypeName(typeI18nMap.getOrDefault(Objects.nonNull(r.getInvoiceType())
                        ? FmsStubInvoiceFlowEnum.getI18nKeyByType(r.getInvoiceType()) : null, null));
                r.setInvoiceKindName(kindI18nMap.getOrDefault(Objects.nonNull(r.getInvoiceKind())
                        ? FmsInvoiceKindEnum.getI18nKeyByKind(r.getInvoiceKind()) : null, null));
            });
            Map<Long, List<BizFileResp>> fileVoMap = fileRelatedSearchService
                    .getFullFileMapByObjId(records.stream().map(FmsInvoiceStubPageVo::getInvoiceStubId).toList(),
                            FileObjTypeEnum.INVOICE_STUB.getObjType());
            if (CollUtil.isNotEmpty(fileVoMap)) {
                records.forEach(r -> r.setFileResp(fileVoMap.get(r.getInvoiceStubId())));
            }
        }
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<Page<DownListVo>> creatorsFunnel(FmsInvoiceStubReqVo reqVo) {
        setQueryParams(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> data = baseMapper.creatorsFunnel(reqVo, page);
        if (CollUtil.isEmpty(data.getRecords())) {
            return BaseResult.ofSuccess(page);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getId(), CommonConstants.SYSTEM_BY)) {
                i.setValue(systemCreator);
            }
        });
        return BaseResult.ofSuccess(data);
    }


    /**
     * 处理待新增的存根：构建实体 + 收集核销流水 + 组装附件关联
     *
     * @return 待新增的文件关联列表
     */
    private List<SysFileRelated> processNewStubs(List<InvoiceStubWrap> newWrapList,
                                                 List<FmsInvoiceStub> saveStubList,
                                                 List<FmsInvoiceStubWriteOffDetail> writeOffList,
                                                 Map<Long, SysFileRelated> relatedMap,
                                                 Map<Long, FmsInvoiceStubWriteOffSourceOrderVo> sourceOrderMap,
                                                 SimpleUserInfo userInfo, Date billDate,
                                                 Map<String, BigDecimal> writeOffAmountMap) {
        Date date = new Date();
        List<SysFileRelated> fileRelatedList = new ArrayList<>();
        Map<String, String> invoiceNumMd5Map = new HashMap<>();
        for (InvoiceStubWrap wrap : newWrapList) {
            BigDecimal currentWriteOffAmount = wrap.getTotalWriteOffAmount();
            // 构建存根主实体，提前生成主键
            FmsInvoiceStub stub = new FmsInvoiceStub();
            Long stubId = IdWorker.getId();
            stub.setInvoiceStubId(stubId);
            stub.setInvoiceNum(wrap.getInvoiceNum());
            stub.setInvoiceCode(wrap.getInvoiceCode());
            stub.setInvoiceDate(wrap.getInvoiceDate());
            stub.setInvoiceSource(resolveInvoiceSource(wrap.getInvoiceSource()));
            stub.setInvoiceFileMd5(wrap.getMd5Code());
            stub.setTotalAmount(wrap.getTotalAmount());
//            stub.setAmountWithoutTax(wrap.getTotalNoTaxAmount());
//            stub.setTaxAmount(wrap.getTotalTaxAmount());

            stub.setOrgId(userInfo.getOrgId());
            stub.setTenantId(userInfo.getTenantId());
            stub.setInvoiceType(resolveBillTypeInvoiceType(wrap.getInvoiceType()));

            stub.setBuyerName(wrap.getBuyerName());
            stub.setSellerName(wrap.getSellerName());
            stub.setCreateBy(wrap.getCreateBy());
            stub.setCreateTime(wrap.getCreateTime());

            // 初始化核销字段
            stub.setWrittenOffAmount(currentWriteOffAmount);
            stub.setRedReversedAmount(BigDecimal.ZERO);
            // 统一重算未核销金额与核销状态
            recalcWriteOffFields(stub);
            if (invoiceNumMd5Map.containsKey(stub.getInvoiceNum())) {
                throw new ServiceException(FmsErrorCode.E70989, stub.getInvoiceNum());
            }
            invoiceNumMd5Map.put(stub.getInvoiceNum(), stub.getInvoiceFileMd5());
            saveStubList.add(stub);

            // 收集核销流水
            writeOffList.addAll(buildWriteOffDetails(stubId, wrap, sourceOrderMap, userInfo.getOrgId(), userInfo.getTenantId(), billDate, writeOffAmountMap));

            // 构建附件处理，将发票原件同步给新存根
            SysFileRelated fileRelated = relatedMap.get(wrap.getInvoiceFileId());
            if (fileRelated != null) {
                SysFileRelated fileRelatedNew = new SysFileRelated();
                BeanUtil.copyProperties(fileRelated, fileRelatedNew);
                fileRelatedNew.setRelatedId(IdWorker.getId());
                fileRelatedNew.setObjId(stubId);
                fileRelatedNew.setObjType(FileObjTypeEnum.INVOICE_STUB.getObjType());
                fileRelatedNew.setBizType(FileObjTypeEnum.INVOICE_STUB.getObjType());
                fileRelatedNew.setCreateBy(userInfo.getUserId());
                fileRelatedNew.setCreateTime(date);
                fileRelatedList.add(fileRelatedNew);
            }
        }
        return fileRelatedList;
    }

    private Integer resolveBillTypeInvoiceType(Integer invoiceType) {
        if (invoiceType.equals(BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue())) {
            return 2; // 进项发票
        }
        if (invoiceType.equals(BizSourceBillTypeEnum.INPUT_INVOICE.getValue())) {
            return 1; // 销项发票
        }
        return 3; // 其他票据
    }

    /**
     * 统一执行所有批量数据库操作
     * 存根更新采用单SQL批量乐观锁，仅1次数据库交互
     */
    private void batchSaveAll(List<FmsInvoiceStub> updateList,
                              List<FmsInvoiceStub> saveList,
                              List<SysFileRelated> fileRelatedList,
                              List<FmsInvoiceStubWriteOffDetail> writeOffList) {
        // 1. 存根批量更新：单SQL + 乐观锁校验
        if (CollUtil.isNotEmpty(updateList)) {
            int expectCount = updateList.size();
            int successCount = baseMapper.batchUpdateWriteOff(updateList);

            // 成功行数与预期不一致，说明存在乐观锁冲突，抛出异常触发事务回滚
            if (successCount != expectCount) {
                throw new ServiceException(FmsErrorCode.E70987);
            }
        }

        // 2. 存根批量新增
        if (CollUtil.isNotEmpty(saveList)) {
            saveBatch(saveList);
        }

        // 3. 文件关联批量新增
        if (CollUtil.isNotEmpty(fileRelatedList)) {
            sysFileRelatedService.saveBatch(fileRelatedList);
        }

        // 4. 核销流水批量新增
        if (CollUtil.isNotEmpty(writeOffList)) {
            invoiceStubWriteOffDetailService.saveBatch(writeOffList);
        }
    }

    /**
     * 构建单张发票的核销流水明细（按源单维度，每条源单对应一条核销记录）
     */
    private List<FmsInvoiceStubWriteOffDetail> buildWriteOffDetails(Long stubId,
                                                                    InvoiceStubWrap wrap,
                                                                    Map<Long, FmsInvoiceStubWriteOffSourceOrderVo> sourceOrderMap,
                                                                    Long orgId,
                                                                    Long tenantId, Date billDate, Map<String, BigDecimal> writeOffAmountMap) {
        Set<Long> sourceOrderIds = new HashSet<>(wrap.getSourceOrderIds());
        return sourceOrderIds.stream()
                .map(sourceOrderId -> {
                    FmsInvoiceStubWriteOffSourceOrderVo vo = sourceOrderMap.get(sourceOrderId);
                    FmsInvoiceStubWriteOffDetail writeOff = new FmsInvoiceStubWriteOffDetail();
                    writeOff.setWriteOffDetailId(IdWorker.getId());
                    writeOff.setInvoiceStubId(stubId);
                    writeOff.setSourceInvoiceType(vo.getSourceInvoiceType());
                    writeOff.setSourceInvoiceId(vo.getSourceInvoiceId());
                    writeOff.setSourceInvoiceCode(vo.getSourceInvoiceCode());
                    writeOff.setSourceOrderId(vo.getSourceOrderId());
                    writeOff.setSourceOrderCode(vo.getSourceOrderCode());
                    writeOff.setSourceOrderType(vo.getSourceOrderType());
                    writeOff.setSourcePreparedBy(vo.getSourcePreparedBy());
                    writeOff.setSourcePreparedName(vo.getSourcePreparedName());
                    writeOff.setSourceAmount(vo.getSourceAmount());
                    writeOff.setCurrencyType(vo.getCurrencyType());
                    writeOff.setWriteOffAmount(writeOffAmountMap.get(writeOff.getSourceOrderId() + "" + wrap.getInvoiceNum()));
                    //核销明细幂等键：发票类型+发票ID+关联进项或销项发票ID+源单ID
                    writeOff.setIdempotentKey(String.format("%d%d%d%d", wrap.getInvoiceType(), stubId, vo.getSourceInvoiceId(), sourceOrderId));
                    writeOff.setStatus(1); // 1=正常核销
                    writeOff.setOrgId(orgId);
                    writeOff.setTenantId(tenantId);
                    writeOff.setWriteOffDate(billDate);
                    return writeOff;
                })
                .collect(Collectors.toList());
    }

    public List<FmsInvoiceStub> getStubByNumsOrMd5Codes(Set<String> importNos, Set<String> importMd5s, Long orgId) {
        if (CollUtil.isEmpty(importNos) && CollUtil.isEmpty(importMd5s)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<FmsInvoiceStub>()
                .and(wrapper -> {
                    if (CollUtil.isNotEmpty(importNos)) {
                        wrapper.in(FmsInvoiceStub::getInvoiceNum, importNos);
                    }
                    if (CollUtil.isNotEmpty(importMd5s) && CollUtil.isNotEmpty(importNos)) {
                        wrapper.or();
                    }
                    if (CollUtil.isNotEmpty(importMd5s)) {
                        wrapper.in(FmsInvoiceStub::getInvoiceFileMd5, importMd5s);
                    }
                }).eq(FmsInvoiceStub::getOrgId, orgId));
    }

    /**
     * 模糊查询当前组织下未绑定正数发票的负数发票列表
     *
     * @param keyword 发票号码关键词，为空时查询全部
     * @return 发票存根id与发票号码列表
     */
    public List<FmsInvoiceStubSimpleVo> listUnboundNegativeInvoices(String keyword) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<FmsInvoiceStub> stubs = list(new LambdaQueryWrapper<FmsInvoiceStub>()
                .select(FmsInvoiceStub::getInvoiceStubId, FmsInvoiceStub::getInvoiceNum)
                .eq(FmsInvoiceStub::getPositiveFlag, false)
                .isNull(FmsInvoiceStub::getRelatedPositiveInvoiceId)
                .eq(FmsInvoiceStub::getOrgId, user.getOrgId())
                .like(CharSequenceUtil.isNotBlank(keyword), FmsInvoiceStub::getInvoiceNum, keyword)
                .orderByDesc(FmsInvoiceStub::getInvoiceStubId));
        return stubs.stream().map(stub -> {
            FmsInvoiceStubSimpleVo vo = new FmsInvoiceStubSimpleVo();
            vo.setInvoiceStubId(stub.getInvoiceStubId());
            vo.setInvoiceNum(stub.getInvoiceNum());
            return vo;
        }).collect(Collectors.toList());
    }

    private Integer resolveInvoiceSource(Integer oldType) {
        if (oldType == 0) {
            return 2;
        }
        if (oldType == 1) {
            return 1;
        }
        return 3;
    }

    /**
     * 填充存根基础信息（从确认信息和发票明细中提取公共字段）
     */
    private void fillStubBaseInfo(FmsInvoiceStub stub,
                                  FmsConfirmedInvoiceInfo confirmedInvoiceInfo,
                                  FmsOutputInvoiceInfo invoiceInfo) {
        stub.setInvoiceType(resolveBillTypeInvoiceType(confirmedInvoiceInfo.getInvoiceType()));
        stub.setInvoiceNum(confirmedInvoiceInfo.getInvoiceNum().trim());
        stub.setInvoiceCode(confirmedInvoiceInfo.getInvoiceCode().trim());
        stub.setInvoiceDate(confirmedInvoiceInfo.getInvoiceDate());
        stub.setInvoiceSource(resolveInvoiceSource(confirmedInvoiceInfo.getBillType()));
        stub.setTotalAmount(invoiceInfo.getTotalAmount().setScale(2, RoundingMode.UP));
//        stub.setAmountWithoutTax(Boolean.FALSE.equals(invoiceInfo.getIsTax())
//                ? invoiceInfo.getInvoiceAmount().setScale(2, RoundingMode.HALF_UP) : null);
//        stub.setTaxAmount(Boolean.FALSE.equals(invoiceInfo.getIsTax())
//                ? invoiceInfo.getTotalAmount().subtract(invoiceInfo.getInvoiceAmount()).setScale(2, RoundingMode.HALF_UP) : null);
        stub.setPositiveFlag(true);
    }

    private void convertStub(FmsInvoiceStub stub,
                             FmsConfirmedInvoiceInfo confirmedInvoiceInfo,
                             FmsOutputInvoiceInfo invoiceInfo,
                             StubConvertExtra extra) {
        fillStubBaseInfo(stub, confirmedInvoiceInfo, invoiceInfo);
        stub.setBuyerName(extra.getBuyerName());
        stub.setSellerName(extra.getSellerName());
        stub.setOrgId(invoiceInfo.getOrgId());
        stub.setTenantId(invoiceInfo.getTenantId());
        stub.setSourceBillId(invoiceInfo.getInvoiceId());
        stub.setSourceBillCode(extra.getBillCode());
        stub.setSourceBizType(FmsSourceBizTypeEnum.INPUT_INVOICE.getType());
        stub.setCreateBy(extra.getCreateBy());
        stub.setCreateTime(extra.getCreateTime());
    }

    @Transactional(rollbackFor = Exception.class)
    public void rollbackWrittenOff(Long invoiceId, List<Long> sourceOrderIds) {
        // 1. 查询核销明细以及存根
        List<FmsInvoiceStubWriteOffDetail> writeOffDetails = invoiceStubWriteOffDetailService.list(new LambdaQueryWrapper<FmsInvoiceStubWriteOffDetail>()
                .eq(FmsInvoiceStubWriteOffDetail::getSourceInvoiceId, invoiceId)
                .in(FmsInvoiceStubWriteOffDetail::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(writeOffDetails)) {
            return;
        }
        List<Long> writeOffDetailIds = writeOffDetails.stream().map(FmsInvoiceStubWriteOffDetail::getWriteOffDetailId).distinct().collect(Collectors.toList());
        // 2. 核销流水状态更新为已经反核销
        invoiceStubWriteOffDetailService.update(
                new LambdaUpdateWrapper<FmsInvoiceStubWriteOffDetail>()
                        .in(FmsInvoiceStubWriteOffDetail::getWriteOffDetailId, writeOffDetailIds)
                        .set(FmsInvoiceStubWriteOffDetail::getStatus, 2)
        );
        // 3. 存根核销金额、未核销金额、已反核销金额重新计算
        List<Long> stubIds = writeOffDetails.stream().map(FmsInvoiceStubWriteOffDetail::getInvoiceStubId).distinct().collect(Collectors.toList());
        List<FmsInvoiceStub> stubs = listByIds(stubIds);
        if (CollUtil.isEmpty(stubs)) {
            return;
        }
        List<FmsInvoiceStubWriteOffDetail> newWriteOffDetails = invoiceStubWriteOffDetailService.list(new LambdaQueryWrapper<FmsInvoiceStubWriteOffDetail>()
                .eq(FmsInvoiceStubWriteOffDetail::getStatus, 1)
                .in(FmsInvoiceStubWriteOffDetail::getInvoiceStubId, stubIds));
        if (CollUtil.isEmpty(newWriteOffDetails)) {
            stubs.forEach(stub -> {
                stub.setWrittenOffAmount(BigDecimal.ZERO);
                // 统一重算未核销金额与核销状态
                recalcWriteOffFields(stub);
            });
        } else {
            Map<Long, List<FmsInvoiceStubWriteOffDetail>> map = newWriteOffDetails.stream().collect(Collectors.groupingBy(FmsInvoiceStubWriteOffDetail::getInvoiceStubId));
            stubs.forEach(stub -> {
                List<FmsInvoiceStubWriteOffDetail> details = map.get(stub.getInvoiceStubId());
                if (CollUtil.isNotEmpty(details)) {
                    stub.setWrittenOffAmount(details.stream().map(FmsInvoiceStubWriteOffDetail::getWriteOffAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
                    // 统一重算未核销金额与核销状态
                    recalcWriteOffFields(stub);
                } else {
                    stub.setWrittenOffAmount(BigDecimal.ZERO);
                    // 统一重算未核销金额与核销状态
                    recalcWriteOffFields(stub);
                }
            });
        }
        int expectCount = stubs.size();
        int successCount = baseMapper.batchUpdateWriteOff(stubs);

        // 成功行数与预期不一致，说明存在乐观锁冲突，抛出异常触发事务回滚
        if (successCount != expectCount) {
            throw new ServiceException(FmsErrorCode.E70987);
        }
    }

    /**
     * 销项发票存根字段转换
     */
    private void convertOutputStub(FmsInvoiceStub stub,
                                   FmsConfirmedInvoiceInfo confirmedInvoiceInfo,
                                   FmsOutputInvoiceInfo invoiceInfo,
                                   FmsOutputInvoice outputInvoice,
                                   String sellerName) {
        fillStubBaseInfo(stub, confirmedInvoiceInfo, invoiceInfo);
        stub.setBuyerName(outputInvoice.getCustomerName());
        stub.setSellerName(sellerName);
        stub.setOrgId(outputInvoice.getOrgId());
        stub.setTenantId(outputInvoice.getTenantId());
        stub.setSourceBillId(outputInvoice.getInvoiceId());
        stub.setSourceBillCode(outputInvoice.getInvoiceCode());
        stub.setSourceBizType(FmsSourceBizTypeEnum.OUTPUT_INVOICE.getType());
        stub.setCreateBy(outputInvoice.getCreateBy());
        stub.setCreateTime(outputInvoice.getCreateTime());
    }

    @Transactional(rollbackFor = Exception.class)
    public void syncHistoryInvoiceData() {
        log.info("开始处理历史发票数据");

        List<FmsConfirmedInvoiceInfo> confirmedInvoiceInfos = confirmedInvoiceInfoMapper.getConfirmedInvoiceInfoNoTenant();

        Set<String> md5CodeSet = new HashSet<>();
        if (CollUtil.isNotEmpty(confirmedInvoiceInfos)) {
            // ------- 进项票处理 -------
            log.info("开始处理历史进项票数据");
            List<FmsConfirmedInvoiceInfo> inputInvoiceInfos = confirmedInvoiceInfos.stream()
                    .filter(confirmedInvoiceInfo ->
                            Objects.equals(confirmedInvoiceInfo.getInvoiceType(), BizSourceBillTypeEnum.INPUT_INVOICE.getValue()))
                    .collect(Collectors.toList());
            syncInputInvoiceStubs(inputInvoiceInfos, md5CodeSet);
            // ------- 销项票处理 -------
            log.info("开始处理历史销项票数据");
            List<FmsConfirmedInvoiceInfo> outputInvoiceInfos = confirmedInvoiceInfos.stream()
                    .filter(confirmedInvoiceInfo ->
                            Objects.equals(confirmedInvoiceInfo.getInvoiceType(), BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue()))
                    .collect(Collectors.toList());
            syncOutputInvoiceStubs(outputInvoiceInfos, md5CodeSet);
        }
        // ------- 已完成差旅处理 -------
        log.info("开始处理历史差旅数据");
        syncTravelExpenseStubs();
        log.info("历史发票数据同步完成");
    }

    /**
     * 同步差旅报销单的发票存根
     */
    private void syncTravelExpenseStubs() {
        log.info("开始同步差旅报销单发票存根");

        // 1. 查询所有已完成的差旅数据(跨租户)
        List<FmsExpenseApply> completedTravelApplies = expenseApplyMapper.selectAllExpenseApplyNoTenant();
        if (CollUtil.isEmpty(completedTravelApplies)) {
            log.info("未找到已完成的差旅报销单");
            return;
        }

        // 过滤出差旅报销单类型
        completedTravelApplies = completedTravelApplies.stream()
                .filter(apply -> Objects.equals(apply.getBillType(),
                        BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())
                        && Objects.equals(apply.getApplyStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .collect(Collectors.toList());

        if (CollUtil.isEmpty(completedTravelApplies)) {
            log.info("未找到差旅报销单类型数据");
            return;
        }

        log.info("找到{}个已完成的差旅报销单", completedTravelApplies.size());

        // 2. 查询所有差旅行程明细的发票附件
        List<Long> applyIds = completedTravelApplies.stream()
                .map(FmsExpenseApply::getApplyId)
                .collect(Collectors.toList());
        Map<Long, FmsExpenseApply> applyMap = completedTravelApplies.stream()
                .collect(Collectors.toMap(FmsExpenseApply::getApplyId, Function.identity()));
        List<FmsExpenseApplyTravelItem> travelItems = expenseApplyTravelItemMapper.selectAllExpenseItemNoTenant(applyIds);

        if (CollUtil.isEmpty(travelItems)) {
            log.info("未找到差旅行程明细");
            return;
        }
        Map<Long, FmsExpenseApplyTravelItem> travelItemMap = travelItems.stream()
                .collect(Collectors.toMap(FmsExpenseApplyTravelItem::getItemId, Function.identity(), (v1, v2) -> v1));
        // 3. 收集所有附件并识别发票信息
        List<BizFileResp> bizFileResps = fileRelatedSearchService.queryFileRespByObj(travelItems.stream()
                        .map(FmsExpenseApplyTravelItem::getItemId).collect(Collectors.toList()),
                FileObjTypeEnum.TRAVEL_EXPENSE_APPLY_INVOICE.getObjType());
        if (CollUtil.isEmpty(bizFileResps)) {
            log.info("未找到差旅行程明细的发票附件");
            return;
        }
        Map<String, BizFileResp> fileRespMap = bizFileResps.stream()
                .collect(Collectors.toMap(f -> f.getOrgId() + "" + f.getFileId(), Function.identity(),
                        (f1, f2) -> {
                            if (f1.getCreateTime().getTime() < f2.getCreateTime().getTime()) {
                                return f1;
                            }
                            return f2;
                        }));
        // 查询已有发票存根号码
        List<FmsInvoiceStub> existStubs = baseMapper.selectAllStubNoTenant();
        Set<String> existInvoiceNums = existStubs.stream().filter(s ->
                        CharSequenceUtil.isNotBlank(s.getInvoiceNum()))
                .map(s -> s.getInvoiceNum() + s.getOrgId())
                .collect(Collectors.toSet());
        Set<String> existMd5s = existStubs.stream().filter(s -> s.getInvoiceFileMd5() != null)
                .map(s -> s.getInvoiceFileMd5() + s.getOrgId()).collect(Collectors.toSet());
        List<FmsInvoiceStub> stubsToSave = new ArrayList<>();
        List<SysFileRelated> fileRelatedsToSave = new ArrayList<>();
        Date date = new Date();
        for (Map.Entry<String, BizFileResp> entry : fileRespMap.entrySet()) {
            log.info("正在处理获取到的发票信息：{}", entry.getKey());
            BizFileResp fileResp = entry.getValue();
            if (Objects.isNull(fileResp)) {
                continue;
            }
            // 识别发票信息
            FmsInvoiceStub stub = scanTravelInvoiceFiles(fileResp);
            // 去重检查: 同一个发票号码认为是一个发票
            if (CharSequenceUtil.isNotBlank(stub.getInvoiceNum()) && existInvoiceNums.contains(stub.getInvoiceNum().trim() + stub.getOrgId())) {
                log.info("发票已存在,跳过: invoiceNum={}, orgId={}",
                        stub.getInvoiceNum(), stub.getOrgId());
                continue;
            }
            if (existMd5s.contains(stub.getInvoiceFileMd5() + stub.getOrgId())) {
                log.info("发票已同步,跳过: invoiceNum={}, md5={}",
                        stub.getInvoiceNum(), stub.getInvoiceFileMd5());
                continue;
            }
            FmsExpenseApplyTravelItem travelItem = travelItemMap.get(fileResp.getObjId());
            FmsExpenseApply apply = applyMap.get(travelItem.getApplyId());
            // 4. 将发票信息转化成存根信息
            Long stubId = IdWorker.getId();
            stub.setInvoiceStubId(stubId);
            stub.setInvoiceType(1);
            stub.setOrgId(apply.getOrgId());
            stub.setTenantId(apply.getTenantId());
            stub.setSourceBillId(apply.getApplyId());
            stub.setSourceBillCode(apply.getApplyCode());
            stub.setSourceBizType(FmsSourceBizTypeEnum.TRAVEL_EXPENSE.getType());
            stub.setCreateBy(apply.getCreateBy());
            stub.setCreateTime(apply.getCreateTime());

            // 初始化核销字段
            stub.setWrittenOffAmount(BigDecimal.ZERO);
            stub.setUnwrittenOffAmount(stub.getTotalAmount());
            stub.setWriteOffStatus(FmsWriteOffStatusEnum.NOT_WRITTEN_OFF.getStatus());
            stub.setRedReversedAmount(BigDecimal.ZERO);

            stubsToSave.add(stub);

            // 5. 附件复制到存根信息中
            if (fileResp.getFileId() != null) {
                SysFileRelated fileRelated = new SysFileRelated();
                BeanUtil.copyProperties(fileResp, fileRelated);
                fileRelated.setRelatedId(IdWorker.getId());
                fileRelated.setObjId(stubId);
                fileRelated.setObjType(FileObjTypeEnum.INVOICE_STUB.getObjType());
                fileRelated.setBizType(FileObjTypeEnum.INVOICE_STUB.getObjType());
                fileRelated.setCreateBy(apply.getCreateBy());
                fileRelated.setCreateTime(date);
                fileRelatedsToSave.add(fileRelated);
            }

        }

        // 6. 批量保存存根和附件关联
        batchSaveStubData(stubsToSave, fileRelatedsToSave, null, "差旅");
    }

    private static @NonNull FmsInvoiceStubWriteOffDetail buildInPutInvoiceWriteOffDetail(FmsOutputInvoiceInfo info,
                                                                                         Long stubId,
                                                                                         FmsInputInvoiceOld invoice,
                                                                                         FmsInvoiceStubWriteOffSourceOrderVo relationOrder,
                                                                                         Integer status) {
        FmsInvoiceStubWriteOffDetail writeOffDetail = new FmsInvoiceStubWriteOffDetail();
        writeOffDetail.setInvoiceStubId(stubId);
        writeOffDetail.setSourceInvoiceType(1);
        writeOffDetail.setSourceInvoiceId(invoice.getInvoiceId());
        writeOffDetail.setSourceInvoiceCode(invoice.getBillCode());
        writeOffDetail.setSourceOrderId(relationOrder.getSourceOrderId());
        writeOffDetail.setSourceOrderCode(relationOrder.getSourceOrderCode());
        writeOffDetail.setSourceOrderType(relationOrder.getSourceOrderType());
        writeOffDetail.setSourcePreparedBy(relationOrder.getSourcePreparedBy());
        writeOffDetail.setSourcePreparedName(relationOrder.getSourcePreparedName());
        writeOffDetail.setSourceAmount(relationOrder.getSourceAmount());
        writeOffDetail.setCurrencyType(relationOrder.getCurrencyType());
        writeOffDetail.setWriteOffAmount(info.getWrittenOffAmount());
        writeOffDetail.setIdempotentKey(String.format("%d%d%d%d", 1, stubId, invoice.getInvoiceId(), relationOrder.getSourceOrderId()));
        writeOffDetail.setStatus(status);
        writeOffDetail.setOrgId(invoice.getOrgId());
        writeOffDetail.setTenantId(invoice.getTenantId());
        writeOffDetail.setWriteOffDate(invoice.getUpdateTime());
        return writeOffDetail;
    }

    private static @NonNull FmsInvoiceStubWriteOffDetail buildOutPutInvoiceWriteOffDetail(FmsOutputInvoiceInfo info,
                                                                                          Set<String> redOrder,
                                                                                          Long stubId,
                                                                                          FmsOutputInvoice invoice,
                                                                                          FmsOutputInvoiceRelationOrder relationOrder,
                                                                                          List<FmsInvoiceStubWriteOffDetail> writeOffDetailsToSave) {
        FmsInvoiceStubWriteOffDetail writeOffDetail = new FmsInvoiceStubWriteOffDetail();
        Integer status = redOrder.contains(info.getInvoiceId() + ":" + info.getSourceOrderId()) ? 2 : 1;
        writeOffDetail.setInvoiceStubId(stubId);
        writeOffDetail.setSourceInvoiceType(2);
        writeOffDetail.setSourceInvoiceId(invoice.getInvoiceId());
        writeOffDetail.setSourceInvoiceCode(invoice.getInvoiceCode());
        writeOffDetail.setSourceOrderId(relationOrder.getOrderId());
        writeOffDetail.setSourceOrderCode(relationOrder.getOrderCode());
        writeOffDetail.setSourceOrderType(relationOrder.getOrderType());
        writeOffDetail.setSourcePreparedBy(relationOrder.getPreparedBy());
        writeOffDetail.setSourcePreparedName(relationOrder.getPreparedName());
        writeOffDetail.setSourceAmount(relationOrder.getTotalOrderAmount());
        writeOffDetail.setCurrencyType(relationOrder.getCurrencyType());
        writeOffDetail.setWriteOffAmount(info.getWrittenOffAmount());
        writeOffDetail.setIdempotentKey(String.format("%d%d%d%d", 2, stubId, invoice.getInvoiceId(), info.getSourceOrderId()));
        writeOffDetail.setStatus(status);
        writeOffDetail.setOrgId(invoice.getOrgId());
        writeOffDetail.setTenantId(invoice.getTenantId());
        writeOffDetail.setWriteOffDate(invoice.getUpdateTime());
        writeOffDetailsToSave.add(writeOffDetail);
        return writeOffDetail;
    }

    /**
     * 同步进项发票的发票存根
     */
    private void syncInputInvoiceStubs(List<FmsConfirmedInvoiceInfo> confirmedInvoiceInfoList, Set<String> md5CodeSet) {
        log.info("开始同步进项发票存根");
        if (CollUtil.isEmpty(confirmedInvoiceInfoList)) {
            log.info("未找到进项发票的发票信息");
            return;
        }
        // 1. 查询进项票的发票信息
        Map<String, FmsConfirmedInvoiceInfo> confirmedInvoiceInfoMap = confirmedInvoiceInfoList.stream()
                .collect(Collectors.toMap(c -> c.getOrgId() + ":" + c.getInvoiceNum().trim(), Function.identity(), (v1, v2) -> v1));
        List<FmsOutputInvoiceInfo> invoiceInfos = outputInvoiceInfoMapper.getInvoiceInfoNoTenant();
        if (CollUtil.isEmpty(invoiceInfos)) {
            log.info("未找到进项发票的发票信息");
            return;
        }
        // 2. 查询进项票的发票信息、关联单据
        Map<String, List<FmsOutputInvoiceInfo>> invoiceInfoMap = invoiceInfos.stream()
                .filter(c -> Objects.equals(c.getInvoiceSource(), BizSourceBillTypeEnum.INPUT_INVOICE.getValue())
                        && confirmedInvoiceInfoMap.containsKey(c.getOrgId() + ":" + c.getInvoiceNum().trim()))
                .collect(Collectors.groupingBy(c -> c.getOrgId() + ":" + c.getInvoiceNum().trim()));

        List<FmsInputInvoiceOld> invoiceList = inputInvoiceMapper.getOrdersNoTenant();
        if (CollUtil.isEmpty(invoiceList)) {
            log.info("未找到已完成的进项发票");
            return;
        }

        Map<Long, FmsInputInvoiceOld> invoiceMap = invoiceList.stream()
                .collect(Collectors.toMap(FmsInputInvoiceOld::getInvoiceId, Function.identity()));
        List<FmsInvoiceStubWriteOffSourceOrderVo> relationOrders = inputInvoiceRelationOrderService.querySourceOrderVo(invoiceMap.keySet().stream().toList());
        if (CollUtil.isEmpty(relationOrders)) {
            log.info("未找到进项发票的关联单据");
            return;
        }
        // 3. 查询所有已完成的进项票数据(跨租户)
        Map<String, FmsInvoiceStubWriteOffSourceOrderVo> relationOrderMap = relationOrders.stream()
                .collect(Collectors.toMap(c -> c.getSourceInvoiceId() + ":" + c.getSourceOrderId(),
                        Function.identity(), (v1, v2) -> v1));
        Map<Long, SysFileRelated> fileRelatedMap = fileRelatedSearchService.getFileRelatedIdMap(invoiceInfos.stream()
                .map(FmsOutputInvoiceInfo::getInvoiceFileId).toList());
        List<FmsInvoiceStub> stubsToSave = new ArrayList<>();
        List<SysFileRelated> fileRelatedsToSave = new ArrayList<>();
        List<FmsInvoiceStubWriteOffDetail> writeOffDetailsToSave = new ArrayList<>();
        Set<String> redOrder = new HashSet<>();
        Map<Long, List<FmsInvoiceStubWriteOffSourceOrderVo>> relationInvoiceIdMap = relationOrders.stream()
                .collect(Collectors.groupingBy(FmsInvoiceStubWriteOffSourceOrderVo::getSourceInvoiceId));
        invoiceMap.forEach((invoiceId, invoice) -> {
            if (Boolean.TRUE.equals(invoice.getIsRedBill())) {
                List<FmsInvoiceStubWriteOffSourceOrderVo> relationOrderList = relationInvoiceIdMap.get(invoiceId);
                for (FmsInvoiceStubWriteOffSourceOrderVo relationOrder : relationOrderList) {
                    redOrder.add(invoice.getFlushingSourceId() + ":" + relationOrder.getSourceOrderId());
                }
            }
        });
        for (Map.Entry<String, FmsConfirmedInvoiceInfo> entry : confirmedInvoiceInfoMap.entrySet()) {
            log.info("正在处理获取到的发票信息：{}", entry.getKey());
            FmsConfirmedInvoiceInfo confirmedInvoiceInfo = entry.getValue();
            List<FmsOutputInvoiceInfo> orgInvoiceInfos = invoiceInfoMap.get(confirmedInvoiceInfo.getOrgId() + ":" + confirmedInvoiceInfo.getInvoiceNum().trim());
            if (CollUtil.isEmpty(orgInvoiceInfos)) {
                log.info("未找到进项发票发票信息:{}", confirmedInvoiceInfo.getOrgId() + ":" + confirmedInvoiceInfo.getInvoiceNum().trim());
                continue;
            }
            FmsOutputInvoiceInfo firstInfo = orgInvoiceInfos.get(0);
            FmsInputInvoiceOld inputInvoice = invoiceMap.get(firstInfo.getInvoiceId());
            if (inputInvoice == null) {
                log.info("未找到进项发票:{}", firstInfo.getInvoiceId());
                throw new ServiceException(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS);
            }

            FmsInvoiceStub stub = new FmsInvoiceStub();
            Long stubId = IdWorker.getId();
            stub.setInvoiceStubId(stubId);
            // 3. 将发票信息转化成存根信息
            StubConvertExtra extra = new StubConvertExtra(null, null, inputInvoice.getBillCode(),
                    inputInvoice.getCreateBy(), inputInvoice.getCreateTime());
            convertStub(stub, confirmedInvoiceInfo, firstInfo, extra);
            // 附件复制
            if (firstInfo.getInvoiceFileId() != null && fileRelatedMap.containsKey(firstInfo.getInvoiceFileId())) {
                SysFileRelated stubFileRelated = buildStubFileRelated(fileRelatedMap.get(firstInfo.getInvoiceFileId()),
                        stubId, inputInvoice.getCreateBy(), new Date());
                if (!md5CodeSet.contains(confirmedInvoiceInfo.getTenantId() + ":" + confirmedInvoiceInfo.getOrgId() + ":" + stubFileRelated.getMd5Code())) {
                    stub.setInvoiceFileName(stubFileRelated.getFileName());
                    stub.setInvoiceFileMd5(stubFileRelated.getMd5Code());
                    stub.setInvoiceFileSuffix(stubFileRelated.getFileExt());
                    fileRelatedsToSave.add(stubFileRelated);
                    md5CodeSet.add(confirmedInvoiceInfo.getTenantId() + ":" + confirmedInvoiceInfo.getOrgId() + ":" + stubFileRelated.getMd5Code());
                }
            }
            BigDecimal writtenOffAmount = BigDecimal.ZERO;
            for (FmsOutputInvoiceInfo info : orgInvoiceInfos) {
                FmsInputInvoiceOld invoice = invoiceMap.get(info.getInvoiceId());
                if (invoice == null) {
                    log.info("未找到进项发票:{}", firstInfo.getInvoiceId());
                    throw new ServiceException(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS);
                }
                if (!Objects.equals(invoice.getBillStatus(), 3)) {
                    continue;
                }
                if (Boolean.TRUE.equals(invoice.getIsRedBill())) {
                    continue;
                }
                FmsInvoiceStubWriteOffSourceOrderVo relationOrder = relationOrderMap.get(info.getInvoiceId() + ":" + info.getSourceOrderId());
                if (relationOrder == null) {
                    log.info("未找到关联单据:{}", info.getInvoiceId() + ":" + info.getSourceOrderId());
                    throw new ServiceException(FmsErrorCode.E70865);
                }
                // 4. 根据已完成的进项票以及源单id+发票号码分组,保存核销记录
                Integer status = redOrder.contains(info.getInvoiceId() + ":" + info.getSourceOrderId()) ? 2 : 1;
                FmsInvoiceStubWriteOffDetail writeOffDetail = buildInPutInvoiceWriteOffDetail(info, stubId, invoice, relationOrder, status);
                if (writeOffDetail.getStatus() == 1) {
                    writtenOffAmount = writtenOffAmount.add(writeOffDetail.getWriteOffAmount());
                }
                writeOffDetailsToSave.add(writeOffDetail);
            }
            // 计算已核销金额（汇总所有明细的 writtenOffAmount）
            stub.setWrittenOffAmount(writtenOffAmount);
            stub.setRedReversedAmount(BigDecimal.ZERO);
            // 统一重算未核销金额与核销状态
            recalcWriteOffFields(stub);
            stubsToSave.add(stub);
        }
        // 5. 批量保存
        batchSaveStubData(stubsToSave, fileRelatedsToSave, writeOffDetailsToSave, "进项");
    }

    /**
     * 同步销项发票的发票存根（含核销明细）
     */
    private void syncOutputInvoiceStubs(List<FmsConfirmedInvoiceInfo> confirmedInvoiceInfoList, Set<String> md5CodeSet) {
        log.info("开始同步销项发票存根");
        if (CollUtil.isEmpty(confirmedInvoiceInfoList)) {
            log.info("未找到销项发票的确认信息");
            return;
        }
        // 1. 构建 confirmedInvoiceInfo 索引（key=orgId+invoiceNum）
        Map<String, FmsConfirmedInvoiceInfo> confirmedInvoiceInfoMap = confirmedInvoiceInfoList.stream()
                .collect(Collectors.toMap(c -> c.getOrgId() + ":" + c.getInvoiceNum().trim(), Function.identity(),
                        (v1, v2) -> v1
                ));
        // 2. 查询所有发票信息（销项和进项共用 FmsOutputInvoiceInfo 表）
        List<FmsOutputInvoiceInfo> invoiceInfos = outputInvoiceInfoMapper.getInvoiceInfoNoTenant();
        if (CollUtil.isEmpty(invoiceInfos)) {
            log.info("未找到销项发票信息");
            return;
        }
        // 只保留销项来源，按 orgId+invoiceNum 分组
        Map<String, List<FmsOutputInvoiceInfo>> invoiceInfoMap = invoiceInfos.stream()
                .filter(info -> Objects.equals(info.getInvoiceSource(), BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue()))
                .collect(Collectors.groupingBy(c -> c.getOrgId() + ":" + c.getInvoiceNum().trim()));
        List<FmsOutputInvoiceRelationOrder> relationOrders = outputInvoiceMapper.getRelatedOrdersNoTenant();
        if (CollUtil.isEmpty(relationOrders)) {
            log.info("未找到销项发票的关联单据");
            return;
        }
        // 3. 查询所有已完成的销项票数据(跨租户)
        Map<String, FmsOutputInvoiceRelationOrder> relationOrderMap = relationOrders.stream()
                .collect(Collectors.toMap(c -> c.getInvoiceId() + ":" + c.getOrderId(), Function.identity()));
        // 3. 查询已完成的销项票主表数据
        List<FmsOutputInvoice> completedOutputInvoices = outputInvoiceMapper.getOrderNoTenant();
        if (CollUtil.isEmpty(completedOutputInvoices)) {
            log.info("未找到已完成的销项发票");
            return;
        }
        Map<Long, FmsOutputInvoice> outputInvoiceMap = completedOutputInvoices.stream()
                .collect(Collectors.toMap(FmsOutputInvoice::getInvoiceId, Function.identity()));
        // 4. 查询已有存根去重
        List<FmsInvoiceStub> existStubs = baseMapper.selectAllStubNoTenant();
        Set<String> existStubKeys = existStubs.stream()
                .map(s -> s.getOrgId() + ":" + s.getInvoiceNum().trim())
                .collect(Collectors.toSet());
        Map<Long, SysFileRelated> fileRelatedMap = fileRelatedSearchService
                .getFileRelatedIdMap(invoiceInfos.stream().map(FmsOutputInvoiceInfo::getInvoiceFileId).toList());
        Map<Long, String> orgNameMap = sysOrganizationService.queryOrgNameMap();
        List<FmsInvoiceStub> stubsToSave = new ArrayList<>();
        List<SysFileRelated> fileRelatedsToSave = new ArrayList<>();
        List<FmsInvoiceStubWriteOffDetail> writeOffDetailsToSave = new ArrayList<>();
        Set<String> redOrder = new HashSet<>();
        // todo jzc 此处销项发票变更关联内容，需要重新梳理编写逻辑
        Map<Long, List<FmsOutputInvoiceRelationOrder>> relationInvoiceIdMap = relationOrders.stream()
                .collect(Collectors.groupingBy(c -> c.getInvoiceId()));
//        outputInvoiceMap.forEach((invoiceId, invoice) -> {
//            if (Boolean.TRUE.equals(invoice.getIsRedBill())) {
//                List<FmsOutputInvoiceRelationOrder> relationOrderList = relationInvoiceIdMap.get(invoiceId);
//                for (FmsOutputInvoiceRelationOrder relationOrder : relationOrderList) {
//                    redOrder.add(invoice.getFlushingSourceId() + ":" + relationOrder.getOrderId());
//                }
//            }
//        });
        for (Map.Entry<String, FmsConfirmedInvoiceInfo> entry : confirmedInvoiceInfoMap.entrySet()) {
            log.info("正在处理获取到的发票信息：{}", entry.getKey());
            FmsConfirmedInvoiceInfo confirmedInvoiceInfo = entry.getValue();
            String stubKey = confirmedInvoiceInfo.getOrgId() + ":" + confirmedInvoiceInfo.getInvoiceNum().trim();
            // 去重：已存在则跳过
            if (existStubKeys.contains(stubKey)) {
                log.info("销项发票存根已存在，跳过: invoiceNum={}, orgId={}", confirmedInvoiceInfo.getInvoiceNum().trim(), confirmedInvoiceInfo.getOrgId());
                continue;
            }
            // 查找该发票号下的所有发票信息明细
            List<FmsOutputInvoiceInfo> orgInvoiceInfos = invoiceInfoMap.get(stubKey);
            if (CollUtil.isEmpty(orgInvoiceInfos)) {
                log.info("未找销项发票发票信息:{}", confirmedInvoiceInfo.getOrgId() + ":" + confirmedInvoiceInfo.getInvoiceNum().trim());
                continue;
            }
            // 取第一条获取主表ID，所有明细应属于同一主表
            FmsOutputInvoiceInfo firstInfo = orgInvoiceInfos.get(0);
            FmsOutputInvoice outputInvoice = outputInvoiceMap.get(firstInfo.getInvoiceId());
            if (outputInvoice == null) {
                log.info("未找到销项发票:{}", firstInfo.getInvoiceId());
                throw new ServiceException(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS);
            }
            Long stubId = IdWorker.getId();
            FmsInvoiceStub stub = new FmsInvoiceStub();
            stub.setInvoiceStubId(stubId);
            convertOutputStub(stub, confirmedInvoiceInfo, firstInfo, outputInvoice, orgNameMap.get(confirmedInvoiceInfo.getOrgId()));
            // 附件复制
            if (firstInfo.getInvoiceFileId() != null && fileRelatedMap.containsKey(firstInfo.getInvoiceFileId())) {
                SysFileRelated stubFileRelated = buildStubFileRelated(fileRelatedMap.get(firstInfo.getInvoiceFileId()),
                        stubId, outputInvoice.getCreateBy(), new Date());
                if (!md5CodeSet.contains(confirmedInvoiceInfo.getTenantId() + ":" + confirmedInvoiceInfo.getOrgId() + ":" + stubFileRelated.getMd5Code())) {
                    stub.setInvoiceFileName(stubFileRelated.getFileName());
                    stub.setInvoiceFileMd5(stubFileRelated.getMd5Code());
                    stub.setInvoiceFileSuffix(stubFileRelated.getFileExt());
                    fileRelatedsToSave.add(stubFileRelated);
                    md5CodeSet.add(confirmedInvoiceInfo.getTenantId() + ":" + confirmedInvoiceInfo.getOrgId() + ":" + stubFileRelated.getMd5Code());
                }
            }
            BigDecimal writtenOffAmount = BigDecimal.ZERO;
            // 构建核销明细（按源单维度，每条源单一条记录）
            for (FmsOutputInvoiceInfo info : orgInvoiceInfos) {
                if (info.getSourceOrderId() == null) {
                    continue; // 无关联源单则跳过
                }
                FmsOutputInvoice invoice = outputInvoiceMap.get(info.getInvoiceId());
                if (invoice == null) {
                    log.info("未找到销项发票:{}", info.getInvoiceId());
                    throw new ServiceException(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS);
                }
//                if (Boolean.TRUE.equals(invoice.getIsRedBill())) {
//                    continue;
//                }
//                if (!Objects.equals(invoice.getBillStatus(), 3)) {
//                    continue;
//                }
                FmsOutputInvoiceRelationOrder relationOrder = relationOrderMap.get(info.getInvoiceId() + ":" + info.getSourceOrderId());
                FmsInvoiceStubWriteOffDetail writeOffDetail = buildOutPutInvoiceWriteOffDetail(info, redOrder, stubId, invoice, relationOrder, writeOffDetailsToSave);
                if (writeOffDetail.getStatus() == 1) {
                    writtenOffAmount = writtenOffAmount.add(writeOffDetail.getWriteOffAmount());
                }
            }
            // 计算已核销金额（汇总所有明细的 writtenOffAmount）
            stub.setWrittenOffAmount(writtenOffAmount);
            stub.setRedReversedAmount(BigDecimal.ZERO);
            // 统一重算未核销金额与核销状态
            recalcWriteOffFields(stub);
            stubsToSave.add(stub);
            existStubKeys.add(stubKey);
        }
        // 5. 统一批量落库
        batchSaveStubData(stubsToSave, fileRelatedsToSave, writeOffDetailsToSave, "销项");
    }

    /**
     * 构建发票存根的文件关联对象
     */
    private SysFileRelated buildStubFileRelated(SysFileRelated sysFileRelated, Long stubId, Long createBy, Date createTime) {
        SysFileRelated fileRelated = BeanUtil.copyProperties(sysFileRelated, SysFileRelated.class);
        fileRelated.setRelatedId(IdWorker.getId());
        fileRelated.setObjId(stubId);
        fileRelated.setObjType(FileObjTypeEnum.INVOICE_STUB.getObjType());
        fileRelated.setBizType(FileObjTypeEnum.INVOICE_STUB.getObjType());
        fileRelated.setCreateBy(createBy);
        fileRelated.setCreateTime(createTime);
        return fileRelated;
    }

    /**
     * 批量保存存根相关数据（存根、附件、核销明细）
     * 按2000条分片批量插入，避免单SQL过长
     */
    private void batchSaveStubData(List<FmsInvoiceStub> stubs,
                                   List<SysFileRelated> fileRelateds,
                                   List<FmsInvoiceStubWriteOffDetail> writeOffDetails,
                                   String bizType) {
        // 1. 存根表分片插入
        if (CollUtil.isNotEmpty(stubs)) {
            // 统一预处理版本号，仅遍历一次
            stubs.forEach(stub -> stub.setVersion(1));
            if (stubs.size() > BATCH_INSERT_SIZE) {
                // 按批次分片
                List<List<FmsInvoiceStub>> batches = CollUtil.split(stubs, BATCH_INSERT_SIZE);
                for (List<FmsInvoiceStub> batch : batches) {
                    log.info("存根持久化，第{}批次", batches.indexOf(batch) + 1);
                    baseMapper.insertBatchAllColumn(batch);
                }
            } else {
                baseMapper.insertBatchAllColumn(stubs);
            }
            log.info("{}发票存根保存成功,数量: {}", bizType, stubs.size());
        }

        // 2. 文件关联表分片插入
        if (CollUtil.isNotEmpty(fileRelateds)) {
            if (fileRelateds.size() > BATCH_INSERT_SIZE) {
                List<List<SysFileRelated>> batches = CollUtil.split(fileRelateds, BATCH_INSERT_SIZE);
                for (List<SysFileRelated> batch : batches) {
                    log.info("文件关联持久化，第{}批次", batches.indexOf(batch) + 1);
                    sysFileRelatedService.getBaseMapper().insertBatch(batch);
                }
            } else {
                sysFileRelatedService.getBaseMapper().insertBatch(fileRelateds);
            }
            log.info("{}发票附件关联保存成功,数量: {}", bizType, fileRelateds.size());
        }

        // 3. 核销明细表分片插入
        if (CollUtil.isNotEmpty(writeOffDetails)) {
            if (writeOffDetails.size() > BATCH_INSERT_SIZE) {
                List<List<FmsInvoiceStubWriteOffDetail>> batches = CollUtil.split(writeOffDetails, BATCH_INSERT_SIZE);
                for (List<FmsInvoiceStubWriteOffDetail> batch : batches) {
                    log.info("发票核销明细持久化，第{}批次", batches.indexOf(batch) + 1);
                    invoiceStubWriteOffDetailService.getBaseMapper().insertBatchAllColumn(batch);
                }
            } else {
                invoiceStubWriteOffDetailService.getBaseMapper().insertBatchAllColumn(writeOffDetails);
            }
            log.info("{}发票核销记录保存成功,数量: {}", bizType, writeOffDetails.size());
        }
    }

    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<FmsInvoiceStub> manages = this.list(new LambdaQueryWrapper<FmsInvoiceStub>()
                .in(FmsInvoiceStub::getInvoiceStubId, ids));
        for (FmsInvoiceStub info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getInvoiceCode());
            model.setObjId(info.getInvoiceStubId());
            codes.add(model);
        }
        return codes;
    }

    public List<FmsOutputInvoiceStubViewVo> getRelInvoiceStubBySaleOrderId(Long invoiceId, Integer invoiceOrderType, Long saleOrderId, Integer saleOrderType, Integer source) {
        List<FmsOutputInvoiceStubViewVo> relInvoiceStub = invoiceStubWriteOffDetailService.getRelInvoiceStubBySaleOrderId(invoiceId, invoiceOrderType, saleOrderId, saleOrderType, source);
        Map<Long, List<BizFileResp>> fileVoMap = fileRelatedSearchService
                .getFullFileMapByObjId(relInvoiceStub.stream().map(FmsOutputInvoiceStubViewVo::getInvoiceStubId).toList(),
                        FileObjTypeEnum.INVOICE_STUB.getObjType());
        if (CollUtil.isNotEmpty(fileVoMap)) {
            relInvoiceStub.forEach(r -> r.setFileResp(fileVoMap.get(r.getInvoiceStubId())));
        }
        return relInvoiceStub;
    }

    public List<FmsOutputInvoiceStubViewVo> getRelInvoiceStubForSaleTrace(Integer invoiceOrderType, Long saleOrderId, Integer saleOrderType) {
        List<FmsOutputInvoiceStubViewVo> relInvoiceStub = invoiceStubWriteOffDetailService.getRelInvoiceStubForSaleTrace(invoiceOrderType, saleOrderId, saleOrderType);
        Map<Long, List<BizFileResp>> fileVoMap = fileRelatedSearchService
                .getFullFileMapByObjId(relInvoiceStub.stream().map(FmsOutputInvoiceStubViewVo::getInvoiceStubId).toList(),
                        FileObjTypeEnum.INVOICE_STUB.getObjType());
        if (CollUtil.isNotEmpty(fileVoMap)) {
            relInvoiceStub.forEach(r -> r.setFileResp(fileVoMap.get(r.getInvoiceStubId())));
        }
        return relInvoiceStub;
    }

    public List<FmsOutputInvoiceStubEditVo> getRelInvoiceStubForEdit(List<FmsOutputInvoice> fmsOutputInvoices, Integer invoiceOrderType, Long orgId) {
        if (CollUtil.isEmpty(fmsOutputInvoices)) {
            return Collections.emptyList();
        }
        List<FmsOutputInvoiceStubFlatDTO> relInvoiceStub = invoiceStubWriteOffDetailService.getRelInvoiceStubForEdit(fmsOutputInvoices, invoiceOrderType, orgId);
        if (CollUtil.isEmpty(relInvoiceStub)) {
            return Collections.emptyList();
        }

        // 去重，提取唯一存根ID给附件查询
        List<Long> uniqueStubIds = relInvoiceStub.stream()
                .map(FmsOutputInvoiceStubFlatDTO::getInvoiceStubId)
                .distinct()
                .toList();
        Map<Long, List<BizFileResp>> fileVoMap = fileRelatedSearchService
                .getFullFileMapByObjId(uniqueStubIds, FileObjTypeEnum.INVOICE_STUB.getObjType());
        // 按存根ID分组
        Map<Long, List<FmsOutputInvoiceStubFlatDTO>> groupByStubId = relInvoiceStub.stream()
                .collect(Collectors.groupingBy(FmsOutputInvoiceStubFlatDTO::getInvoiceStubId));
        List<FmsOutputInvoiceStubEditVo> stubEditVoList = new ArrayList<>();
        for (Map.Entry<Long, List<FmsOutputInvoiceStubFlatDTO>> entry : groupByStubId.entrySet()) {
            List<FmsOutputInvoiceStubFlatDTO> groupRows = entry.getValue();
            // 防御，INNER JOIN场景理论不会进入
            if (CollUtil.isEmpty(groupRows)) {
                continue;
            }
            // 取第一行提取存根主数据
            FmsOutputInvoiceStubFlatDTO firstRow = groupRows.get(0);

            FmsOutputInvoiceStubEditVo vo = new FmsOutputInvoiceStubEditVo();
            BeanUtil.copyProperties(firstRow, vo);
            // 没有附件返回null
            vo.setFileResp(fileVoMap.getOrDefault(firstRow.getInvoiceStubId(), null));

            // 组装子明细列表
            List<FmsOutputInvoiceStubEditVo.FmsInvoiceStubWriteOffItem> itemList = groupRows.stream()
                    .map(row -> {
                        FmsOutputInvoiceStubEditVo.FmsInvoiceStubWriteOffItem item = new FmsOutputInvoiceStubEditVo.FmsInvoiceStubWriteOffItem();
                        BeanUtil.copyProperties(row, item);
                        return item;
                    })
                    .collect(Collectors.toList());

            vo.setWriteOffSaveDTOs(itemList);
            stubEditVoList.add(vo);
        }
        return stubEditVoList;
    }

    public Integer getOutputUsableInvoiceStubCount() {
        List<FmsInvoiceStub> fmsInvoiceStubs = baseMapper.selectList(new LambdaQueryWrapper<FmsInvoiceStub>()
                .eq(FmsInvoiceStub::getInvoiceType, 2)
                .ge(FmsInvoiceStub::getUnwrittenOffAmount, 0.01));
        return fmsInvoiceStubs.size();
    }

    public Integer getInputUsableInvoiceStubCount() {
        List<FmsInvoiceStub> fmsInvoiceStubs = baseMapper.selectList(new LambdaQueryWrapper<FmsInvoiceStub>()
                .eq(FmsInvoiceStub::getInvoiceType, 1)
                .ge(FmsInvoiceStub::getUnwrittenOffAmount, 0.01));
        return fmsInvoiceStubs.size();
    }

    /**
     * 进项发票编辑详情-查询关联的发票存根（含核销明细、发票原件附件）
     *
     * @param fmsInputInvoices 进项发票列表
     * @param invoiceOrderType 发票单据类型
     * @param orgId            组织id
     * @return 发票存根列表
     */
    public List<FmsInputInvoiceStubEditVo> getRelInvoiceStubForEditForInput(List<FmsInputInvoice> fmsInputInvoices, Integer invoiceOrderType, Long orgId) {
        if (CollUtil.isEmpty(fmsInputInvoices)) {
            return Collections.emptyList();
        }
        List<FmsOutputInvoiceStubFlatDTO> relInvoiceStub = invoiceStubWriteOffDetailService.getRelInvoiceStubForEditForInput(fmsInputInvoices, invoiceOrderType, orgId);
        if (CollUtil.isEmpty(relInvoiceStub)) {
            return Collections.emptyList();
        }

        // 去重，提取唯一存根ID给附件查询
        List<Long> uniqueStubIds = relInvoiceStub.stream()
                .map(FmsOutputInvoiceStubFlatDTO::getInvoiceStubId)
                .distinct()
                .toList();
        Map<Long, List<BizFileResp>> fileVoMap = fileRelatedSearchService
                .getFullFileMapByObjId(uniqueStubIds, FileObjTypeEnum.INVOICE_STUB.getObjType());
        // 按存根ID分组
        Map<Long, List<FmsOutputInvoiceStubFlatDTO>> groupByStubId = relInvoiceStub.stream()
                .collect(Collectors.groupingBy(FmsOutputInvoiceStubFlatDTO::getInvoiceStubId));
        List<FmsInputInvoiceStubEditVo> stubEditVoList = new ArrayList<>();
        for (Map.Entry<Long, List<FmsOutputInvoiceStubFlatDTO>> entry : groupByStubId.entrySet()) {
            List<FmsOutputInvoiceStubFlatDTO> groupRows = entry.getValue();
            // 防御，INNER JOIN场景理论不会进入
            if (CollUtil.isEmpty(groupRows)) {
                continue;
            }
            // 取第一行提取存根主数据
            FmsOutputInvoiceStubFlatDTO firstRow = groupRows.get(0);

            FmsInputInvoiceStubEditVo vo = new FmsInputInvoiceStubEditVo();
            BeanUtil.copyProperties(firstRow, vo);
            // 没有附件返回null
            vo.setFileResp(fileVoMap.getOrDefault(firstRow.getInvoiceStubId(), null));

            // 组装子明细列表
            List<FmsInputInvoiceStubEditVo.FmsInvoiceStubWriteOffItem> itemList = groupRows.stream()
                    .map(row -> {
                        FmsInputInvoiceStubEditVo.FmsInvoiceStubWriteOffItem item = new FmsInputInvoiceStubEditVo.FmsInvoiceStubWriteOffItem();
                        BeanUtil.copyProperties(row, item);
                        return item;
                    })
                    .collect(Collectors.toList());

            vo.setWriteOffSaveDTOs(itemList);
            stubEditVoList.add(vo);
        }
        return stubEditVoList;
    }

    public Page<FmsInvoiceStubSelectRespVo> getUsableInvoiceStubPage(Page<FmsInvoiceStubSelectRespVo> page, FmsInvoiceStubSelectQueryVo queryVo) {
        Page<FmsInvoiceStubSelectRespVo> invoiceStubPage = baseMapper.getUsableInvoiceStubPage(page, queryVo);
        if (CollUtil.isNotEmpty(invoiceStubPage.getRecords())) {
            List<FmsInvoiceStubSelectRespVo> records = invoiceStubPage.getRecords();
            Map<Long, List<BizFileResp>> fileVoMap = fileRelatedSearchService
                    .getFullFileMapByObjId(records.stream().map(FmsInvoiceStubSelectRespVo::getInvoiceStubId).toList(),
                            FileObjTypeEnum.INVOICE_STUB.getObjType());
            if (CollUtil.isNotEmpty(fileVoMap)) {
                records.forEach(r -> r.setFileResp(fileVoMap.get(r.getInvoiceStubId())));
            }
        }
        return invoiceStubPage;
    }

    /**
     * 进项发票-可选择发票存根分页（invoice_type=1，未核销金额>0），并填充发票原件附件
     *
     * @param page    分页对象
     * @param queryVo 筛选条件
     * @return 分页结果
     */
    public Page<FmsInvoiceStubSelectRespVo> getUsableInputInvoiceStubPage(Page<FmsInvoiceStubSelectRespVo> page, FmsInvoiceStubInputSelectQueryVo queryVo) {
        Page<FmsInvoiceStubSelectRespVo> invoiceStubPage = baseMapper.getUsableInputInvoiceStubPage(page, queryVo);
        if (CollUtil.isNotEmpty(invoiceStubPage.getRecords())) {
            List<FmsInvoiceStubSelectRespVo> records = invoiceStubPage.getRecords();
            Map<Long, List<BizFileResp>> fileVoMap = fileRelatedSearchService
                    .getFullFileMapByObjId(records.stream().map(FmsInvoiceStubSelectRespVo::getInvoiceStubId).toList(),
                            FileObjTypeEnum.INVOICE_STUB.getObjType());
            if (CollUtil.isNotEmpty(fileVoMap)) {
                records.forEach(r -> r.setFileResp(fileVoMap.get(r.getInvoiceStubId())));
            }
        }
        return invoiceStubPage;
    }

    /**
     * 进项发票-选择发票存根-开票人漏斗（invoice_type=1）
     *
     * @param page    分页对象
     * @param queryVo 筛选条件
     * @return 去重开票人列表
     */
    public Page<String> allInputInvoiceStubDrawerFunnelList(Page<String> page, FmsInvoiceStubInputSelectQueryVo queryVo) {
        return baseMapper.allInputInvoiceStubDrawerFunnelList(page, queryVo);
    }

    /**
     * 进项发票-选择发票存根-销售方名称漏斗（invoice_type=1）
     *
     * @param page    分页对象
     * @param queryVo 筛选条件
     * @return 去重销售方名称列表
     */
    public Page<String> allInputInvoiceStubSellerFunnelList(Page<String> page, FmsInvoiceStubInputSelectQueryVo queryVo) {
        return baseMapper.allInputInvoiceStubSellerFunnelList(page, queryVo);
    }

    /**
     * 进项发票-选择发票存根-购买方名称漏斗（invoice_type=1）
     *
     * @param page    分页对象
     * @param queryVo 筛选条件
     * @return 去重购买方名称列表
     */
    public Page<String> allInputInvoiceStubBuyerFunnelList(Page<String> page, FmsInvoiceStubInputSelectQueryVo queryVo) {
        return baseMapper.allInputInvoiceStubBuyerFunnelList(page, queryVo);
    }

    public List<FmsInvoiceStub> getInvoiceStubByInvoiceNo(String invoiceNum, Long orgId, Integer invoiceType) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInvoiceStub>()
                .eq(FmsInvoiceStub::getInvoiceNum, invoiceNum)
                .eq(FmsInvoiceStub::getInvoiceType, invoiceType)
                .eq(FmsInvoiceStub::getOrgId, orgId));
    }

    public void refreshStubWrittenOffStatus(List<Long> invoiceStubIds) {
        // 获取各自的核销明细
        List<FmsInvoiceStubWriteOffDetail> writeOffDetails = invoiceStubWriteOffDetailService.getWriteOffDetailByStubIds(invoiceStubIds);
        // key:发票存根ID invoiceStubId，value：该存根累计核销总金额
        Map<Long, BigDecimal> stubWriteOffTotalMap = writeOffDetails.stream()
                // 过滤：只处理有效记录；writeOffAmount不为null
                .filter(detail -> detail.getInvoiceStubId() != null
                        && detail.getWriteOffAmount() != null)
                // 已对冲（offsetFlag=1）的原记录不参与合计，其金额由负向冲销流水（负数）扣减，避免重复扣减导致多退
                .filter(detail -> !Integer.valueOf(1).equals(detail.getOffsetFlag()))
                .collect(Collectors.groupingBy(
                        FmsInvoiceStubWriteOffDetail::getInvoiceStubId,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                FmsInvoiceStubWriteOffDetail::getWriteOffAmount,
                                BigDecimal::add
                        )
                ));

        List<FmsInvoiceStub> stubs = baseMapper.selectByIds(invoiceStubIds);
        // 循环填充已核销、未核销、核销状态
        for (FmsInvoiceStub stub : stubs) {
            BigDecimal writtenOffAmount = stubWriteOffTotalMap.getOrDefault(stub.getInvoiceStubId(), BigDecimal.ZERO);
            stub.setWrittenOffAmount(writtenOffAmount);
            // 统一重算未核销金额与核销状态（含红冲扣减与0.01容差）
            recalcWriteOffFields(stub);
        }
        updateBatchById(stubs);
    }


// ====================== 内部封装类 ======================

    @Getter
    @Setter
    @AllArgsConstructor
    private static class InvoiceStubFile {
        private Long fileId;
        private String invoiceNum;
        private String invoiceFileMd5;
        private FmsInvoiceStub stub;
        private BizFileResp fileResp;
    }

    @Getter
    @Setter
    private static class InvoiceStubWrap {
        private String invoiceNum;
        private Integer invoiceType;
        private Integer invoiceSource;
        private String invoiceCode;
        private String buyerName;
        private String sellerName;
        private Date invoiceDate;
        private Long createBy;
        private Date createTime;
        private Long invoiceFileId;
        private String md5Code;
        private BigDecimal totalAmount;
        private BigDecimal totalTaxAmount;
        private BigDecimal totalNoTaxAmount;
        private BigDecimal totalWriteOffAmount;
        private List<Long> sourceOrderIds;
        private FmsInvoiceStub stub;
    }

    @Getter
    @Setter
    private static class StubGroupResult {
        private List<InvoiceStubWrap> existList;
        private List<InvoiceStubWrap> newList;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    private static class StubConvertExtra {
        private String buyerName;
        private String sellerName;
        private String billCode;
        private Long createBy;
        private Date createTime;
    }

}
