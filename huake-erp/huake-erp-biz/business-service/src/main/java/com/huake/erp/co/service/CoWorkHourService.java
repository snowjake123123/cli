package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.vo.req.work.CoWorkHourManagerReqVo;
import com.huake.erp.co.vo.req.work.CoWorkHourReqVo;
import com.huake.erp.co.vo.req.work.CoWorkItemReqVo;
import com.huake.erp.co.vo.resp.work.CoWorkHourManagerPageRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkHourPageRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkItemPageRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.PlanStateEnum;
import com.huake.erp.model.base.enums.WorkHourBaseEnum;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 工时管理 服务实现类
 *
 * @author zhangfan
 * @since 2024-05-15
 */
@Service
public class CoWorkHourService {
    @Resource
    private CoPlanManageService coPlanManageService;

    @Resource
    private CoTaskManageService coTaskManageService;

    @Resource
    private SysUserQueryService sysUserQueryService;

    /**
     * 分页查询计划/任务维度的工时统计
     *
     * @param req 查询条件
     * @return 统计结果
     */
    public BaseResult<Page<CoWorkHourPageRespVo>> statistics(CoWorkHourReqVo req) {
        List<CoWorkHourPageRespVo> allData = new ArrayList<>();
        List<CoWorkHourPageRespVo> respPlan = new ArrayList<>();
        List<CoWorkHourPageRespVo> respTask = new ArrayList<>();
//        if (WorkHourBaseEnum.PLAN.getValue().equals(req.getType())) {
////            respPlan = coPlanManageService.workHourPlanStatistics(req);
//        } else if (WorkHourBaseEnum.TASK.getValue().equals(req.getType())) {
//            respTask = coTaskManageService.workHourTaskStatistics(req);
//        } else {
////            respPlan = coPlanManageService.workHourPlanStatistics(req);
//            respTask = coTaskManageService.workHourTaskStatistics(req);
//        }
        //获取创建人翻译
        List<Long> userIds = new ArrayList<>();
        List<Long> planUsers = respPlan.stream().map(CoWorkHourPageRespVo::getCreateBy).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(planUsers)) {
            userIds.addAll(planUsers);
        }
        List<Long> taskUsers = respTask.stream().map(CoWorkHourPageRespVo::getCreateBy).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(taskUsers)) {
            userIds.addAll(taskUsers);
        }
        Map<Long, SysUser> userMap = sysUserQueryService.getUserMapByUserIds(userIds);
        execUserSet(respPlan, userMap);
        execUserSet(respTask, userMap);
        //封装父子级关系
        if (!respPlan.isEmpty()) {
            allData.addAll(parentHandler(respPlan));
        }
        if (!respTask.isEmpty()) {
            allData.addAll(parentHandler(respTask));
        }
        //处理合并分页逻辑
        // 计算跳过的元素数量
        int startIndex = (req.getPageNum() - 1) * req.getPageSize();

        Page<CoWorkHourPageRespVo> resp = new Page<>();
        // 使用Stream API进行分页
        List<CoWorkHourPageRespVo> result = allData.stream()
                // 跳过前n个元素，n为当前页码减一乘以每页大小
                .skip(startIndex)
                // 限制结果数量为每页大小
                .limit(req.getPageSize())
                .collect(Collectors.toList());

        //处理业务的预计工时和实际工时
        workHourHandler(result);
        //处理分页返回
        resp.setPages(req.getPageNum());
        resp.setSize(req.getPageSize());
        resp.setTotal(allData.size());
        resp.setRecords(result);

        return BaseResult.ofSuccess(resp);
    }

    /**
     * 处理人员类型
     *
     * @param respTask 处理的集合
     * @param userMap  人员映射
     */
    private static void execUserSet(List<CoWorkHourPageRespVo> respTask, Map<Long, SysUser> userMap) {
        for (CoWorkHourPageRespVo co : respTask) {
            SysUser sysUser = userMap.get(co.getCreateBy());
            if (sysUser != null) {
                co.setCreateName(sysUser.getRealName());
            }
            if (co.getManagerNameStr() != null) {
                String[] managerArray = co.getManagerNameStr().split(",");
                co.setManagerNames(CollUtil.newHashSet(managerArray));
            }

            if (co.getRemindNameStr() != null) {
                String[] remindArray = co.getRemindNameStr().split(",");
                co.setRemindNames(CollUtil.newHashSet(remindArray));
            }
        }
    }

    /**
     * 处理预计工时和实际工时
     *
     * @param result 返回数据集
     */
    private void workHourHandler(List<CoWorkHourPageRespVo> result) {
        //区分任务和计划处理
        List<CoWorkHourPageRespVo> planDataList = new ArrayList<>();
        List<CoWorkHourPageRespVo> taskDataList = new ArrayList<>();
        for (CoWorkHourPageRespVo data : result) {
            if (WorkHourBaseEnum.PLAN.getPlateName().equals(data.getType())) {
                planDataList.add(data);
            } else if (WorkHourBaseEnum.TASK.getPlateName().equals(data.getType())) {
                taskDataList.add(data);
            }
        }
        result.clear();
        //处理计划的工时信息
        if (!planDataList.isEmpty()) {
            Set<Long> planIds = new HashSet<>();
            for (CoWorkHourPageRespVo plan : planDataList) {
                planIds.add(plan.getId());
            }
            List<CoPlanManage> subPlanData = coPlanManageService.list(new LambdaQueryWrapper<CoPlanManage>()
                    .in(CoPlanManage::getParentPlanId, planIds)
                    .eq(CoPlanManage::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
            List<Long> list = subPlanData.stream().map(CoPlanManage::getPlanId).toList();
            List<CoPlanManage> ssPlanData = new ArrayList<>();
            if (!list.isEmpty()) {
                ssPlanData = coPlanManageService.list(new LambdaQueryWrapper<CoPlanManage>()
                        .in(CoPlanManage::getParentPlanId, list)
                        .eq(CoPlanManage::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
            }
            //记录预估工时之和以及实际工时之和
            Map<Long, Double> subEstimatedWorkHour = new HashMap<>();
            Map<Long, Double> subActualWorkHour = new HashMap<>();
            //计算第二层工时总和
            calPlanWorkHour(ssPlanData, subEstimatedWorkHour, subActualWorkHour);
            //计算顶层工时之和
            calPlanWorkHour(subPlanData, subEstimatedWorkHour, subActualWorkHour);
            calWorkHour(result, planDataList, subEstimatedWorkHour, subActualWorkHour);
        }
        //处理任务的工时信息
        if (!taskDataList.isEmpty()) {
            Set<Long> taskIds = new HashSet<>();
            for (CoWorkHourPageRespVo task : taskDataList) {
                taskIds.add(task.getId());
            }
            List<CoTaskManage> subTaskData = coTaskManageService.list(new LambdaQueryWrapper<CoTaskManage>()
                    .in(CoTaskManage::getParentTaskId, taskIds)
                    .eq(CoTaskManage::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
            List<Long> list = subTaskData.stream().map(CoTaskManage::getTaskId).toList();
            List<CoTaskManage> ssTaskData = new ArrayList<>();
            if (!list.isEmpty()) {
                ssTaskData = coTaskManageService.list(new LambdaQueryWrapper<CoTaskManage>()
                        .in(CoTaskManage::getParentTaskId, list)
                        .eq(CoTaskManage::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
            }
            //记录预估工时之和以及实际工时之和
            Map<Long, Double> subEstimatedWorkHour = new HashMap<>();
            Map<Long, Double> subActualWorkHour = new HashMap<>();
            //计算第二层工时总和
            calTaskWorkHour(ssTaskData, subEstimatedWorkHour, subActualWorkHour);
            //计算顶层工时之和
            calTaskWorkHour(subTaskData, subEstimatedWorkHour, subActualWorkHour);
            calWorkHour(result, taskDataList, subEstimatedWorkHour, subActualWorkHour);
        }
    }

    /**
     * 处理工时
     *
     * @param result               返回结果
     * @param dataList             需处理集合
     * @param subEstimatedWorkHour 预估工时映射
     * @param subActualWorkHour    实际工时映射
     */
    private void calWorkHour(List<CoWorkHourPageRespVo> result, List<CoWorkHourPageRespVo> dataList, Map<Long, Double> subEstimatedWorkHour, Map<Long, Double> subActualWorkHour) {
        for (CoWorkHourPageRespVo task : dataList) {
            if (task.getSubWorkHours() != null && !task.getSubWorkHours().isEmpty()) {
                for (CoWorkHourPageRespVo subTask : task.getSubWorkHours()) {
                    doCalWorkHour(subEstimatedWorkHour, subActualWorkHour, subTask);
                }
            }
            doCalWorkHour(subEstimatedWorkHour, subActualWorkHour, task);
        }
        result.addAll(dataList);
    }

    /**
     * 计算工时
     *
     * @param subEstimatedWorkHour 预估工时映射
     * @param subActualWorkHour    实际工时映射
     * @param subTask              计算工时对象
     */
    private static void doCalWorkHour(Map<Long, Double> subEstimatedWorkHour, Map<Long, Double> subActualWorkHour, CoWorkHourPageRespVo subTask) {
        if (subEstimatedWorkHour.get(subTask.getId()) != null) {
            if (subTask.getEstimatedWorkHour() != null) {
                subTask.setEstimatedWorkHour(subTask.getEstimatedWorkHour() + subEstimatedWorkHour.get(subTask.getId()));
            } else {
                subTask.setEstimatedWorkHour(subEstimatedWorkHour.get(subTask.getId()));
            }
        } else {
            if (subTask.getEstimatedWorkHour() == null) {
                subTask.setEstimatedWorkHour(0.0);
            }
        }
        if (subActualWorkHour.get(subTask.getId()) != null) {
            if (subTask.getActualWorkHour() != null) {
                subTask.setActualWorkHour(subTask.getActualWorkHour() + subActualWorkHour.get(subTask.getId()));
            } else {
                subTask.setActualWorkHour(subActualWorkHour.get(subTask.getId()));
            }
        } else {
            if (subTask.getActualWorkHour() == null) {
                subTask.setActualWorkHour(0.0);
            }
        }
    }

    /**
     * 计算任务工时之和
     *
     * @param subTaskData          任务对象集合
     * @param subEstimatedWorkHour 预估工时映射
     * @param subActualWorkHour    实际工时映射
     */
    private void calTaskWorkHour(List<CoTaskManage> subTaskData, Map<Long, Double> subEstimatedWorkHour, Map<Long, Double> subActualWorkHour) {
        if (!subTaskData.isEmpty()) {
            System.out.println("待写");
//            for (CoTaskManage task : subTaskData) {
//                //增加当前数据的工时
//                if (subEstimatedWorkHour.get(task.getTaskId()) != null && task.getEstimatedWorkHour() != null) {
//                    subEstimatedWorkHour.put(task.getTaskId(), task.getEstimatedWorkHour() + subEstimatedWorkHour.get(task.getTaskId()));
//                }
//                if (subActualWorkHour.get(task.getTaskId()) != null && task.getActualWorkHour() != null) {
//                    subActualWorkHour.put(task.getTaskId(), task.getActualWorkHour() + subActualWorkHour.get(task.getTaskId()));
//                }
//
//                //计算父级数据工时
//                if (subEstimatedWorkHour.containsKey(task.getParentTaskId())) {
//                    Double dataHour = subEstimatedWorkHour.get(task.getParentTaskId());
//                    if (subEstimatedWorkHour.containsKey(task.getTaskId())) {
//                        subEstimatedWorkHour.put(task.getParentTaskId(), dataHour + subEstimatedWorkHour.get(task.getTaskId()));
//                    } else {
//                        if (task.getEstimatedWorkHour() != null) {
//                            subEstimatedWorkHour.put(task.getParentTaskId(), dataHour + task.getEstimatedWorkHour());
//                        }
//                    }
//                } else {
//                    if (subEstimatedWorkHour.containsKey(task.getTaskId())) {
//                        subEstimatedWorkHour.put(task.getParentTaskId(), subEstimatedWorkHour.get(task.getTaskId()));
//                    } else {
//                        if (task.getEstimatedWorkHour() != null) {
//                            subEstimatedWorkHour.put(task.getParentTaskId(), task.getEstimatedWorkHour());
//                        } else {
//                            subEstimatedWorkHour.put(task.getParentTaskId(), 0.0);
//                        }
//                    }
//                }
//                if (subActualWorkHour.containsKey(task.getParentTaskId())) {
//                    Double dataHour = subActualWorkHour.get(task.getParentTaskId());
//                    if (subActualWorkHour.containsKey(task.getTaskId())) {
//                        subActualWorkHour.put(task.getParentTaskId(), dataHour + subActualWorkHour.get(task.getTaskId()));
//                    } else {
//                        if (task.getActualWorkHour() != null) {
//                            subActualWorkHour.put(task.getParentTaskId(), dataHour + task.getActualWorkHour());
//                        }
//                    }
//                } else {
//                    if (subActualWorkHour.containsKey(task.getTaskId())) {
//                        subActualWorkHour.put(task.getParentTaskId(), subActualWorkHour.get(task.getTaskId()));
//                    } else {
//                        if (task.getActualWorkHour() != null) {
//                            subActualWorkHour.put(task.getParentTaskId(), task.getActualWorkHour());
//                        } else {
//                            subActualWorkHour.put(task.getParentTaskId(), 0.0);
//                        }
//                    }
//                }
//            }
        }
    }

    /**
     * 计算计划工时之和
     *
     * @param subPlanData          计划对象集合
     * @param subEstimatedWorkHour 预估工时映射
     * @param subActualWorkHour    实际工时映射
     */
    private static void calPlanWorkHour(List<CoPlanManage> subPlanData, Map<Long, Double> subEstimatedWorkHour, Map<Long, Double> subActualWorkHour) {
//        if (!subPlanData.isEmpty()) {
//            for (CoPlanManage plan : subPlanData) {
//                //计算当前数据工时
//                if (subEstimatedWorkHour.get(plan.getPlanId()) != null && plan.getEstimatedWorkHour() != null) {
//                    subEstimatedWorkHour.put(plan.getPlanId(), plan.getEstimatedWorkHour() + subEstimatedWorkHour.get(plan.getPlanId()));
//                }
//                if (subActualWorkHour.get(plan.getPlanId()) != null && plan.getActualWorkHour() != null) {
//                    subActualWorkHour.put(plan.getPlanId(), plan.getActualWorkHour() + subActualWorkHour.get(plan.getPlanId()));
//                }
//                //计算父级数据工时
//                if (subEstimatedWorkHour.containsKey(plan.getParentPlanId())) {
//                    Double dataHour = subEstimatedWorkHour.get(plan.getParentPlanId());
//                    if (subEstimatedWorkHour.containsKey(plan.getPlanId())) {
//                        subEstimatedWorkHour.put(plan.getParentPlanId(), dataHour + subEstimatedWorkHour.get(plan.getPlanId()));
//                    } else {
//                        if (plan.getEstimatedWorkHour() != null) {
//                            subEstimatedWorkHour.put(plan.getParentPlanId(), dataHour + plan.getEstimatedWorkHour());
//                        }
//                    }
//                } else {
//                    if (subEstimatedWorkHour.containsKey(plan.getPlanId())) {
//                        subEstimatedWorkHour.put(plan.getParentPlanId(), subEstimatedWorkHour.get(plan.getPlanId()));
//                    } else {
//                        if (plan.getEstimatedWorkHour() != null) {
//                            subEstimatedWorkHour.put(plan.getParentPlanId(), plan.getEstimatedWorkHour());
//                        } else {
//                            subEstimatedWorkHour.put(plan.getParentPlanId(), 0.0);
//                        }
//                    }
//                }
//
//                if (subActualWorkHour.containsKey(plan.getParentPlanId())) {
//                    Double dataHour = subActualWorkHour.get(plan.getParentPlanId());
//                    if (subActualWorkHour.containsKey(plan.getPlanId())) {
//                        subActualWorkHour.put(plan.getParentPlanId(), dataHour + subActualWorkHour.get(plan.getPlanId()));
//                    } else {
//                        if (plan.getActualWorkHour() != null) {
//                            subActualWorkHour.put(plan.getParentPlanId(), dataHour + plan.getActualWorkHour());
//                        }
//                    }
//                } else {
//                    if (subActualWorkHour.containsKey(plan.getPlanId())) {
//                        subActualWorkHour.put(plan.getParentPlanId(), subActualWorkHour.get(plan.getPlanId()));
//                    } else {
//                        if (plan.getActualWorkHour() != null) {
//                            subActualWorkHour.put(plan.getParentPlanId(), plan.getActualWorkHour());
//                        } else {
//                            subActualWorkHour.put(plan.getParentPlanId(), 0.0);
//                        }
//                    }
//                }
//            }
//        }
    }

    /**
     * 处理父子级关系
     *
     * @param respPlan
     * @return
     */
    private List<CoWorkHourPageRespVo> parentHandler(List<CoWorkHourPageRespVo> respPlan) {
        //遍历生成parentId -> List<resp>的映射
        Map<Long, List<CoWorkHourPageRespVo>> parentToList = new HashMap<>();
        //记录可加入到当前集合父级的所有子级数据
        Set<Long> parentIds = respPlan.stream().map(CoWorkHourPageRespVo::getId).collect(Collectors.toSet());
        List<CoWorkHourPageRespVo> deleteDatas = new ArrayList<>();
        for (CoWorkHourPageRespVo res : respPlan) {
            if (res.getParentId() != null && parentIds.contains(res.getParentId())) {
                if (parentToList.containsKey(res.getParentId())) {
                    List<CoWorkHourPageRespVo> respVoList = parentToList.get(res.getParentId());
                    respVoList.add(res);
                    parentToList.put(res.getParentId(), respVoList);
                } else {
                    List<CoWorkHourPageRespVo> respVoList = new ArrayList<>();
                    respVoList.add(res);
                    parentToList.put(res.getParentId(), respVoList);
                }
                deleteDatas.add(res);
            }
        }
        //去除已经加入子级的数据
        respPlan.removeAll(deleteDatas);
        //处理数据的子级信息
        childrenHandleIterative(respPlan, parentToList);
        return respPlan;
    }

    /**
     * 迭代处理工作小时数据，构建包含所有层次子元素的结构。
     *
     * @param respPlan     初始的工作小时数据列表，包含所有元素。
     * @param parentToList 一个映射，键为父元素ID，值为其直接子元素列表。
     */
    private void childrenHandleIterative(List<CoWorkHourPageRespVo> respPlan, Map<Long, List<CoWorkHourPageRespVo>> parentToList) {
        // 使用双端队列作为栈，便于添加和移除操作
        Deque<CoWorkHourPageRespVo> stack = new ArrayDeque<>();

        // 直接将所有元素加入栈中，不再筛选顶层元素
        stack.addAll(respPlan);

        // 用于存储最终处理过的元素（包含所有层级关系）
        List<CoWorkHourPageRespVo> processedElements = new ArrayList<>(respPlan.size());

        // 主处理循环
        while (!stack.isEmpty()) {
            CoWorkHourPageRespVo current = stack.pop();

            // 获取当前元素的直接子元素列表
            List<CoWorkHourPageRespVo> children = parentToList.get(current.getId());
            if (children != null) {
                // 递归处理每个子元素及其子孙元素，然后设置到当前元素的子元素列表
                List<CoWorkHourPageRespVo> subWorkHours = handleChildrenRecursively(children, parentToList);
                current.setSubWorkHours(subWorkHours);
            }

            // 添加当前处理过的元素到结果列表
            processedElements.add(current);
        }

        // 更新原集合，移除已被包含在子元素中的项目，确保每个元素只出现一次
        respPlan.clear();
        respPlan.addAll(processedElements);
    }

    /**
     * 递归处理元素的子元素，确保所有层次的子元素都被正确处理。
     *
     * @param children     当前需要处理的子元素列表。
     * @param parentToList 父子元素映射关系。
     * @return 处理完毕的子元素列表，包含所有子孙元素。
     */
    private List<CoWorkHourPageRespVo> handleChildrenRecursively(List<CoWorkHourPageRespVo> children, Map<Long, List<CoWorkHourPageRespVo>> parentToList) {
        List<CoWorkHourPageRespVo> subWorkHours = new ArrayList<>();

        // 遍历当前层的子元素
        for (CoWorkHourPageRespVo child : children) {
            List<CoWorkHourPageRespVo> childData = parentToList.get(child.getId());
            // 对每个子元素递归处理其子元素列表
            if (childData != null) {
                List<CoWorkHourPageRespVo> grandchildren = handleChildrenRecursively(childData, parentToList);
                child.setSubWorkHours(grandchildren); // 设置当前子元素的子元素列表
            }
            subWorkHours.add(child); // 将当前子元素加入其父元素的子元素列表
        }

        return subWorkHours; // 返回处理过的子元素列表，供上一层使用
    }

    /**
     * 分页查询负责人维度的工时统计
     *
     * @param req 查询条件
     * @return 统计结果
     */
    public BaseResult<Page<CoWorkHourManagerPageRespVo>> statisticsManager(CoWorkHourManagerReqVo req) {
        Page<CoWorkHourManagerPageRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<CoWorkHourManagerPageRespVo> result = coPlanManageService.pageWorkHour(page, req);
        List<CoWorkHourManagerPageRespVo> records = result.getRecords();
        for (CoWorkHourManagerPageRespVo work : records) {
            String[] split = work.getIdList().split(",");
            List<Long> workerIds = new ArrayList<>();
            if (split.length > 0) {
                for (int i = 0; i < split.length; i++) {
                    Long id = Convert.toLong(split[i]);
                    if (id != null) {
                        workerIds.add(id);
                    }
                }
            }
            if (work.getActualWorkHourTotal() == null) {
                work.setActualWorkHourTotal(0.0);
            }
            if (work.getEstimatedWorkHourTotal() == null) {
                work.setEstimatedWorkHourTotal(0.0);
            }
            work.setWorkIds(workerIds);
            work.setWorkCount(workerIds.size());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 分页查询id下的所有计划和任务
     *
     * @param req 查询条件
     * @return 统计结果
     */
    public BaseResult<Page<CoWorkItemPageRespVo>> coWorkItem(CoWorkItemReqVo req) {
        if (req.getIds().isEmpty()) {
            throw new ServiceException(CoErrorCode.E71710);
        }
        Page<CoWorkItemPageRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<CoWorkItemPageRespVo> result = coPlanManageService.coWorkItem(page, req);
        List<CoWorkItemPageRespVo> records = result.getRecords();
        for (CoWorkItemPageRespVo work : records) {
            if (work.getActualWorkHourTotal() == null) {
                work.setActualWorkHourTotal(0.0);
            }
            work.setStateStr(PlanStateEnum.getByValue(work.getState()).getStateName());
        }
        return BaseResult.ofSuccess(result);
    }
}
