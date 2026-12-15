package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.beust.jcommander.internal.Lists;
import com.huake.erp.chat.vo.req.AssociatedContactReqVo;
import com.huake.erp.chat.vo.resp.AssociatedCustomerInfo;
import com.huake.erp.chat.vo.resp.ChatContactAssociatedCustomerArchiveRespVo;
import com.huake.erp.chat.vo.resp.GeneralAssociatedArchiveInfo;
import com.huake.erp.chat.vo.resp.PrimaryAssociatedArchiveContactInfo;
import com.huake.erp.chat.vo.resp.PrimaryAssociatedCustomerInfo;
import com.huake.erp.common.dao.ChatContactArchiveMapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmOpenPoolDeptRelationService;
import com.huake.erp.crm.vo.req.CrmChargeUserSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolDeptRelationVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysUserDeptService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@Service
public class ChatContactCustomerArchiveService {

    @Resource
    private ChatContactArchiveMapper chatContactArchiveMapper;

    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysUserDeptService sysUserDeptService;
    @Resource
    private CrmOpenPoolDeptRelationService crmOpenPoolDeptRelationService;
    @Resource
    private SysContactService sysContactService;

    @Resource
    private CrmCustomerBaseMapper crmCustomerBaseMapper;
    @Resource
    private ChatContactArchiveService chatContactArchiveService;


    public BaseResult<ChatContactAssociatedCustomerArchiveRespVo> getAssociatedCustomerInfo(Long whatsAppContactId) {
        ChatContactAssociatedCustomerArchiveRespVo archiveRespVo = new ChatContactAssociatedCustomerArchiveRespVo();
        // 查询当前账号所有关联客户信息
        List<AssociatedCustomerInfo> allAssociatedCustomerInfo = chatContactArchiveMapper.getAllAssociatedCustomerInfo(whatsAppContactId, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isEmpty(allAssociatedCustomerInfo)) {
            return BaseResult.ofSuccess(archiveRespVo);
        }

        // 过滤出主关联客户及主关联联系人信息
        List<AssociatedCustomerInfo> primaryAssociatedCustomerInfos = allAssociatedCustomerInfo.stream().filter(item -> Boolean.TRUE.equals(item.getIsPrimaryWhatsApp())).toList();
        Long primaryCustomerId;
        if (CollUtil.isNotEmpty(primaryAssociatedCustomerInfos)) {
            AssociatedCustomerInfo primaryAssociatedCustomerInfoMainContact = primaryAssociatedCustomerInfos.get(0);
            primaryCustomerId = primaryAssociatedCustomerInfoMainContact.getCustomerId();
            // 完善主关联客户的分管人名称及部门信息
            Integer customerLocation = primaryAssociatedCustomerInfoMainContact.getCustomerLocation();

            // 查询分管人信息
            List<CrmChargeUserVo> chargeUserVos = crmChargeUserService.getAllChargeUserByCustomerId(primaryAssociatedCustomerInfoMainContact.getCustomerId());
            primaryAssociatedCustomerInfoMainContact.setManagerNameStr(chargeUserVos.stream().map(CrmChargeUserVo::getRealName).filter(Objects::nonNull).collect(Collectors.joining(",")));

            // 查询分管人所在部门信息
            if (CustomerStatusEnum.NORMAL.getValue().equals(customerLocation)) {

                Set<Long> chargeUserIds = chargeUserVos.stream().map(CrmChargeUserVo::getUserId).collect(Collectors.toSet());
                if (CollUtil.isNotEmpty(chargeUserIds)) {
                    Set<SysDept> depts = sysUserDeptService.getDeptByUserIds(chargeUserIds);
                    primaryAssociatedCustomerInfoMainContact.setDepartment(depts.stream().map(SysDept::getDeptName).collect(Collectors.joining(",")));
                }
            } else if (CustomerStatusEnum.PUBLIC.getValue().equals(customerLocation)) {
                // 公海客户有部门信息
                List<CrmOpenPoolDeptRelationVo> openPoolDepts = crmOpenPoolDeptRelationService
                        .getOpenPoolDeptsByCustomerIds(Lists.newArrayList(primaryAssociatedCustomerInfoMainContact.getCustomerId()));
                String deptNames = openPoolDepts.stream()
                        .map(CrmOpenPoolDeptRelationVo::getDeptName)
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining(","));
                primaryAssociatedCustomerInfoMainContact.setDepartment(deptNames);
            }

            // 构建主关联客户信息
            PrimaryAssociatedCustomerInfo primaryAssociatedCustomerInfo = new PrimaryAssociatedCustomerInfo();
            BeanUtils.copyProperties(primaryAssociatedCustomerInfoMainContact, primaryAssociatedCustomerInfo);
            archiveRespVo.setPrimaryAssociatedCustomerInfo(primaryAssociatedCustomerInfo);

            // 查询主关联客户联系人数量
            List<SysContactVo> contactList = sysContactService.getBaseMapper().getContactList(primaryAssociatedCustomerInfoMainContact.getCustomerId(), EnableDisableEnum.ENABLE.getValue());
            archiveRespVo.setPrimaryAssociatedCustomerContactCount(contactList.size());
        } else {
            primaryCustomerId = null;
        }

