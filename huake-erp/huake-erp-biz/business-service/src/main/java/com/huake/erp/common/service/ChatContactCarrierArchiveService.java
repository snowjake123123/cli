package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.dao.BpCarrierArchivesBaseMapper;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesListPageVo;
import com.huake.erp.chat.vo.req.AssociatedContactReqVo;
import com.huake.erp.chat.vo.resp.AssociatedOtherArchiveInfo;
import com.huake.erp.chat.vo.resp.ChatContactAssociatedOtherArchiveRespVo;
import com.huake.erp.chat.vo.resp.PrimaryAssociatedArchiveContactInfo;
import com.huake.erp.common.dao.ChatContactArchiveMapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-28
 */
@Service
public class ChatContactCarrierArchiveService {

    @Resource
    private ChatContactArchiveMapper chatContactArchiveMapper;

    @Resource
    private BpCarrierArchivesBaseMapper carrierArchivesBaseMapper;

    @Resource
    private ChatContactArchiveService chatContactArchiveService;

    public BaseResult<ChatContactAssociatedOtherArchiveRespVo> getAssociatedCarrierInfo(Long whatsAppContactId) {
        ChatContactAssociatedOtherArchiveRespVo respVo = new ChatContactAssociatedOtherArchiveRespVo();
        respVo.setArchiveType(BizSourceBillTypeEnum.CARRIER.getValue());
        // 查询有关联的承运商及联系人信息
        List<AssociatedOtherArchiveInfo> allAssociatedCarrierInfos = chatContactArchiveMapper.getAllAssociatedCarrierInfo(whatsAppContactId, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isEmpty(allAssociatedCarrierInfos)) {
            return BaseResult.ofSuccess(respVo);
        }
        // 构建结果
        chatContactArchiveService.buildBpArchiveResult(allAssociatedCarrierInfos, respVo, BizSourceBillTypeEnum.CARRIER.getDesc());
        return BaseResult.ofSuccess(respVo);
    }

    public BaseResult<Page<PrimaryAssociatedArchiveContactInfo>> getPrimaryCarrierContacts(AssociatedContactReqVo reqVo) {
        Long carrierId = reqVo.getPrimaryArchiveId();
        if (ObjectUtil.isNull(carrierId)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        BpCarrierArchivesBase carrierBase = carrierArchivesBaseMapper.selectById(carrierId);
        if (ObjectUtil.isNull(carrierBase)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        Boolean isShow = carrierContactIsShow(carrierId);
        if (Boolean.FALSE.equals(isShow)) {
            return BaseResult.ofSuccess();
        }
        // 模糊搜索联系人列表
        Page<PrimaryAssociatedArchiveContactInfo> pageResult = chatContactArchiveService.getPrimaryAssociatedArchiveContactInfoPage(reqVo);
        return BaseResult.ofSuccess(pageResult);

    }

    private Boolean carrierContactIsShow(Long carrierIds) {
        // 如果当前用户是总经理，直接展示
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return true;
        }
        // 当前用户有该客户的数据权限，则展示
        BpCarrierArchivesReqVo carrierArchivesReqVo = new BpCarrierArchivesReqVo();
        carrierArchivesReqVo.setCarrierIds(Collections.singletonList(carrierIds));
        carrierArchivesReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        carrierArchivesReqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        List<BpCarrierArchivesListPageVo> all = carrierArchivesBaseMapper.findList(carrierArchivesReqVo);
        if (CollUtil.isNotEmpty(all)) {
            return true;
        }
        return false;
    }
}
