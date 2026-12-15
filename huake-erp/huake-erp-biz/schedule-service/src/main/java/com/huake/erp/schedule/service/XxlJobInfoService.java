package com.huake.erp.schedule.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.job.entity.XxlJobInfo;
import com.huake.erp.job.entity.XxlJobRelation;
import com.huake.erp.job.enums.GlueTypeEnum;
import com.huake.erp.job.enums.XxlJobExecutorBlockStrategyEnum;
import com.huake.erp.job.enums.XxlJobExecutorRouteStrategyEnum;
import com.huake.erp.job.enums.XxlJobMisfireStrategyEnum;
import com.huake.erp.job.enums.XxlJobScheduleTypeEnum;
import com.huake.erp.job.vo.XxlJobInsertVo;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.schedule.dao.XxlJobMapper;
import com.huake.erp.schedule.util.CronGeneratorUtil;
import com.huake.erp.schedule.vo.ScheduleExecutorParamVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * xxl-job任务信息
 *
 * @author lwk
 * @date 2024/10/10
 */
@Slf4j
@Service
public class XxlJobInfoService extends ServiceImpl<XxlJobMapper, XxlJobInfo> {

    @Resource
    private XxlJobRelationService xxlJobRelationService;


    @Value("${huake.erp.schedule.groupId:3}")
    private Integer groupId;

    /**
     * 新增xxl-job任务信息
     *
     * @param xxlJobInfo xxl-job任务信息
     * @return int
     */
    public int insert(XxlJobInfo xxlJobInfo) {
        return this.baseMapper.insert(xxlJobInfo);
    }

    /**
     * 新增系统类型的xxl-job任务信息
     *
     * @param xxlJobInsertVo xxl-job任务Vo
     * @return int
     */
    public void insertXxlJobAndRelation(XxlJobInsertVo xxlJobInsertVo) {
        // 保存xxl-job任务信息
        XxlJobInfo xxlJobInfo = buildXxlJobInfo(xxlJobInsertVo);
        insert(xxlJobInfo);
        // 保存xxl-job关联信息
        XxlJobRelation xxlJobRelation = new XxlJobRelation();
        xxlJobRelation.setId(IdWorker.getId());
        xxlJobRelation.setJobId(xxlJobInfo.getId());
        xxlJobRelation.setRelationId(xxlJobInsertVo.getObjectId());
        xxlJobRelationService.save(xxlJobRelation);
    }

    /**
     * 批量新增系统类型的xxl-job任务信息
     *
     * @param xxlJobInsertVos xxl-job任务Vo集合
     * @return int
     */
    public void batchInsertXxlJobAndRelation(List<XxlJobInsertVo> xxlJobInsertVos) {
        if (CollUtil.isEmpty(xxlJobInsertVos)) {
            throw new ServiceException(AdminErrorCode.XXL_JOB_TASK_INFORMATION_CANNOT_BE_EMPTY);
        }
        List<XxlJobInfo> xxlJobInfos = new ArrayList<>();
        Map<Long, XxlJobInfo> xxlJobInfoMap = new HashMap<>();
        for (XxlJobInsertVo xxlJobInsertVo : xxlJobInsertVos) {
            XxlJobInfo xxlJobInfo = buildXxlJobInfo(xxlJobInsertVo);
            xxlJobInfos.add(xxlJobInfo);
            xxlJobInfoMap.put(xxlJobInsertVo.getObjectId(), xxlJobInfo);
        }
        batchInsert(xxlJobInfos);
        // 保存xxl-job关联信息
        List<XxlJobRelation> xxlJobRelations = new ArrayList<>();
        for (Map.Entry<Long, XxlJobInfo> xxlJobInfoEntry : xxlJobInfoMap.entrySet()) {
            XxlJobRelation xxlJobRelation = new XxlJobRelation();
            xxlJobRelation.setId(IdWorker.getId());
            xxlJobRelation.setJobId(xxlJobInfoEntry.getValue().getId());
            xxlJobRelation.setRelationId(xxlJobInfoEntry.getKey());
            xxlJobRelations.add(xxlJobRelation);
        }
        xxlJobRelationService.getBaseMapper().batchInsert(xxlJobRelations);
    }

