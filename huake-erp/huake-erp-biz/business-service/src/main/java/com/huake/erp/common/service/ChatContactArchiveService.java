package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpCommonService;
import com.huake.erp.bp.vo.resp.BpJointNameExtRespVo;
import com.huake.erp.business.api.dto.ArchiveRelationArchiveInfoDto;
import com.huake.erp.business.api.dto.ArchiveRelationStatusDto;
import com.huake.erp.business.api.dto.ChatContactQueryReqDto;
import com.huake.erp.chat.vo.req.AssociatedContactReqVo;
import com.huake.erp.chat.vo.resp.AssociatedOtherArchiveInfo;
import com.huake.erp.chat.vo.resp.ChatContactAssociatedOtherArchiveRespVo;
import com.huake.erp.chat.vo.resp.GeneralAssociatedArchiveInfo;
import com.huake.erp.chat.vo.resp.PrimaryAssociatedArchiveContactInfo;
import com.huake.erp.chat.vo.resp.PrimaryAssociatedOtherArchiveInfo;
import com.huake.erp.common.dao.ChatContactArchiveMapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.SysContactService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author jiangzc
 * @since 2025-11-27
 */
@Service
public class ChatContactArchiveService {

    @Resource
    private ChatContactArchiveMapper chatContactArchiveMapper;

    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;

    @Resource
    private BpCommonService commonService;

    @Resource
    private SysContactService sysContactService;

    /**
     * 获取沟通联系人关联档案状态
     *
     * @param reqVo
     * @return
     */
    public List<ArchiveRelationStatusDto> getChatContactArchiveStatus(ChatContactQueryReqDto reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return chatContactArchiveMapper.getChatContactArchiveStatus(reqVo);
    }

