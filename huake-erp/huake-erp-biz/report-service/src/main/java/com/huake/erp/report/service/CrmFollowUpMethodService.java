package com.huake.erp.report.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.alibaba.excel.util.StringUtils;
import com.google.common.collect.Lists;
import com.huake.erp.business.vo.req.crm.CrmFollowUpMethodStatisticReqVo;
import com.huake.erp.business.vo.resp.crm.CrmFollowUpMethodStatisticRespVo;
import com.huake.erp.business.vo.resp.crm.CrmFollowUpMethodStatisticTitleDataRespVo;
import com.huake.erp.business.vo.resp.crm.CrmFollowUpMethodStatisticTitleRespVo;
import com.huake.erp.business.vo.resp.crm.CrmFollowUpMethodStatisticUserInfoRespVo;
import com.huake.erp.business.vo.resp.crm.CrmStatisticCountRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.vo.resp.CrmFollowUpMethodMailStatisticRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.dao.CrmFollowUpMethodMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 客户跟进方式分析表信息服务类
 *
 * @author heyangyang
 * @since 2025-04-23
 */
@Service
public class CrmFollowUpMethodService {
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private UserReportPermissionService userReportPermissionService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmFollowUpMethodMapper crmFollowUpMethodMapper;

    private static final String MAIL_RECORD_NAME = "邮件跟进";

    private static final String ONLINE_RECORD_NAME = "线上跟进";

    private static final String INTERVIEW_RECORD_NAME = "面谈跟进";

    private static final String PHONE_RECORD_NAME = "电话跟进";

    private static final String SOCIAL_MEDIA_RECORD_NAME = "社媒跟进";

    private static final String OTHER_RECORD_NAME = "其他跟进";

    /**
     * 客户跟进方式分析表信息
     *
     * @param reqVo 请求参数
     * @return BaseResult
     */
    public BaseResult<CrmFollowUpMethodStatisticRespVo> getFollowUpStatistic(CrmFollowUpMethodStatisticReqVo reqVo) {
        userReportPermissionService.setParam(reqVo);
        CrmFollowUpMethodStatisticRespVo result = new CrmFollowUpMethodStatisticRespVo();

        // 需要查询的用户信息
        List<SysUser> userList = userReportPermissionService.getQueryUserIds(reqVo);
        if (CollUtil.isNotEmpty(userList)) {
            List<Long> userIdList = userList.stream().map(SysUser::getUserId).toList();
            reqVo.setUserIdList(userIdList);
        } else {
            reqVo.setUserIdList(Collections.singletonList(-1L));
        }


        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());

        // 邮件发送信息
        List<CrmFollowUpMethodMailStatisticRespVo> mailRecordList = crmFollowUpMethodMapper.countMailRecord(reqVo);

        // 联系记录获取数据
        List<CrmContactRecord> contactRecordList = crmFollowUpMethodMapper.listContactRecord(reqVo);

        // 顶部数据填充
        result.setTopList(topDataFill(mailRecordList, contactRecordList));

        // 中间图信息统计
        setGraphStatistic(result, contactRecordList);

        // 获取标题信息
        result.setTitleList(setTitle(result.getTopList(), contactRecordList));

        // 设置用户信息
        getUserInfoStatic(userList, mailRecordList, contactRecordList, result);

        // 设置平均值信息
        setAvgData(result);