        // 过滤出普通关联客户信息，构建普通关联客户信息
        List<AssociatedCustomerInfo> generalAssociatedCustomerInfos = allAssociatedCustomerInfo.stream()
                .filter(item -> !ObjectUtil.equals(primaryCustomerId, item.getCustomerId()))
                .toList();
        if (CollUtil.isNotEmpty(generalAssociatedCustomerInfos)) {
            Map<Long, GeneralAssociatedArchiveInfo> customerMap = new LinkedHashMap<>();
            for (AssociatedCustomerInfo info : generalAssociatedCustomerInfos) {
                customerMap.putIfAbsent(info.getCustomerId(), convertToGeneralInfo(info));
            }
            List<GeneralAssociatedArchiveInfo> generalCustomerList = new ArrayList<>(customerMap.values());
            // 查询所有客户对应的分管人信息
            CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
            crmChargeUserSelVo.setCustomerIds(customerMap.keySet());
            crmChargeUserSelVo.setTenantId(SecurityUtil.getUser().getTenantId());
            List<CrmChargeUserVo> chargeUserList = crmChargeUserService.getBaseMapper().selectByCrmChargeUserDTO(crmChargeUserSelVo);
            Map<Long, String> customerChargeUserStrMap = chargeUserList.stream()
                    .filter(Objects::nonNull).filter(user -> user.getRealName() != null)
                    .collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId, Collectors.mapping(CrmChargeUserVo::getRealName, Collectors.joining(StrPool.COMMA))));
            for (GeneralAssociatedArchiveInfo generalAssociatedCustomerInfo : generalCustomerList) {
                generalAssociatedCustomerInfo.setManagerNameStr(customerChargeUserStrMap.get(generalAssociatedCustomerInfo.getArchiveId()));
            }
            archiveRespVo.setGeneralAssociatedCustomerInfos(generalCustomerList);
        }
        return BaseResult.ofSuccess(archiveRespVo);
    }

    private Boolean customerContactIsShow(Long customerId) {
        // 如果当前用户是总经理，直接展示
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return true;
        }
        // 当前用户有该客户的数据权限，则展示
        Page<CrmCustomerListVo> page = new Page<>(CommonConstants.DEFAULT_PAGE_NUM, CommonConstants.DEFAULT_PAGE_SIZE);
        CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSel = new CrmCustomerBaseDynamicDataPageSelVo();
        crmCustomerBasePageSel.setCustomerIds(Collections.singletonList(customerId));
        Page<CrmCustomerListVo> result = crmCustomerBaseMapper.dynamicDataPage(page, crmCustomerBasePageSel);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            return true;
        }

        return false;
    }

    private GeneralAssociatedArchiveInfo convertToGeneralInfo(AssociatedCustomerInfo source) {
        GeneralAssociatedArchiveInfo target = new GeneralAssociatedArchiveInfo();
        target.setArchiveId(source.getCustomerId());
        target.setArchiveType(BizSourceBillTypeEnum.CUSTOMER.getDesc());
        target.setArchivedName(source.getCustomerName());
        target.setArchivedCode(source.getCustomerCode());
        target.setArchivedShortName(source.getCustomerShortName());
        return target;
    }


    public BaseResult<Page<PrimaryAssociatedArchiveContactInfo>> getCustomerContacts(AssociatedContactReqVo reqVo) {
        // 客户判断
        Long customerId = reqVo.getPrimaryArchiveId();
        if (ObjectUtil.isNull(customerId)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_ID_IS_NOT_EXIST);
        }
        CrmCustomerBase crmCustomerBase = crmCustomerBaseMapper.selectByPrimaryKey(customerId);
        if (ObjectUtil.isNull(crmCustomerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        // 权限判断
        Boolean isShow = customerContactIsShow(customerId);
        if (Boolean.FALSE.equals(isShow)) {
            return BaseResult.ofSuccess();
        }
        Page<PrimaryAssociatedArchiveContactInfo> pageResult = chatContactArchiveService.getPrimaryAssociatedArchiveContactInfoPage(reqVo);
        return BaseResult.ofSuccess(pageResult);

    }
}
