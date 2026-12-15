package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqInquiryPersonMapper;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryBaseVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售、采购询价单参与人、采购负责人关联表(InqInquiryPerson)表实体类(InqInquiryPerson)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Service
public class InqInquiryPersonService extends ServiceImpl<InqInquiryPersonMapper, InqInquiryPerson> {

    @Resource
    private SysUserService sysUserService;

    public Map<Long, List<InqInquiryPerson>> purParticipantsMap(List<Long> ids) {
        List<InqInquiryPerson> participants = purParticipants(ids);
        if (CollUtil.isEmpty(participants)) {
            return new HashMap<>();
        }
        return participants.stream().collect(Collectors.groupingBy(InqInquiryPerson::getPurInquiryId));
    }

    public List<InqInquiryPerson> purParticipants(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return CollUtil.newArrayList();
        }
        return baseMapper.purParticipants(ids);
    }

    public void editParticipants(InqPurInquiryPersonReqVo reqVo) {
        Long saleInquiryId = reqVo.getSaleInquiryId();
        Long purInquiryId = reqVo.getPurInquiryId();
        remove(new LambdaQueryWrapper<InqInquiryPerson>()
                .eq(InqInquiryPerson::getSaleInquiryId, saleInquiryId)
                .eq(InqInquiryPerson::getPurInquiryId, purInquiryId));
        List<Long> userIds = reqVo.getUserIds();
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        List<InqInquiryPerson> participants = userIds.stream().map(userId -> {
            InqInquiryPerson participant = new InqInquiryPerson();
            participant.setId(IdWorker.getId());
            participant.setUserId(userId);
            participant.setSaleInquiryId(saleInquiryId);
            participant.setPurInquiryId(purInquiryId);
            participant.setOrgId(reqVo.getOrgId());
            return participant;
        }).collect(Collectors.toList());
        saveBatch(participants);
    }

    /**
     * 获取参与人信息
     *
     * @param saleInquiryId 询价单id
     * @param purInquiryId  采购询价单id
     */
    public List<SysUser> getParticipantList(Long saleInquiryId, Long purInquiryId) {
        List<InqInquiryPerson> personList = list(new LambdaQueryWrapper<InqInquiryPerson>()
                .select(InqInquiryPerson::getUserId)
                .eq(Objects.nonNull(saleInquiryId), InqInquiryPerson::getSaleInquiryId, saleInquiryId)
                .eq(Objects.nonNull(purInquiryId), InqInquiryPerson::getPurInquiryId, purInquiryId));
        if (CollUtil.isEmpty(personList)) {
            return CollUtil.newArrayList();
        }
        List<Long> userIdList = personList.stream().map(InqInquiryPerson::getUserId).toList();
        return sysUserService.listByIds(userIdList);
    }

    /**
     * 设置参与人名称
     *
     * @param records               记录
     * @param inquiryIdFunc         询价单id
     * @param participantNameFunc   设置参与人名称
     * @param bizSourceBillTypeEnum 业务单据类型
     * @param <T>                   泛型
     */
    public <T> void setParticipantName(List<T> records, Function<T, Long> inquiryIdFunc, BiConsumer<T, String> participantNameFunc,
                                       BizSourceBillTypeEnum bizSourceBillTypeEnum) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> inquiryIdList = records.stream().map(inquiryIdFunc).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(inquiryIdList)) {
            return;
        }

        // 查询参与人信息
        LambdaQueryWrapper<InqInquiryPerson> queryWrapper = new LambdaQueryWrapper<InqInquiryPerson>()
                .in(Objects.equals(bizSourceBillTypeEnum.getValue(), BizSourceBillTypeEnum.INQ_SALE_INQUIRY.getValue()), InqInquiryPerson::getSaleInquiryId, inquiryIdList)
                .in(Objects.equals(bizSourceBillTypeEnum.getValue(), BizSourceBillTypeEnum.INQ_PUR_INQUIRY.getValue()), InqInquiryPerson::getPurInquiryId, inquiryIdList);
        List<InqInquiryPerson> inqInquiryPersonList = list(queryWrapper);

        // 如果没有找到参与人信息，直接返回
        if (CollUtil.isEmpty(inqInquiryPersonList)) {
            return;
        }

        List<Long> userIdList = inqInquiryPersonList.stream().map(InqInquiryPerson::getUserId).toList();
        List<SysUser> userList = sysUserService.listByIds(userIdList);

        // 创建用户ID到用户信息的映射，提高查找效率
        Map<Long, SysUser> userMap = userList.stream().collect(Collectors.toMap(SysUser::getUserId, user -> user));

        // 根据业务类型选择正确的分组字段
        Function<InqInquiryPerson, Long> inquiryIdExtractor =
                Objects.equals(bizSourceBillTypeEnum.getValue(), BizSourceBillTypeEnum.INQ_SALE_INQUIRY.getValue()) ?
                        InqInquiryPerson::getSaleInquiryId : InqInquiryPerson::getPurInquiryId;

        // 按询价单ID分组参与人信息
        Map<Long, List<InqInquiryPerson>> inquiryPersonMap = inqInquiryPersonList.stream()
                .collect(Collectors.groupingBy(inquiryIdExtractor));

        // 为每条记录设置参与人名称
        for (T r : records) {
            Long inquiryId = inquiryIdFunc.apply(r);
            List<InqInquiryPerson> inquiryPersonList = inquiryPersonMap.get(inquiryId);
            if (CollUtil.isEmpty(inquiryPersonList)) {
                continue;
            }

            // 获取参与人姓名并用逗号连接
            String participantName = inquiryPersonList.stream()
                    .map(InqInquiryPerson::getUserId)
                    .map(userMap::get)
                    .filter(Objects::nonNull)
                    .map(SysUser::getRealName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining(","));

            participantNameFunc.accept(r, participantName);
        }
    }

    /**
     * 保存参与人信息
     *
     * @param base      询价单基础信息
     * @param inquiryId 询价单ID
     * @param user      当前用户
     */
    public void saveInquiryPerson(InqSaleInquiryBaseVo base, Long inquiryId, SecurityUserInfo user) {
        List<Long> participantByList = base.getParticipantByList();
        if (CollUtil.isEmpty(participantByList)) {
            return;
        }

        List<InqInquiryPerson> inqInquiryPersonList = participantByList.stream().map(userId -> {
            InqInquiryPerson inqInquiryPerson = new InqInquiryPerson();
            inqInquiryPerson.setId(IdWorker.getId());
            inqInquiryPerson.setSaleInquiryId(inquiryId);
            inqInquiryPerson.setUserId(userId);
            inqInquiryPerson.setOrgId(user.getOrgId());
            inqInquiryPerson.setTenantId(user.getTenantId());
            return inqInquiryPerson;
        }).toList();
        baseMapper.insertBatchSomeColumn(inqInquiryPersonList);
    }

    /**
     * 修改参与人信息
     *
     * @param inqSaleInquiry    询价单ID
     * @param participantByList 参与人ID列表
     */
    public void updateInquiryPerson(InqSaleInquiry inqSaleInquiry, List<Long> participantByList) {
        List<InqInquiryPerson> personList = list(new LambdaQueryWrapper<InqInquiryPerson>()
                .select(InqInquiryPerson::getUserId).select(InqInquiryPerson::getId)
                .eq(InqInquiryPerson::getSaleInquiryId, inqSaleInquiry.getInquiryId()));

        // 需要删除的参与人ID列表
        List<Long> removeIdList = personList.stream()
                .filter(person -> !participantByList.contains(person.getUserId()))
                .map(InqInquiryPerson::getId).toList();

        // 需要新增加的参与人信息
        List<Long> dbUserIdList = personList.stream().map(InqInquiryPerson::getUserId).toList();
        List<Long> addUserIdList = participantByList.stream().filter(userId -> !dbUserIdList.contains(userId)).toList();
        List<InqInquiryPerson> addInqInquiryPersonList = new ArrayList<>();
        for (Long userId : addUserIdList) {
            InqInquiryPerson inqInquiryPerson = new InqInquiryPerson();
            inqInquiryPerson.setId(IdWorker.getId());
            inqInquiryPerson.setSaleInquiryId(inqSaleInquiry.getInquiryId());
            inqInquiryPerson.setPurInquiryId(inqSaleInquiry.getPurInquiryId());
            inqInquiryPerson.setUserId(userId);
            inqInquiryPerson.setOrgId(inqSaleInquiry.getOrgId());
            inqInquiryPerson.setTenantId(inqSaleInquiry.getTenantId());
            addInqInquiryPersonList.add(inqInquiryPerson);
        }

        if (CollUtil.isNotEmpty(removeIdList)) {
            removeByIds(removeIdList);
        }

        if (CollUtil.isNotEmpty(addInqInquiryPersonList)) {
            baseMapper.insertBatchSomeColumn(addInqInquiryPersonList);
        }
    }

    /**
     * 获取参与人列表
     *
     * @param inquiryIdList 询价单列表
     * @return 参与人列表
     */
    public List<InqInquiryPerson> getInquiryPersonList(List<Long> inquiryIdList) {
        if (CollUtil.isEmpty(inquiryIdList)) {
            return Lists.newArrayList();
        }

        LambdaQueryWrapper<InqInquiryPerson> queryWrapper = new LambdaQueryWrapper<InqInquiryPerson>()
                .select(InqInquiryPerson::getUserId, InqInquiryPerson::getSaleInquiryId)
                .in(InqInquiryPerson::getSaleInquiryId, inquiryIdList);
        return list(queryWrapper);
    }
}
