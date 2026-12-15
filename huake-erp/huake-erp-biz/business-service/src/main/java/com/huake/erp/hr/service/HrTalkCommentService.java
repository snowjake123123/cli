package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.HrTalkComment;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.dao.HrTalkCommentMapper;
import com.huake.erp.hr.vo.req.HrTalkCommentDeleteReqVo;
import com.huake.erp.hr.vo.req.HrTalkCommentPageReqVo;
import com.huake.erp.hr.vo.req.HrTalkCommentUpsertVo;
import com.huake.erp.hr.vo.resp.HrTalkCommentPageRespVo;
import com.huake.erp.model.base.enums.TaskBaseEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.service.SysAccountService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 面谈动态评论 服务实现类（任务可见即可评论和查看，不限状态与角色；仅本人可删除）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Service
public class HrTalkCommentService extends ServiceImpl<HrTalkCommentMapper, HrTalkComment> {

    @Resource
    private HrTalkCommentMapper hrTalkCommentMapper;

    @Resource
    private HrTalkTaskService hrTalkTaskService;

    @Resource
    private SysAccountService sysAccountService;

    /**
     * 分页查询任务动态评论（时间倒序最新在前，同会议评论口径；任务可见即可查）
     *
     * @param reqVo 分页条件
     * @return 评论分页数据
     */
    public Page<HrTalkCommentPageRespVo> page(HrTalkCommentPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 1. 校验任务可见（任务可见即可查动态评论）
        hrTalkTaskService.requireVisibleTask(reqVo.getTalkId(), user);
        // 2. 按任务查评论动态（时间倒序，同秒按 id 倒序稳定排序）并组装分页响应
        Page<HrTalkComment> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrTalkComment> result = hrTalkCommentMapper.selectPage(page, new LambdaQueryWrapper<HrTalkComment>()
                .eq(HrTalkComment::getTalkId, reqVo.getTalkId())
                .orderByDesc(HrTalkComment::getCreateTime)
                .orderByDesc(HrTalkComment::getId));
        Page<HrTalkCommentPageRespVo> respPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        // Page 默认 records 为不可变空集合，需新建可变列表组装结果后再回填
        List<HrTalkCommentPageRespVo> records = new ArrayList<>(result.getRecords().size());
        for (HrTalkComment comment : result.getRecords()) {
            HrTalkCommentPageRespVo respVo = new HrTalkCommentPageRespVo();
            respVo.setId(comment.getId());
            respVo.setUserId(comment.getUserId());
            respVo.setUserName(comment.getUserName());
            respVo.setContent(comment.getContent());
            // 兼容历史系统创建动态，仅在返回时统一文案。
            if (TaskBaseEnum.DYNAMIC.getValue().equals(comment.getCommentType()) && comment.getUserId() == null
                    && "系统生成创建了面谈".equals(comment.getContent())) {
                respVo.setContent("系统创建了面谈");
            }
            respVo.setCommentType(comment.getCommentType());
            respVo.setParentId(comment.getParentId());
            respVo.setCreateTime(comment.getCreateTime());
            records.add(respVo);
        }
        // 3. 批量补评论人用户头像访问路径（一次性按账号批量查，避免逐条回表；未设置头像留空由前端回落用户默认头像）
        fillAvatarPaths(records);
        respPage.setRecords(records);
        return respPage;
    }

