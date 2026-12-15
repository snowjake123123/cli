package com.huake.erp.business.service.inq;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ReflectUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqSaleInquiryMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.inq.InqSaleCustomerReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryInquirerVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryParticipantVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductAttachVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryStatusVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRespVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 销售询价单局部更新
 *
 * @author heyangyang
 * @since 2026-01-13
 */

@Service
@Slf4j
public class InqSaleInquiryPartialService extends ServiceImpl<InqSaleInquiryMapper, InqSaleInquiry> {

    @Resource
    private InqSaleInquiryPermissionService inqSaleInquiryPermissionService;
    @Resource
    private InqSaleInquiryProductSpuService inqSaleInquiryProductSpuService;
    @Resource
    private InqSaleInquiryPdCountService inqSaleInquiryPdCountService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqSaleInquiryChangeService inqSaleInquiryChangeService;
    @Resource
    private InqChatGroupMessageService inqChatGroupMessageService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private InqSaleInquiryService inqSaleInquiryService;

    /**
     * 基础信息修改
     * 支持字段级别的变更日志追踪，自动记录修改历史
     * 字段配置在 InqSaleInquiry 实体类上通过 @FieldConfig 注解定义
     *
     * @param partialVo 基础信息
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    @FieldChangeLog(
            entityName = "InqSaleInquiry",
            entityIdExpression = "#partialVo.id",
            actionTitle = "action.InqSaleInquiry.editBase"
    )
    public BaseResult<Void> editBase(EditPartialVo partialVo) {
        // 权限校验
        inqSaleInquiryPermissionService.getInqSaleInquiryById(partialVo.getId());
        // 校验是否可以编辑
        inqSaleInquiryPermissionService.checkEditInquiryById(partialVo.getId());
        UpdateWrapper<InqSaleInquiry> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(InqSaleInquiry.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);

        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(partialVo.getId());
        return BaseResult.ofSuccess();
    }

    /**
     * 客户信息修改
     *
     * @param customerReqVo 客户信息
     * @return 修改结果
     */
    public BaseResult<Void> editCustomer(InqSaleCustomerReqVo customerReqVo) {
        // 权限校验
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(customerReqVo.getInquiryId());
        // 校验是否可以编辑
        inqSaleInquiryPermissionService.checkEditInquiryById(customerReqVo.getInquiryId());
        // 更新客户信息
        LambdaUpdateWrapper<InqSaleInquiry> updateInqWrapper = new LambdaUpdateWrapper<InqSaleInquiry>()
                .set(InqSaleInquiry::getCustomerId, customerReqVo.getCustomerId())
                .set(InqSaleInquiry::getOriginalCustomerId, customerReqVo.getCustomerId())
                .set(InqSaleInquiry::getCustomerName, customerReqVo.getCustomerName())
                .set(InqSaleInquiry::getCustomerCode, customerReqVo.getCustomerCode())
                .set(InqSaleInquiry::getDealStatus, customerReqVo.getDealStatus())
                .set(InqSaleInquiry::getCountryId, customerReqVo.getCountryId())
                .set(InqSaleInquiry::getCountryName, customerReqVo.getCountryName())
                .eq(InqSaleInquiry::getInquiryId, customerReqVo.getInquiryId());
        update(updateInqWrapper);
        // 更新采购询价单的客户信息
        if (Objects.nonNull(inqSaleInquiry.getPurInquiryId()) && inqSaleInquiry.getPurInquiryId().compareTo(NumberConstants.LONG_ZERO) > 0) {
            LambdaUpdateWrapper<InqPurInquirySheet> updatePurWrapper = new LambdaUpdateWrapper<InqPurInquirySheet>()
                    .set(InqPurInquirySheet::getCustomerId, customerReqVo.getCustomerId())
                    .set(InqPurInquirySheet::getOriginalCustomerId, customerReqVo.getCustomerId())
                    .set(InqPurInquirySheet::getCustomerCode, customerReqVo.getCustomerCode())
                    .set(InqPurInquirySheet::getCountryId, customerReqVo.getCountryId())
                    .set(InqPurInquirySheet::getCountryName, customerReqVo.getCountryName())
                    .eq(InqPurInquirySheet::getInquiryId, inqSaleInquiry.getPurInquiryId());
            inqPurInquirySheetService.update(updatePurWrapper);
        }
        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(customerReqVo.getInquiryId());
        return BaseResult.ofSuccess();
    }


