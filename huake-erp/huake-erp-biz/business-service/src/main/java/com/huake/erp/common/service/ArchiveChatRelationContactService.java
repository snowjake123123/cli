package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.dao.ArchiveChatRelationContactMapper;
import com.huake.erp.common.entity.ArchiveChatRelation;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.util.ChatArchiveUtil;
import com.huake.erp.common.util.SourceBillTypeConvertUtil;
import com.huake.erp.common.vo.ArchiveActiveContactVo;
import com.huake.erp.common.vo.resp.ArchiveActiveContactRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 联系人列表信息
 *
 * @author heyangyang
 * @since 2025-12-03
 */

@Service
public class ArchiveChatRelationContactService extends ServiceImpl<ArchiveChatRelationContactMapper, ArchiveChatRelation> {

    @Resource
    private ArchiveChatRelationCommonService archiveChatRelationCommonService;

    /**
     * 联系人列表信息
     *
     * @param archiveActiveContactVo 查询参数
     * @return BaseResult 响应结果
     */
    public BaseResult<Page<ArchiveActiveContactRespVo>> contactPage(ArchiveActiveContactVo archiveActiveContactVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> chatContactList = Collections.singletonList(archiveActiveContactVo.getChatContactId());
        List<ArchiveChatRelation> archiveChatRelationList = archiveChatRelationCommonService.listByChatIdAndBillIdList(
                chatContactList, archiveActiveContactVo.getBillId(), archiveActiveContactVo.getBillType(), user.getOrgId());
        setParams(archiveActiveContactVo, archiveChatRelationList, user);
        Page<ArchiveActiveContactRespVo> page = new Page<>(archiveActiveContactVo.getPageNum(), archiveActiveContactVo.getPageSize());
        Page<ArchiveActiveContactRespVo> result = baseMapper.page(page, archiveActiveContactVo);
        // 处理WhatsApp标记信息
        archiveChatRelationList(result.getRecords(), archiveChatRelationList);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 联系人列表WhatsApp标记信息
     *
     * @param records                 返回数据
     * @param archiveChatRelationList 关联关系
     */
    private void archiveChatRelationList(List<ArchiveActiveContactRespVo> records, List<ArchiveChatRelation> archiveChatRelationList) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        // 排序
        ChatArchiveUtil.sortArchiveByPrimaryWhatsapp(archiveChatRelationList);
        Map<Long, Boolean> primaryWhatsAppMap = archiveChatRelationList.stream()
                .collect(Collectors.toMap(ArchiveChatRelation::getArchiveContactId, ArchiveChatRelation::getPrimaryWhatsapp, (v1, v2) -> v1));
        for (ArchiveActiveContactRespVo r : records) {
            Boolean primaryWhatsApp = primaryWhatsAppMap.get(r.getContactId());
            if (Objects.isNull(primaryWhatsApp)) {
                r.setRelationStatus(2);
            } else if (BooleanUtil.isTrue(primaryWhatsApp)) {
                r.setRelationStatus(0);
            } else {
                r.setRelationStatus(1);
            }
        }
    }

    /**
     * 设置参数
     *
     * @param archiveActiveContactVo  查询参数
     * @param archiveChatRelationList 关联关系list
     * @param user                    当前用户
     */
    private void setParams(ArchiveActiveContactVo archiveActiveContactVo, List<ArchiveChatRelation> archiveChatRelationList, SecurityUserInfo user) {
        archiveActiveContactVo.setOrgId(user.getOrgId());

        // 设置排序
        ChatArchiveUtil.sortArchiveByPrimaryWhatsapp(archiveChatRelationList);
        List<Long> contactIdSort = archiveChatRelationList.stream().map(ArchiveChatRelation::getArchiveContactId).toList();
        archiveActiveContactVo.setContactIdSort(contactIdSort);

        // 设置模块名称
        String moduleName = SourceBillTypeConvertUtil.getModuleNameByBizSourceBillTypeEnum(BizSourceBillTypeEnum.getByValue(archiveActiveContactVo.getBillType()));
        archiveActiveContactVo.setModuleName(moduleName);
    }
}
