package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.dao.BpSupplierArchivesBaseMapper;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesListPageVo;
import com.huake.erp.chat.vo.req.AssociatedContactReqVo;
import com.huake.erp.chat.vo.resp.AssociatedOtherArchiveInfo;
import com.huake.erp.chat.vo.resp.ChatContactAssociatedOtherArchiveRespVo;
import com.huake.erp.chat.vo.resp.PrimaryAssociatedArchiveContactInfo;
import com.huake.erp.common.dao.ChatContactArchiveMapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.enums.SupplierTypeEnum;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@Service
public class ChatContactSupplierArchiveService {

    @Resource
    private ChatContactArchiveMapper chatContactArchiveMapper;
    @Resource
    private BpSupplierArchivesBaseMapper supplierArchivesBaseMapper;
    @Resource
    private ChatContactArchiveService chatContactArchiveService;


    public BaseResult<ChatContactAssociatedOtherArchiveRespVo> getAssociatedSupplierInfo(Long whatsAppContactId) {
        ChatContactAssociatedOtherArchiveRespVo respVo = new ChatContactAssociatedOtherArchiveRespVo();
        respVo.setArchiveType(BizSourceBillTypeEnum.SUPPLIER.getValue());
        // 查询所有关联供应商信息
        List<AssociatedOtherArchiveInfo> allAssociatedSupplierInfos = chatContactArchiveMapper.getAllAssociatedSupplierInfo(whatsAppContactId, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isEmpty(allAssociatedSupplierInfos)) {
            return BaseResult.ofSuccess(respVo);
        }

        chatContactArchiveService.buildBpArchiveResult(allAssociatedSupplierInfos, respVo, BizSourceBillTypeEnum.SUPPLIER.getDesc());
        return BaseResult.ofSuccess(respVo);
    }

    public BaseResult<Page<PrimaryAssociatedArchiveContactInfo>> getPrimarySupplierContacts(AssociatedContactReqVo reqVo) {
        Long supplierId = reqVo.getPrimaryArchiveId();
        if (ObjectUtil.isNull(supplierId)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        BpSupplierArchivesBase supplierBase = supplierArchivesBaseMapper.selectById(supplierId);
        if (ObjectUtil.isNull(supplierBase)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }

        Boolean isShow = supplierContactIsShow(supplierId);
        if (Boolean.FALSE.equals(isShow)) {
            return BaseResult.ofSuccess();
        }
        // 模糊搜索联系人列表
        Page<PrimaryAssociatedArchiveContactInfo> pageResult = chatContactArchiveService.getPrimaryAssociatedArchiveContactInfoPage(reqVo);
        return BaseResult.ofSuccess(pageResult);
    }

    @Nullable
    private Boolean supplierContactIsShow(Long supplierId) {
        // 如果当前用户是总经理，直接展示
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return true;
        }
        // 当前用户有该客户的数据权限，则展示
        BpSupplierArchivesReqVo supplierArchivesReqVo = new BpSupplierArchivesReqVo();
        supplierArchivesReqVo.setSupplierIds(Collections.singletonList(supplierId));
        supplierArchivesReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        supplierArchivesReqVo.setSupplierType(SupplierTypeEnum.PURCHASE.getType());
        supplierArchivesReqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        List<BpSupplierArchivesListPageVo> suppliers = supplierArchivesBaseMapper.findList(supplierArchivesReqVo);
        if (CollUtil.isNotEmpty(suppliers)) {
            return true;
        }

        return false;
    }
}