    /**
     * 批量填充评论人头像访问路径（用户id集合一次查账号头像，避免逐条回表；系统动态无账号跳过）
     *
     * @param records 评论动态分页记录（原地回填 avatarPath）
     */
    private void fillAvatarPaths(List<HrTalkCommentPageRespVo> records) {
        List<Long> userIds = records.stream().map(HrTalkCommentPageRespVo::getUserId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        Map<Long, String> avatarMap = new HashMap<>(sysAccountService.getAvatarMapByUserIds(userIds));
        for (HrTalkCommentPageRespVo record : records) {
            if (record.getUserId() != null) {
                record.setAvatarPath(avatarMap.get(record.getUserId()));
            }
        }
    }

    /**
     * 发表评论（任务可见即可评论，不限面谈状态与角色）
     *
     * @param reqVo 评论内容
     * @return 影响行数
     */
    public Integer insert(HrTalkCommentUpsertVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 1. 能看到这条面谈就能评论，参与人、被面谈人同样可以
        hrTalkTaskService.requireVisibleTask(reqVo.getTalkId(), user);
        // 2. 写评论（冗余姓名，分页展示不回表；回复挂载父级评论）
        HrTalkComment comment = new HrTalkComment();
        comment.setTalkId(reqVo.getTalkId());
        comment.setUserId(user.getUserId());
        comment.setUserName(user.getRealName());
        comment.setContent(reqVo.getContent());
        comment.setCommentType(TaskBaseEnum.COMMENTS.getValue());
        comment.setParentId(reqVo.getParentId());
        comment.setOrgId(user.getOrgId());
        this.save(comment);
        return 1;
    }

    /**
     * 写系统动态（任务创建/状态流转自动记录，前端动态页签展示；走内部调用不做评论权限校验）
     *
     * @param talkId  面谈任务id
     * @param content 动态内容（中文模板，与操作记录中文明细同口径）
     * @param user    操作人（无登录上下文的跑批量为 null，按系统生成落库）
     */
    public void insertDynamic(Long talkId, String content, SimpleUserInfo user) {
        HrTalkComment dynamic = new HrTalkComment();
        dynamic.setTalkId(talkId);
        dynamic.setUserId(user != null ? user.getUserId() : null);
        dynamic.setUserName(user != null ? user.getRealName() : null);
        dynamic.setContent(content);
        dynamic.setCommentType(TaskBaseEnum.DYNAMIC.getValue());
        if (user != null) {
            dynamic.setOrgId(user.getOrgId());
        }
        this.save(dynamic);
    }

    /**
     * 批量记录系统创建动态（跑批生成任务，内容"系统创建了面谈"；循环外批量提交，对齐操作记录 recordSystemCreate）
     *
     * @param tasks 生成的任务集合
     */
    public void recordSystemCreate(List<HrTalkTask> tasks) {
        if (CollUtil.isEmpty(tasks)) {
            return;
        }
        List<HrTalkComment> dynamics = new ArrayList<>(tasks.size());
        for (HrTalkTask task : tasks) {
            HrTalkComment dynamic = new HrTalkComment();
            dynamic.setTalkId(task.getId());
            dynamic.setContent("系统创建了面谈");
            dynamic.setCommentType(TaskBaseEnum.DYNAMIC.getValue());
            dynamic.setOrgId(task.getOrgId());
            // 自动生成无登录上下文，租户必须取任务，不能依赖公共字段自动填充。
            dynamic.setTenantId(task.getTenantId());
            dynamics.add(dynamic);
        }
        this.saveBatch(dynamics);
    }

    /**
     * 删除本人评论（仅发布人可删）
     *
     * @param reqVo 删除条件
     * @return 影响行数
     */
    public Integer delete(HrTalkCommentDeleteReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkComment comment = this.getById(reqVo.getId());
        if (comment == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_COMMENT_NOT_EXISTS);
        }
        if (!Objects.equals(comment.getUserId(), simpleUser.getUserId())) {
            throw new ServiceException(HrErrorCode.HR_TALK_COMMENT_NO_DELETE_PERMISSION);
        }
        hrTalkTaskService.requireVisibleTask(comment.getTalkId(), SecurityUtil.getUser());
        // 回复随被回复删除级联：先批量取全部后代再批量删除，同操作记录批量能力
        List<Long> cascadeIds = new ArrayList<>();
        cascadeIds.add(comment.getId());
        collectChildrenIds(comment.getId(), cascadeIds);
        this.removeBatchByIds(cascadeIds);
        return 1;
    }

    /**
     * 分批收集全部子孙回复id（删除级联用；按父 id 批量查，避免逐条递归查库）
     *
     * @param parentId 父级评论id
     * @param ids      累计的评论id集合
     */
    private void collectChildrenIds(Long parentId, List<Long> ids) {
        List<Long> levelIds = new ArrayList<>();
        levelIds.add(parentId);
        while (!levelIds.isEmpty()) {
            List<HrTalkComment> level = this.list(new LambdaQueryWrapper<HrTalkComment>()
                    .select(HrTalkComment::getId)
                    .in(HrTalkComment::getParentId, levelIds));
            levelIds = new ArrayList<>(level.size());
            for (HrTalkComment child : level) {
                ids.add(child.getId());
                levelIds.add(child.getId());
            }
        }
    }
}