    @Transactional(rollbackFor = Exception.class)
    @FieldChangeLog(
            entityName = "InqSaleInquiry",
            entityIdExpression = "#partialVo.id",
            actionTitle = "action.InqSaleInquiry.editBase"
    )
    public BaseResult<InqSaleInquiryRespVo> editQuotationValidity(EditPartialVo partialVo) {
        // 权限校验
        editBase(partialVo);

        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(partialVo.getId());

        InqSaleInquiryRespVo respVo = new InqSaleInquiryRespVo();

        if (Objects.nonNull(inqSaleInquiry.getQuotationValidity())) {
            // 获取晚于报价有效期的产品最晚报价有效期
            respVo.setProductQuotationValidity(inqPurInquiryProductQuotationService.getLastProductQuotationValidity(inqSaleInquiry.getPurInquiryId()));
            if (Objects.nonNull(respVo.getProductQuotationValidity()) && Objects.nonNull(inqSaleInquiry.getQuotationValidity())
                && inqSaleInquiry.getQuotationValidity().compareTo(respVo.getProductQuotationValidity()) > 0) {
                respVo.setProductQuotationValidity(null);
            }
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 产品信息修改
     *
     * @param partialVo 产品信息
     * @return 修改结果
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiryProductSpu",
            entityIdExpression = "#partialVo.id",
            actionTitle = "action.InqSaleInquiry.editProduct"
    )
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> editProduct(EditPartialVo partialVo) {
        // 权限校验
        InqSaleInquiryProductSpu inqSaleInquiryProductSpu = inqSaleInquiryPermissionService.getInqSaleInquiryProductById(partialVo.getId());
        // 校验是否可以编辑
        inqSaleInquiryPermissionService.checkInqSaleInquiryProductById(partialVo.getId());

        // 检查数据是否真正发生了变化
        boolean dataChanged = isDataChanged(InqSaleInquiryProductSpu.class, inqSaleInquiryProductSpu, partialVo.getFieldMap());
        if (!dataChanged) {
            return BaseResult.ofSuccess();
        }

        UpdateWrapper<InqSaleInquiryProductSpu> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(InqSaleInquiryProductSpu.class, partialVo.getId(), partialVo.getFieldMap());
        inqSaleInquiryProductSpuService.update(updateWrapper);

        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(inqSaleInquiryProductSpu.getSaleInquiryId());

        // 发送聊天消息
        inqSaleInquiryService.inquiryProductUpdateMsg(inqSaleInquiryProductSpu.getInquiryProductId());
        return BaseResult.ofSuccess();
    }

    /**
     * 产品附件信息修改
     *
     * @param attrVo 产品附件信息
     * @return 修改结果
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiry",
            entityIdExpression = "#attrVo.id",
            actionTitle = "action.InqSaleInquiry.editProductAttach"
    )
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<BizFileResp>> editProductAttach(InqSaleInquiryProductAttachVo attrVo) {
        // 权限校验
        InqSaleInquiryProductSpu inqSaleInquiryProductSpu = inqSaleInquiryPermissionService.getInqSaleInquiryProductById(attrVo.getId());
        inqSaleInquiryPermissionService.checkInqSaleInquiryProductById(attrVo.getId());

        List<BizFileReq> fileReqList = new ArrayList<>();
        // 附件处理
        addToFileList(fileReqList, attrVo.getFileAttachment(), attrVo.getId());
        addToFileList(fileReqList, attrVo.getPdImgFileReq(), attrVo.getId());
        addToFileList(fileReqList, attrVo.getCustomerImgFileReq(), attrVo.getId());

        // 产品附件以及图片处理
        sysFileService.updateFileRelated(fileReqList);


        Integer objType = FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType();
        if (Objects.nonNull(attrVo.getPdImgFileReq())) {
            objType = FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType();
        } else if (Objects.nonNull(attrVo.getCustomerImgFileReq())) {
            objType = FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType();
        }

        // 返回产品上传附件的信息
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjIdAndObjType(attrVo.getId(), objType);

        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(inqSaleInquiryProductSpu.getSaleInquiryId());

        // 发送聊天消息
        inqSaleInquiryService.inquiryProductUpdateMsg(inqSaleInquiryProductSpu.getInquiryProductId());
        return BaseResult.ofSuccess(files);
    }

    /**
     * 产品数量修改
     *
     * @param partialVo 产品数量信息
     * @return 修改结果
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiry",
            entityIdExpression = "#partialVo.id",
            actionTitle = "action.InqSaleInquiry.editProductCount"
    )
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> editProductCount(EditPartialVo partialVo) {
        // 权限校验
        InqSaleInquiryPdCount inqSaleInquiryPdCount = inqSaleInquiryPermissionService.getInqSaleInquiryPdCountById(partialVo.getId());
        inqSaleInquiryPermissionService.checkInqSaleInquiryPdCountById(partialVo.getId());
        UpdateWrapper<InqSaleInquiryPdCount> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(InqSaleInquiryPdCount.class, partialVo.getId(), partialVo.getFieldMap());
        inqSaleInquiryPdCountService.update(updateWrapper);

        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(inqSaleInquiryPdCount.getInquiryId());

        // 发送聊天消息
        inqSaleInquiryService.inquiryProductUpdateMsg(inqSaleInquiryPdCount.getInquiryProductId());
        return BaseResult.ofSuccess();
    }

    /**
     * 产品报价修改
     *
     * @param partialVo 产品报价信息
     * @return 修改结果
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiry",
            entityIdExpression = "#partialVo.id",
            actionTitle = "action.InqSaleInquiry.editProductQuote"
    )
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> editProductQuote(EditPartialVo partialVo) {
        // 权限校验
        inqSaleInquiryPermissionService.getInqPurProductQuoteById(partialVo.getId());
        inqSaleInquiryPermissionService.checkInqPurProductQuoteById(partialVo.getId());
        UpdateWrapper<InqPurInquiryProductQuotation> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(InqPurInquiryProductQuotation.class, partialVo.getId(), partialVo.getFieldMap());
        inqPurInquiryProductQuotationService.update(updateWrapper);

        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTimeByQuoteId(partialVo.getId());
        return BaseResult.ofSuccess();
    }

    /**
     * 参与方信息修改
     *
     * @param participantVo 参与方信息
     * @return 添加结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> editParticipant(InqSaleInquiryParticipantVo participantVo) {
        // 权限校验
        Long inquiryId = participantVo.getInquiryId();
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);
        inqSaleInquiryPermissionService.checkEditInquiryById(inquiryId);

        // 存在询价之后，参与人不能为空
        if (Objects.nonNull(inqSaleInquiry.getPurInquiryId()) && CollUtil.isEmpty(participantVo.getParticipantByList())) {
            return BaseResult.ofFail(InqErrorCode.E92079);
        }

        // 获取旧的参与人名单
        List<SysUser> oldUsers = inqInquiryPersonService.getParticipantList(inquiryId, null);
        String oldNames = oldUsers.stream().map(SysUser::getRealName).collect(Collectors.joining(","));

        inqInquiryPersonService.updateInquiryPerson(inqSaleInquiry, participantVo.getParticipantByList());
        // 更新聊天群组消息
        inqChatGroupMessageService.changeGroupMembers(inquiryId);
        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(inquiryId);

        // 获取新的参与人名单
        List<SysUser> newUsers = sysUserQueryService.getUserByIds(new HashSet<>(participantVo.getParticipantByList()));
        String newNames = newUsers.stream().map(SysUser::getRealName).collect(Collectors.joining(","));

        // 人员一致的情况下，不记录日志
        List<Long> oldUserIdList = oldUsers.stream().map(SysUser::getUserId).toList();
        List<Long> newUserIdList = newUsers.stream().map(SysUser::getUserId).toList();
        if (CollUtil.isEqualList(oldUserIdList, newUserIdList)) {
            return BaseResult.ofSuccess(inquiryId);
        }
        // 记录操作日志
        editParticipantLog(inquiryId, oldNames, newNames);
        return BaseResult.ofSuccess(inquiryId);
    }

    private void editParticipantLog(Long inquiryId, String oldNames, String newNames) {
        // 手动记录操作日志
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        String actionTitle = "action.InqSaleInquiry.editParticipant";
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(inquiryId);
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY.getEntityName());
        changeLog.setActionType(FieldChangeActionType.UPDATE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.setOldValue(oldNames);
        changeLog.setNewValue(newNames);
        changeLog.fillField("participant", "参与人", "field.inquiry.participant", FieldType.STRING);
        fieldChangeLogService.recordOperationLog(simpleUser, changeLog);
    }

    /**
     * 询价人信息修改
     *
     * @param inquirerVo 参与方信息
     * @return 添加结果
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiry",
            entityIdExpression = "#inquirerVo.inquiryId",
            actionTitle = "修改了询价人"
    )
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> editInquirer(InqSaleInquiryInquirerVo inquirerVo) {
        // 权限校验
        Long inquiryId = inquirerVo.getInquiryId();
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);
        inqSaleInquiryPermissionService.checkEditInquiryById(inquiryId);

        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(inquiryId);

        if (inqSaleInquiry.getPreparedBy().equals(inquirerVo.getPreparedBy())) {
            return BaseResult.ofSuccess(inquiryId);
        }

        // 更新参与人信息
        LambdaUpdateWrapper<InqSaleInquiry> updateWrapper = new LambdaUpdateWrapper<InqSaleInquiry>()
                .set(InqSaleInquiry::getPreparedBy, inquirerVo.getPreparedBy())
                .set(InqSaleInquiry::getPreparedName, inquirerVo.getPreparedName())
                .set(InqSaleInquiry::getUpdateTime, new Date())
                .eq(InqSaleInquiry::getInquiryId, inquiryId);
        update(updateWrapper);

        if (Objects.nonNull(inqSaleInquiry.getPurInquiryId())) {
            inqPurInquirySheetService.updateInquirer(inqSaleInquiry.getPurInquiryId(), inquirerVo.getPreparedBy(), inquirerVo.getPreparedName());
        }
        // 群成员同步会重新读取单据，必须在询价人更新后执行。
        inqChatGroupMessageService.changeGroupMembers(inquiryId);
        return BaseResult.ofSuccess(inquiryId);
    }

    /**
     * 询价单状态修改
     *
     * @param statusVo 询价单状态
     * @return 修改结果
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiry",
            entityIdExpression = "#statusVo.inquiryId",
            actionTitle = "action.InqSaleInquiry.editStatus"
    )
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public BaseResult<Long> editStatus(InqSaleInquiryStatusVo statusVo) {
        Long inquiryId = statusVo.getInquiryId();
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);

        // 状态一致无修改
        if (inqSaleInquiry.getSheetStatus().equals(statusVo.getSheetStatus())) {
            return BaseResult.ofSuccess(inquiryId);
        }
        LambdaUpdateWrapper<InqSaleInquiry> updateWrapper = new LambdaUpdateWrapper<InqSaleInquiry>()
                .set(InqSaleInquiry::getSheetStatus, statusVo.getSheetStatus())
                .set(BizOrderStatusEnum.COMPLETED.getValue().equals(statusVo.getSheetStatus()), InqSaleInquiry::getCompletedDate, new Date())
                .set(!BizOrderStatusEnum.COMPLETED.getValue().equals(statusVo.getSheetStatus()), InqSaleInquiry::getCompletedDate, null)
                .eq(InqSaleInquiry::getInquiryId, inquiryId);
        update(updateWrapper);

        if (Objects.nonNull(inqSaleInquiry.getPurInquiryId())) {
            inqPurInquirySheetService.orderStatusChange(inqSaleInquiry.getPurInquiryId(), BizOrderStatusEnum.getEnumByValue(statusVo.getSheetStatus()));
        }

        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(inquiryId);
        return BaseResult.ofSuccess(inquiryId);
    }

    /**
     * 询价单状态修改
     *
     * @param partialVo 询价单状态
     * @return 修改结果
     */
    @FieldChangeLog(
            entityName = "InqSaleInquiry",
            entityIdExpression = "#partialVo.id",
            actionTitle = "action.InqSaleInquiry.editCurrency"
    )
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> editCurrency(EditPartialVo partialVo) {
        Long inquiryId = partialVo.getId();
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);
        UpdateWrapper<InqSaleInquiry> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(InqSaleInquiry.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);

        if (Objects.nonNull(inqSaleInquiry.getCurrencyId())) {
            // 更新询价单报价产品为null
            LambdaUpdateWrapper<InqPurInquiryProductQuotation> quotationUpdateWrapper = new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                    .set(InqPurInquiryProductQuotation::getUnitPrice, null)
                    .eq(InqPurInquiryProductQuotation::getInquiryId, inqSaleInquiry.getPurInquiryId());
            inqPurInquiryProductQuotationService.update(quotationUpdateWrapper);
        }

        // 触发更新销售询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(partialVo.getId());
        return BaseResult.ofSuccess(inquiryId);
    }

