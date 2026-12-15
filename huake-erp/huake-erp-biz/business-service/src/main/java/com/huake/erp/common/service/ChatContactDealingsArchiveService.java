package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.dao.BpDealingsArchivesBaseMapper;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.vo.req.BpDealingsArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesListPageVo;
import com.huake.erp.chat.vo.req.AssociatedContactReqVo;
import com.huake.erp.chat.vo.resp.AssociatedOtherArchiveInfo;
import com.huake.erp.chat.vo.resp.ChatContactAssociatedOtherArchiveRespVo;
import com.huake.erp.chat.vo.resp.PrimaryAssociatedArchiveContactInfo;
import com.huake.erp.common.dao.ChatContactArchiveMapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-28
 */
@Service
public class ChatContactDealingsArchiveService {

    @Resource
    private ChatContactArchiveMapper chatContactArchiveMapper;

    @Resource
    private ChatContactArchiveService chatContactArchiveService;

    @Resource
    private BpDealingsArchivesBaseMapper dealingsArchivesBaseMapper;

    public BaseResult<ChatContactAssociatedOtherArchiveRespVo> getAssociatedDealingsInfo(Long whatsAppContactId) {
        ChatContactAssociatedOtherArchiveRespVo respVo = new ChatContactAssociatedOtherArchiveRespVo();
        respVo.setArchiveType(BizSourceBillTypeEnum.CORRESPONDENT.getValue());
        // 查询所有关联供应商信息
        List<AssociatedOtherArchiveInfo> allAssociatedSupplierInfos = chatContactArchiveMapper.getAllAssociatedDealingsInfo(whatsAppContactId, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isEmpty(allAssociatedSupplierInfos)) {
            return BaseResult.ofSuccess(respVo);
        }
        chatContactArchiveService.buildBpArchiveResult(allAssociatedSupplierInfos, respVo, BizSourceBillTypeEnum.CORRESPONDENT.getDesc());
        return BaseResult.ofSuccess(respVo);
    }

    public BaseResult<Page<PrimaryAssociatedArchiveContactInfo>> getPrimaryDealingsContacts(AssociatedContactReqVo reqVo) {
        Long dealingsId = reqVo.getPrimaryArchiveId();
        if (ObjectUtil.isNull(dealingsId)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        BpDealingsArchivesBase dealingsBase = dealingsArchivesBaseMapper.selectById(dealingsId);
        if (ObjectUtil.isNull(dealingsBase)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        Boolean isShow = dealingsContactIsShow(dealingsId);
        if (Boolean.FALSE.equals(isShow)) {
            return BaseResult.ofSuccess();
        }
        // 模糊搜索联系人列表
        Page<PrimaryAssociatedArchiveContactInfo> pageResult = chatContactArchiveService.getPrimaryAssociatedArchiveContactInfoPage(reqVo);
        return BaseResult.ofSuccess(pageResult);

    }

    @Nullable
    private Boolean dealingsContactIsShow(Long dealingsId) {
        // 如果当前用户是总经理，直接展示
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return true;
        }
        // 当前用户有该客户的数据权限，则展示
        BpDealingsArchivesReqVo dealingsArchivesReqVo = new BpDealingsArchivesReqVo();
        dealingsArchivesReqVo.setDealingsIds(Collections.singletonList(dealingsId));
        dealingsArchivesReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        dealingsArchivesReqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        List<BpDealingsArchivesListPageVo> result = dealingsArchivesBaseMapper.findList(dealingsArchivesReqVo);
        if (CollUtil.isNotEmpty(result)) {
            return true;
        }

        return false;
    }
}