        return BaseResult.ofSuccess(result);
    }

    /**
     * 设置平均值信息
     *
     * @param result 返回数据
     */
    private void setAvgData(CrmFollowUpMethodStatisticRespVo result) {
        // 总人数
        List<CrmFollowUpMethodStatisticUserInfoRespVo> userInfoList = result.getUserInfoList();
        // 平均值信息
        List<CrmFollowUpMethodStatisticTitleDataRespVo> avgDataList = Lists.newArrayList();
        // 没有人员数据 无需设置平均值信息
        if (CollUtil.isEmpty(userInfoList)) {
            result.setAvgDataList(avgDataList);
            return;
        }

        // 获取标题信息
        CrmFollowUpMethodStatisticUserInfoRespVo userInfoResp = userInfoList.get(0);
        for (CrmFollowUpMethodStatisticTitleDataRespVo titleDataTitle : userInfoResp.getTitleDataList()) {
            CrmFollowUpMethodStatisticTitleDataRespVo avgData = new CrmFollowUpMethodStatisticTitleDataRespVo();
            BeanUtil.copyProperties(titleDataTitle, avgData);

            long sumRecord = userInfoList.stream()
                    .mapToLong(info -> sumMatchingRecords(info.getTitleDataList(), titleDataTitle))
                    .sum();

            long average = Math.round((double) sumRecord / userInfoList.size());
            avgData.setValue(average);
            avgDataList.add(avgData);
        }
        result.setAvgDataList(avgDataList);
    }

    /**
     * 计算总数
     *
     * @param dataList 数据列表
     * @param target   标题信息
     * @return 总数
     */
    private long sumMatchingRecords(List<CrmFollowUpMethodStatisticTitleDataRespVo> dataList,
                                    CrmFollowUpMethodStatisticTitleDataRespVo target) {
        return dataList.stream()
                .filter(info -> Objects.equals(info.getType(), target.getType()))
                .filter(info -> StringUtils.equals(info.getName(), target.getName()))
                .mapToLong(CrmFollowUpMethodStatisticTitleDataRespVo::getValue)
                .sum();
    }

    /**
     * 设置表格用户信息
     *
     * @param userList          用户信息
     * @param mailRecordList    邮件跟进信息
     * @param contactRecordList 联系记录
     * @param result            返回数据
     */
    private void getUserInfoStatic(List<SysUser> userList,
                                   List<CrmFollowUpMethodMailStatisticRespVo> mailRecordList,
                                   List<CrmContactRecord> contactRecordList,
                                   CrmFollowUpMethodStatisticRespVo result) {
        // 没有数据 无需展示人员信息
        if (CollUtil.isEmpty(userList) && CollUtil.isEmpty(mailRecordList)) {
            result.setUserInfoList(Lists.newArrayList());
            return;
        }

        // 所有标题信息
        List<CrmFollowUpMethodStatisticTitleRespVo> titleList = result.getTitleList();

        // 用户以及部门信息
        List<SysUserDeptRespVo> userDeptList = sysDeptService.getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(),
                userList.stream().map(SysUser::getUserId).collect(Collectors.toSet()));

        List<CrmFollowUpMethodStatisticUserInfoRespVo> userInfoList = Lists.newArrayList();
        for (SysUser sysUser : userList) {
            CrmFollowUpMethodStatisticUserInfoRespVo userInfoRespVo = new CrmFollowUpMethodStatisticUserInfoRespVo();
            userInfoRespVo.setUserId(sysUser.getUserId());
            userInfoRespVo.setRealName(sysUser.getRealName());
            userInfoRespVo.setTitleDataList(Lists.newArrayList());

            List<CrmFollowUpMethodStatisticTitleDataRespVo> titleDataList = Lists.newArrayList();
            long mailCount = mailRecordList.stream()
                    .filter(mailRecord -> mailRecord.getUserId().equals(sysUser.getUserId()))
                    .map(CrmFollowUpMethodMailStatisticRespVo::getCount).findAny().orElse(0);
            // 邮件跟进数据统计
            if (CollUtil.isNotEmpty(mailRecordList)) {
                CrmFollowUpMethodStatisticTitleDataRespVo mailRespVo = new CrmFollowUpMethodStatisticTitleDataRespVo();
                mailRespVo.setType(1);
                mailRespVo.setName(MAIL_RECORD_NAME);
                mailRespVo.setValue(mailCount);
                titleDataList.add(mailRespVo);
            }

            // 联系记录统计跟进
            for (CrmFollowUpMethodStatisticTitleRespVo crmFollowUpMethodStatisticTitleRespVo : titleList) {
                // 其他跟进特殊处理
                if (OTHER_RECORD_NAME.equals(crmFollowUpMethodStatisticTitleRespVo.getName())) {
                    CrmFollowUpMethodStatisticTitleDataRespVo contactRespVo = new CrmFollowUpMethodStatisticTitleDataRespVo();
                    contactRespVo.setType(2);
                    contactRespVo.setName(OTHER_RECORD_NAME);
                    long count = contactRecordList.stream()
                            .filter(contact -> StringUtils.equals(contact.getFollowUpModeName(), crmFollowUpMethodStatisticTitleRespVo.getName()))
                            .filter(contact -> contact.getCreateBy().equals(sysUser.getUserId()))
                            .count();
                    contactRespVo.setValue(count);
                    titleDataList.add(contactRespVo);
                    continue;
                }

                // 线上跟进其他方式处理
                for (String subName : crmFollowUpMethodStatisticTitleRespVo.getSubNameList()) {
                    CrmFollowUpMethodStatisticTitleDataRespVo contactRespVo = new CrmFollowUpMethodStatisticTitleDataRespVo();
                    contactRespVo.setType(2);
                    contactRespVo.setName(subName);
                    long count = contactRecordList.stream()
                            .filter(contact -> StringUtils.equals(contact.getFollowUpModeName(), crmFollowUpMethodStatisticTitleRespVo.getName()))
                            .filter(contact -> contact.getCreateBy().equals(sysUser.getUserId()))
                            .filter(contact -> StringUtils.equals(contact.getContactTypeName(), subName))
                            .count();
                    contactRespVo.setValue(count);
                    titleDataList.add(contactRespVo);
                }
            }
            userInfoRespVo.setTitleDataList(titleDataList);

            // 设置总数
            long contactCount = contactRecordList.stream()
                    .filter(contactRecord -> contactRecord.getCreateBy().equals(sysUser.getUserId()))
                    .count();
            userInfoRespVo.setTotalRecordCount(mailCount + contactCount);

            // 设置部门
            String deptName = userDeptList.stream()
                    .filter(userDept -> userDept.getUserId().equals(sysUser.getUserId()))
                    .flatMap(ud -> ud.getDepts().stream())
                    .map(SysDept::getDeptName).distinct().collect(Collectors.joining(StrPool.COMMA));
            userInfoRespVo.setDeptName(deptName);

            userInfoList.add(userInfoRespVo);
        }

        // 排序调整
        userInfoList.sort(Comparator.comparing(CrmFollowUpMethodStatisticUserInfoRespVo::getTotalRecordCount).reversed());

        // 过滤所有数据全部为0的人员
        userInfoList = userInfoList.stream()
                .filter(userInfo -> userInfo.getTotalRecordCount() > 0)
                .collect(Collectors.toList());
        result.setUserInfoList(userInfoList);
    }

    /**
     * 设置表格标题
     *
     * @param titleList 标题信息
     * @param contactRecordList 联系记录
     * @return 表格标题信息
     */
    private List<CrmFollowUpMethodStatisticTitleRespVo> setTitle(List<CrmStatisticCountRespVo> titleList,
                                                                 List<CrmContactRecord> contactRecordList) {
        List<CrmFollowUpMethodStatisticTitleRespVo> result = Lists.newArrayList();

        for (CrmStatisticCountRespVo crmFollowUpMethodStatisticTitleRespVo : titleList) {
            if (MAIL_RECORD_NAME.equals(crmFollowUpMethodStatisticTitleRespVo.getName())) {
                // 邮件标题
                CrmFollowUpMethodStatisticTitleRespVo mail = new CrmFollowUpMethodStatisticTitleRespVo();
                mail.setName(MAIL_RECORD_NAME);
                mail.setSubNameList(Lists.newArrayList());
                result.add(0, mail);
                continue;
            }
            // 在线跟进
            result.add(setContactTitleName(crmFollowUpMethodStatisticTitleRespVo.getName(), contactRecordList));
        }
        return result;
    }

    /**
     * 设置联系记录标题信息
     *
     * @param contactRecordName 一级大类目
     * @param contactRecordList 联系记录数据
     * @return 联系记录标题
     */
    private CrmFollowUpMethodStatisticTitleRespVo setContactTitleName(String contactRecordName, List<CrmContactRecord> contactRecordList) {
        CrmFollowUpMethodStatisticTitleRespVo contactTitle = new CrmFollowUpMethodStatisticTitleRespVo();
        contactTitle.setName(contactRecordName);

        // 其他跟进无需二级菜单
        if (OTHER_RECORD_NAME.equals(contactRecordName)) {
            contactTitle.setSubNameList(Lists.newArrayList());
            return contactTitle;
        }

        List<String> onlineSubNameList = contactRecordList.stream()
                .filter(contactRecord -> StringUtils.equals(contactRecord.getFollowUpModeName(), contactRecordName))
                .map(CrmContactRecord::getContactTypeName).distinct().toList();
        contactTitle.setSubNameList(onlineSubNameList);
        return contactTitle;
    }

    /**
     * 中间统计图信息统计
     *
     * @param result            要返回的数据
     * @param contactRecordList 联系记录
     */
    private void setGraphStatistic(CrmFollowUpMethodStatisticRespVo result, List<CrmContactRecord> contactRecordList) {
        // 获取线上跟进数据
        result.setOnlineList(getContactDataList(contactRecordList, ONLINE_RECORD_NAME));
        // 获取面谈跟进
        result.setInterviewList(getContactDataList(contactRecordList, INTERVIEW_RECORD_NAME));
        // 获取面谈跟进
        result.setPhoneList(getContactDataList(contactRecordList, PHONE_RECORD_NAME));
        // 获取面谈跟进
        result.setSocialMediaList(getContactDataList(contactRecordList, SOCIAL_MEDIA_RECORD_NAME));
    }

    /**
     * 跟进数据获取
     *
     * @param contactRecordList 客户联系记录
     * @param followUpModeName  匹配到的数据
     * @return 线上跟进数据
     */
    private List<CrmStatisticCountRespVo> getContactDataList(List<CrmContactRecord> contactRecordList, String followUpModeName) {
        List<CrmStatisticCountRespVo> result = Lists.newArrayList();
        // 过滤有效数据
        List<CrmContactRecord> list = contactRecordList.stream()
                .filter(contactRecord -> StringUtils.equals(contactRecord.getFollowUpModeName(), followUpModeName))
                .toList();
        if (CollUtil.isEmpty(list)) {
            return result;
        }
        // 总数量
        BigDecimal size = BigDecimal.valueOf(list.size());
        Map<String, List<CrmContactRecord>> contactNameMap = list.stream().collect(Collectors.groupingBy(CrmContactRecord::getContactTypeName));
        for (Map.Entry<String, List<CrmContactRecord>> entry : contactNameMap.entrySet()) {
            CrmStatisticCountRespVo countRespVo = new CrmStatisticCountRespVo();
            countRespVo.setCount(entry.getValue().size());
            countRespVo.setName(entry.getKey());
            if (size.compareTo(BigDecimal.ZERO) > 0) {
                countRespVo.setProportion(BigDecimal.valueOf(countRespVo.getCount()).multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                        .divide(size, 2, RoundingMode.HALF_UP));
            }
            result.add(countRespVo);
        }

        // 排序
        result.sort((o1, o2) -> o2.getCount() - o1.getCount());
        return result;
    }

    /**
     * 顶部数据填充
     *
     * @param mailRecordList    邮件联系记录
     * @param contactRecordList 客户联系记录
     * @return 顶部数据
     */
    private List<CrmStatisticCountRespVo> topDataFill(List<CrmFollowUpMethodMailStatisticRespVo> mailRecordList,
                                                      List<CrmContactRecord> contactRecordList) {
        // 获取全部的跟进方式 页面显示所有
        List<CrmStatisticCountRespVo> topRespVo = getTopNameInfo();

        Optional<Integer> reduce = mailRecordList.stream().map(CrmFollowUpMethodMailStatisticRespVo::getCount).reduce(Integer::sum);
        int mailSize = reduce.orElse(0);
        int recordCount = mailSize + contactRecordList.size();

        // 填充顶部模块数据
        for (CrmStatisticCountRespVo crmFollowUpMethodStatisticTopRespVo : topRespVo) {
            // 顶部邮件信息
            if (MAIL_RECORD_NAME.equals(crmFollowUpMethodStatisticTopRespVo.getName())) {
                crmFollowUpMethodStatisticTopRespVo.setCount(mailSize);
                if (recordCount == 0) {
                    continue;
                }
                crmFollowUpMethodStatisticTopRespVo.setProportion(BigDecimal.valueOf(mailSize)
                        .multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                        .divide(BigDecimal.valueOf(recordCount), 2, RoundingMode.HALF_UP));
                continue;
            }

            // 联系记录信息
            int size = contactRecordList.stream()
                    .filter(contactRecord -> StringUtils.equals(contactRecord.getFollowUpModeName(), crmFollowUpMethodStatisticTopRespVo.getName()))
                    .toList().size();
            crmFollowUpMethodStatisticTopRespVo.setCount(size);
            if (recordCount == 0) {
                continue;
            }
            crmFollowUpMethodStatisticTopRespVo.setProportion(BigDecimal.valueOf(size)
                    .multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                    .divide(BigDecimal.valueOf(recordCount), 2, RoundingMode.HALF_UP));
        }
        // 按照数量排序
        topRespVo.sort((o1, o2) -> o2.getCount() - o1.getCount());
        return topRespVo;
    }

    /**
     * 获取顶部数据名称信息
     *
     * @return 获取顶部名称信息
     */
    private List<CrmStatisticCountRespVo> getTopNameInfo() {
        List<SysDictData> dictDataList = dictTypeService.getDictDatas(DictDataEnum.FOLLOW_UP_TYPE.getDictType());
        List<String> dictDataNameList = dictDataList.stream().map(SysDictData::getDictLabel).sorted().collect(Collectors.toList());
        dictDataNameList.add(MAIL_RECORD_NAME);

        List<CrmStatisticCountRespVo> result = Lists.newArrayList();
        for (String followName : dictDataNameList) {
            CrmStatisticCountRespVo topResult = new CrmStatisticCountRespVo();
            topResult.setName(followName);
            result.add(topResult);
        }
        return result;
    }
}