    public ArchiveRelationArchiveInfoDto getChatContactArchiveStatusAndCompany(Long whatsAppContactId) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        ChatContactQueryReqDto reqDto = new ChatContactQueryReqDto();
        reqDto.setWhatsAppContactIds(Collections.singletonList(whatsAppContactId));
        reqDto.setOrgId(orgId);
        List<ArchiveRelationStatusDto> chatContactArchiveStatus = chatContactArchiveMapper.getChatContactArchiveStatus(reqDto);
        ArchiveRelationArchiveInfoDto chatContactArchiveCompany = chatContactArchiveMapper.getChatContactArchiveCompany(whatsAppContactId, orgId);
        if (CollUtil.isNotEmpty(chatContactArchiveStatus)) {
            ArchiveRelationStatusDto statusDto = chatContactArchiveStatus.get(0);
            if (ObjectUtil.isNull(chatContactArchiveCompany)) {
                chatContactArchiveCompany = new ArchiveRelationArchiveInfoDto();
            }
            chatContactArchiveCompany.setWhatsAppContactId(statusDto.getWhatsAppContactId());
            chatContactArchiveCompany.setHasCarrierRelation(statusDto.getHasCarrierRelation());
            chatContactArchiveCompany.setHasCustomerRelation(statusDto.getHasCustomerRelation());
            chatContactArchiveCompany.setHasProviderRelation(statusDto.getHasProviderRelation());
            chatContactArchiveCompany.setHasSupplierRelation(statusDto.getHasSupplierRelation());
        }
        return chatContactArchiveCompany;
    }

    public void buildBpArchiveResult(List<AssociatedOtherArchiveInfo> allAssociatedCarrierInfos, ChatContactAssociatedOtherArchiveRespVo respVo, String archiveType) {
        // 获取分类信息
        List<Long> archiveIds = allAssociatedCarrierInfos.stream().map(AssociatedOtherArchiveInfo::getId).toList();
        Map<Long, BpJointNameExtRespVo> joinedMap = commonService.joinedCategoryNameAndChargeUserName(archiveIds);

        // 筛选主关联的承运商及联系人信息
        // 构建主关联供应商相关信息
        List<AssociatedOtherArchiveInfo> primarySuppliers = allAssociatedCarrierInfos.stream().filter(supplier -> Boolean.TRUE.equals(supplier.getIsPrimaryWhatsApp())).toList();
        Long primaryArchiveId;
        if (CollUtil.isNotEmpty(primarySuppliers)) {
            AssociatedOtherArchiveInfo primaryArchives = primarySuppliers.get(0);
            primaryArchiveId = primaryArchives.getId();
            PrimaryAssociatedOtherArchiveInfo primaryArchiveInfo = new PrimaryAssociatedOtherArchiveInfo();
            primaryArchiveInfo.setId(primaryArchives.getId());
            primaryArchiveInfo.setName(primaryArchives.getName());
            primaryArchiveInfo.setCode(primaryArchives.getCode());
            primaryArchiveInfo.setShortName(primaryArchives.getShortName());
            primaryArchiveInfo.setLevel(primaryArchives.getLevel());

            BpJointNameExtRespVo bpJointNameExtRespVo = joinedMap.get(primaryArchives.getId());
            if (ObjectUtil.isNotNull(bpJointNameExtRespVo)) {
                primaryArchiveInfo.setCategory(bpJointNameExtRespVo.getCategoryNames());
                primaryArchiveInfo.setManagerNameStr(bpJointNameExtRespVo.getChargeUserNames());
            }
            respVo.setPrimaryAssociatedSupplierInfo(primaryArchiveInfo);

            // 主关联档案 的联系人数量
            List<SysContactVo> contactList = sysContactService.getBaseMapper().getContactList(primaryArchiveInfo.getId(), null);
            respVo.setPrimaryAssociatedContactCount(contactList.size());
        } else {
            primaryArchiveId = null;
        }

        // 构建普通关联档案信息
        List<AssociatedOtherArchiveInfo> generalAssociatedArchiveInfos;
        if (ObjectUtil.isNotNull(primaryArchiveId)) {
            generalAssociatedArchiveInfos = allAssociatedCarrierInfos.stream()
                    .filter(item -> !ObjectUtil.equals(item.getId(), primaryArchiveId))
                    .toList();
        } else {
            generalAssociatedArchiveInfos = allAssociatedCarrierInfos;
        }
        List<GeneralAssociatedArchiveInfo> generalArchiveInfos = new ArrayList<>();
        if (CollUtil.isNotEmpty(generalAssociatedArchiveInfos)) {
            for (AssociatedOtherArchiveInfo archiveInfo : generalAssociatedArchiveInfos) {
                GeneralAssociatedArchiveInfo generalArchiveInfo = new GeneralAssociatedArchiveInfo();
                generalArchiveInfo.setArchiveId(archiveInfo.getId());
                generalArchiveInfo.setArchiveType(archiveType);
                generalArchiveInfo.setArchivedName(archiveInfo.getName());
                generalArchiveInfo.setArchivedCode(archiveInfo.getCode());
                generalArchiveInfo.setArchivedShortName(archiveInfo.getShortName());
                BpJointNameExtRespVo bpJointNameExtRespVo = joinedMap.get(archiveInfo.getId());
                if (ObjectUtil.isNotNull(bpJointNameExtRespVo)) {
                    generalArchiveInfo.setManagerNameStr(bpJointNameExtRespVo.getChargeUserNames());
                }
                generalArchiveInfos.add(generalArchiveInfo);
            }
        }
        respVo.setGeneralAssociatedArchiveInfos(generalArchiveInfos);
    }

    /**
     * 获取主关联档案 相关联系人
     *
     * @param reqVo
     * @return
     */
    @NotNull
    public Page<PrimaryAssociatedArchiveContactInfo> getPrimaryAssociatedArchiveContactInfoPage(AssociatedContactReqVo reqVo) {
        // 查询分管人信息
        Page<PrimaryAssociatedArchiveContactInfo> reqPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<PrimaryAssociatedArchiveContactInfo> pageResult = chatContactArchiveMapper.getContactListWithKeyword(reqVo, reqPage);
        if (CollUtil.isEmpty(pageResult.getRecords())) {
            return pageResult;
        }
        // 构建反参对象
        List<PrimaryAssociatedArchiveContactInfo> contactList = pageResult.getRecords();
        // 完善电话、whatsApp信息
        List<Long> contactIds = contactList.stream().map(PrimaryAssociatedArchiveContactInfo::getAssociatedContactId).filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isNotEmpty(contactIds)) {
            List<ContactTypeFiledValue> contactTypeFiledValues = contactTypeFiledValueService.getBaseMapper().selectListByContactIds(contactIds);
            Map<Long, String> phoneValueMap = new HashMap<>();
            Map<Long, String> whatsAppValueMap = new HashMap<>();
            for (ContactTypeFiledValue ctfv : contactTypeFiledValues) {
                String type = ctfv.getContactTypeCode();
                Long contactId = ctfv.getContactId();
                String value = ctfv.getValue();

                if ("PHONE".equals(type)) {
                    // 防止重复，只保留第一个（或根据业务决定是否覆盖）
                    phoneValueMap.putIfAbsent(contactId, value);
                } else if ("WHATSAPP".equals(type)) {
                    whatsAppValueMap.putIfAbsent(contactId, value);
                }
            }
            for (PrimaryAssociatedArchiveContactInfo contactInfo : contactList) {
                contactInfo.setPhone(phoneValueMap.getOrDefault(contactInfo.getAssociatedContactId(), null));
                contactInfo.setWhatsApp(whatsAppValueMap.getOrDefault(contactInfo.getAssociatedContactId(), null));
            }
            pageResult.setRecords(contactList);
        }
        return pageResult;
    }

}