    /**
     * 辅助方法：将BizFileReq对象添加到列表中（如果对象不为空）
     *
     * @param resultList       结果列表
     * @param bizFileReq       要添加的BizFileReq对象
     * @param inquiryProductId 询价单产品ID
     */
    private void addToFileList(List<BizFileReq> resultList, BizFileReq bizFileReq, Long inquiryProductId) {
        if (Objects.nonNull(bizFileReq)) {
            bizFileReq.setObjId(inquiryProductId);
            resultList.add(bizFileReq);
        }
    }

    /**
     * 检查数据是否真正发生了变化
     *
     * @param entityClass 实体类
     * @param entity      当前实体对象
     * @param fieldMap    待更新的字段映射
     * @param <T>         实体类型
     * @return true-数据发生变化，false-数据未变化
     */
    private <T> boolean isDataChanged(Class<T> entityClass, T entity, Map<String, Object> fieldMap) {
        if (fieldMap == null || fieldMap.isEmpty()) {
            return false;
        }

        for (Map.Entry<String, Object> entry : fieldMap.entrySet()) {
            String fieldName = entry.getKey();
            Object newValue = entry.getValue();

            // 通过反射获取当前实体对象的字段值
            java.lang.reflect.Field field = ReflectUtil.getField(entityClass, fieldName);
            if (field == null) {
                continue;
            }

            // 检查是否带有 @TableField(exist = false) 注解
            TableField tableField = field.getAnnotation(TableField.class);
            if (tableField != null && !tableField.exist()) {
                continue;
            }

            field.setAccessible(true);
            try {
                Object currentValue = field.get(entity);
                // 比较新旧值是否相等
                if (!Objects.equals(currentValue, newValue)) {
                    return true;
                }
            } catch (IllegalAccessException e) {
                log.error("获取字段值失败: {}", fieldName, e);
            }
        }
        return false;
    }
}