    /**
     * 批量新增xxl-job任务信息
     *
     * @param xxlJobInfos xxl-job任务信息
     * @return int
     */
    public int batchInsert(List<XxlJobInfo> xxlJobInfos) {
        return this.baseMapper.batchInsert(xxlJobInfos);
    }

    /**
     * 删除xxl-job任务信息
     *
     * @param id 主键id
     * @return int
     */
    public int delete(Integer id) {
        return this.baseMapper.deleteById(id);
    }


    public void deleteXxlJobAndRelation(List<Long> relationIds) {
        List<XxlJobRelation> xxlJobRelations = xxlJobRelationService.getXxlJobRelationByRelationIds(relationIds);
        if (CollUtil.isEmpty(xxlJobRelations)) {
            return;
        }
        // 删除xxl-job信息
        List<Integer> xxlJobIds = xxlJobRelations.stream().map(XxlJobRelation::getJobId).collect(Collectors.toList());
        batchDelete(xxlJobIds);
        // 删除xxl-job关联信息
        List<Long> ids = xxlJobRelations.stream().map(XxlJobRelation::getId).collect(Collectors.toList());
        xxlJobRelationService.deleteByIds(ids);
    }

    /**
     * 批量删除xxl-job任务信息
     *
     * @param ids 主键id
     * @return int
     */
    public int batchDelete(List<Integer> ids) {
        return this.baseMapper.deleteByIds(ids);
    }

    /**
     * 批量删除xxl-job任务信息
     *
     * @param jobGroupId 任务组id
     * @return int
     */
    public int batchDeleteByGroupId(Integer jobGroupId) {
        return this.baseMapper.batchDeleteByDate(jobGroupId);
    }

    /**
     * 构建xxl-job任务信息
     *
     * @param xxlJobInsertVo xxl-job任务信息Vo
     * @return {@link List }<{@link XxlJobInfo }>
     */
    public XxlJobInfo buildXxlJobInfo(XxlJobInsertVo xxlJobInsertVo) {
        XxlJobInfo xxlJobInfo = new XxlJobInfo();
        xxlJobInfo.setJobGroup(groupId);
        xxlJobInfo.setJobDesc(String.join("_", xxlJobInsertVo.getObjTypeEnum().getObjName(), DateUtil.format(xxlJobInsertVo.getTriggerTime(), DatePattern.PURE_DATETIME_PATTERN)));
        Date date = new Date();
        xxlJobInfo.setAddTime(date);
        xxlJobInfo.setUpdateTime(date);
        xxlJobInfo.setGlueUpdatetime(date);
        xxlJobInfo.setAuthor("系统生成");
        // 调度类型
        xxlJobInfo.setScheduleType(XxlJobScheduleTypeEnum.CRON.name());
        xxlJobInfo.setScheduleConf(CronGeneratorUtil.generateCronExpression(xxlJobInsertVo.getTriggerTime()));
        // 调度过期策略
        xxlJobInfo.setMisfireStrategy(XxlJobMisfireStrategyEnum.DO_NOTHING.name());
        // 执行器路由策略
        xxlJobInfo.setExecutorRouteStrategy(XxlJobExecutorRouteStrategyEnum.FIRST.name());
        // 执行器，任务Handler名称
        xxlJobInfo.setExecutorHandler("scheduleCommonHandler");
        // 执行器，任务参数
        ScheduleExecutorParamVo executorParamVo = new ScheduleExecutorParamVo();
        executorParamVo.setObjectId(xxlJobInsertVo.getObjectId());
        executorParamVo.setObjectType(xxlJobInsertVo.getObjTypeEnum().getObjType());
        executorParamVo.setTriggerTime(xxlJobInsertVo.getTriggerTime());
        String executorParamStr = JSON.toJSONString(executorParamVo);
        xxlJobInfo.setExecutorParam(executorParamStr);
        // 阻塞处理策略
        xxlJobInfo.setExecutorBlockStrategy(XxlJobExecutorBlockStrategyEnum.SERIAL_EXECUTION.name());
        xxlJobInfo.setGlueType(GlueTypeEnum.BEAN.name());
        xxlJobInfo.setGlueRemark("1");
        xxlJobInfo.setTriggerStatus(1);
        xxlJobInfo.setTriggerNextTime(xxlJobInsertVo.getTriggerTime().getTime());
        return xxlJobInfo;
    }
}
