package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.dao.ArchiveChatRelationMapper;
import com.huake.erp.common.entity.ArchiveChatRelation;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 查询公共服务类
 *
 * @author heyangyang
 * @since 2025-12-01
 */

@Service
public class ArchiveChatRelationCommonService extends ServiceImpl<ArchiveChatRelationMapper, ArchiveChatRelation> {

    /**
     * 根据档案id和档案类型查询已关联数据
     *
     * @param billIdList 档案id集合
     * @param billType   档案类型
     * @param orgId      组织id
     * @return 档案与聊天关系列表
     */
    public List<ArchiveChatRelation> listByArchiveIdAndArchiveType(List<Long> billIdList, Integer billType, Long orgId) {
        if (CollUtil.isEmpty(billIdList)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .in(ArchiveChatRelation::getBillId, billIdList)
                .eq(ArchiveChatRelation::getBillType, billType)
                .eq(ArchiveChatRelation::getOrgId, orgId);
        return list(queryWrapper);
    }

    /**
     * 根据档案联系人id和档案类型查询已关联数据
     *
     * @param archiveContactIdList 档案联系人id集合
     * @param billType             档案类型
     * @param orgId                组织id
     * @return 档案与聊天关系列表
     */
    public List<ArchiveChatRelation> listByArchiveContactIdAndArchiveType(List<Long> archiveContactIdList, Integer billType, Long orgId) {
        if (CollUtil.isEmpty(archiveContactIdList)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .in(ArchiveChatRelation::getArchiveContactId, archiveContactIdList)
                .eq(ArchiveChatRelation::getBillType, billType)
                .eq(ArchiveChatRelation::getOrgId, orgId);
        return list(queryWrapper);
    }

    /**
     * 根据聊天联系人id查询已关联数据
     *
     * @param chatContactIdList 聊天联系人id集合
     * @param billType          档案类型
     * @param orgId             组织id
     * @return 档案与聊天关系列表
     */
    public List<ArchiveChatRelation> listByChatIdContactIdAndArchiveType(List<Long> chatContactIdList, Integer billType, Long orgId) {
        if (CollUtil.isEmpty(chatContactIdList)) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .in(ArchiveChatRelation::getChatContactId, chatContactIdList)
                .eq(Objects.nonNull(billType), ArchiveChatRelation::getBillType, billType)
                .eq(ArchiveChatRelation::getOrgId, orgId);
        return list(queryWrapper);
    }


    /**
     * 获取主Whatsapp账号关联信息
     *
     * @param billId     档案id
     * @param billType   档案类型
     * @param chatNumber whatsapp号信息
     * @param orgId      组织id
     * @return 主Whatsapp账号关联信息
     */
    public List<ArchiveChatRelation> listPrimaryArchiveWhatsappList(Long billId, Integer billType, String chatNumber, Long orgId) {
        if (ObjectUtil.hasNull(billId, billType, chatNumber, orgId)) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .eq(ArchiveChatRelation::getBillId, billId)
                .eq(ArchiveChatRelation::getBillType, billType)
                .eq(ArchiveChatRelation::getChatNumber, chatNumber)
                .eq(ArchiveChatRelation::getPrimaryWhatsapp, true)
                .eq(ArchiveChatRelation::getOrgId, orgId);
        return list(queryWrapper);
    }

    /**
     * 获取主Whatsapp账号关联信息
     *
     * @param chatContactId    WhatsApp联系人id
     * @param archiveContactId 档案联系人信息
     * @param billType         档案类型
     * @return 关联信息
     */
    public List<ArchiveChatRelation> listByChatIdContactIdAndArchiveIdType(Long chatContactId, Long archiveContactId, Integer billType, Long orgId) {
        if (chatContactId == null || archiveContactId == null || orgId == null) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .eq(ArchiveChatRelation::getChatContactId, chatContactId)
                .eq(Objects.nonNull(billType), ArchiveChatRelation::getBillType, billType)
                .eq(ArchiveChatRelation::getArchiveContactId, archiveContactId)
                .eq(ArchiveChatRelation::getOrgId, orgId);
        return list(queryWrapper);
    }

    /**
     * 根据档案id列表查询已关联数据
     *
     * @param chatContactIdList 联系人id集合
     * @param billType          档案类型
     * @param orgId             组织id
     * @return 档案与聊天关系列表
     */
    public List<ArchiveChatRelation> listByBillIdList(List<Long> chatContactIdList, Integer billType, Long orgId) {
        if (CollUtil.isEmpty(chatContactIdList)) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .in(ArchiveChatRelation::getChatContactId, chatContactIdList)
                .eq(Objects.nonNull(billType), ArchiveChatRelation::getBillType, billType)
                .eq(ArchiveChatRelation::getOrgId, orgId);
        return list(queryWrapper);
    }

    /**
     * 根据档案id列表查询已关联数据
     *
     * @param chatContactIdList 联系人id集合
     * @param billType          档案类型
     * @param orgId             组织id
     * @return 档案与聊天关系列表
     */
    public List<ArchiveChatRelation> listByChatIdAndBillIdList(List<Long> chatContactIdList, Long billId, Integer billType, Long orgId) {
        if (ObjectUtil.hasNull(billId, billType, orgId) || CollUtil.isEmpty(chatContactIdList)) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .in(ArchiveChatRelation::getChatContactId, chatContactIdList)
                .eq(ArchiveChatRelation::getBillId, billId)
                .eq(Objects.nonNull(billType), ArchiveChatRelation::getBillType, billType)
                .eq(ArchiveChatRelation::getOrgId, orgId);
        return list(queryWrapper);
    }

    /**
     * 根据聊天联系人id列表删除
     *
     * @param chatContactIdList 聊天联系人id集合
     * @param orgIdList         组织id集合
     */
    public void removeByChatContactIdList(List<Long> chatContactIdList, List<Long> orgIdList) {
        if (CollUtil.isEmpty(chatContactIdList)) {
            return;
        }
        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .in(ArchiveChatRelation::getChatContactId, chatContactIdList)
                .in(CollUtil.isNotEmpty(orgIdList), ArchiveChatRelation::getOrgId, orgIdList);
        remove(queryWrapper);
    }

    /**
     * 根据档案联系人id列表删除
     *
     * @param archiveContactIdList 档案联系人id集合
     * @param orgId                组织id
     */
    public void removeByArchiveContactIdList(List<Long> archiveContactIdList, Long orgId) {
        if (CollUtil.isEmpty(archiveContactIdList) || Objects.isNull(orgId)) {
            return;
        }
        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .in(ArchiveChatRelation::getArchiveContactId, archiveContactIdList)
                .eq(ArchiveChatRelation::getOrgId, orgId);
        remove(queryWrapper);
    }

    /**
     * 根据档案id列表删除
     *
     * @param billIdList 档案id集合
     * @param billType   档案类型
     * @param orgId      组织id
     */
    public void removeByBillIdList(List<Long> billIdList, Integer billType, Long orgId) {
        if (CollUtil.isEmpty(billIdList) || Objects.isNull(orgId)) {
            return;
        }
        LambdaQueryWrapper<ArchiveChatRelation> queryWrapper = new LambdaQueryWrapper<ArchiveChatRelation>()
                .in(ArchiveChatRelation::getBillId, billIdList)
                .eq(ArchiveChatRelation::getBillType, billType)
                .eq(ArchiveChatRelation::getOrgId, orgId);
        remove(queryWrapper);
    }
}
