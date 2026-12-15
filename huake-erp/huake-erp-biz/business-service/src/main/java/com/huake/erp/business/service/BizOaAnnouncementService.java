package com.huake.erp.business.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.dto.AnnouncementOptionVo;
import com.huake.erp.business.vo.req.BizOaAnnouncementOperateVo;
import com.huake.erp.business.vo.req.BizOaAnnouncementSaveVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementDetailVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementPageReqVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementPageRespVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadListVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadRespVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadSummaryRespVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;

import java.util.List;

/**
 * 行政-通知公告服务层接口
 *
 * @author huake
 * @since 2026-08-17
 */
public interface BizOaAnnouncementService {

    /**
     * 分页查询（管理视图，含各生命周期状态）
     */
    BaseResult<Page<BizOaAnnouncementPageRespVo>> page(BizOaAnnouncementPageReqVo reqVo);

    /**
     * 分页查询（接收人可见视图，仅已发布且有效、当前用户命中接收人快照）
     */
    BaseResult<Page<BizOaAnnouncementPageRespVo>> visiblePage(BizOaAnnouncementPageReqVo reqVo);


    /**
     * 分页查询（接收人可见视图，仅已发布且有效、当前用户命中接收人快照）
     */
    BaseResult<Page<BizOaAnnouncementPageRespVo>> visiblePageApp(BizOaAnnouncementPageReqVo reqVo);


    /**
     * 公告详情（服务端复核发布版本有效性、接收人可见性与删除/撤回状态）
     */
    BaseResult<BizOaAnnouncementDetailVo> detail(Long announcementId);

    /**
     * 已读/阅读明细分页（按发布版本）
     */
    BaseResult<List<BizOaAnnouncementReadRespVo>> readList(BizOaAnnouncementReadListVo readListVo);

    /**
     * 当前发布版本的已读、未读人数。
     */
    BaseResult<BizOaAnnouncementReadSummaryRespVo> readSummary(Long announcementId);

    /**
     * 保存（未发布）
     */
    BaseResult<Long> save(BizOaAnnouncementSaveVo saveVo);

    /**
     * 发布（无 PCS 审核模型时，直接发布为新版本）
     */
    BaseResult<Long> publish(BizOaAnnouncementSaveVo saveVo);

    /**
     * 保存并提交（按请求中的 PCS 模型提交；无模型时自动通过发布）
     */
    BaseResult<Long> submit(BizOaAnnouncementSaveVo saveVo);

    /**
     * 撤回（已发布 → 未发布，停止接收人可见性；后续重发使用新发布版本）
     */
    BaseResult<Boolean> recall(Long announcementId);

    /**
     * 归档（仅已发布 → 已归档）
     */
    BaseResult<Boolean> archive(List<Long> ids);

    /**
     * 取消归档（已归档 → 已发布，保留原发布版本与阅读数据）
     */
    BaseResult<Boolean> unarchive(List<Long> ids);

    /**
     * 置顶/取消置顶
     */
    BaseResult<Boolean> pin(BizOaAnnouncementOperateVo operateVo);

    /**
     * 删除（进入回收站，标记已删除并记录删除前状态，保留30天）
     */
    BaseResult<Boolean> delete(List<Long> ids);

    /**
     * 回收站恢复（回滚至删除前状态，已发布沿用原发布版本阅读数据）
     */
    BaseResult<Boolean> restore(Long announcementId);

    /**
     * 回收站彻底删除（物理删除）
     */
    BaseResult<Boolean> permanentDelete(List<Long> ids);

    /**
     * 确认已知晓（要求确认已读开启时，记录确认人/时间/发布版本，不允许撤销）
     */
    BaseResult<Boolean> acknowledge(Long announcementId);

    /**
     * 工作台未读公告数
     */
    BaseResult<Long> workbenchUnreadCount();

    /**
     * 定时清理：到点发布待发布公告 + 置顶到期取消置顶 + 回收站满30天物理清理（供定时任务调用）
     */
    BaseResult<Boolean> cleanup();

    /**
     * 下拉枚举
     */
    BaseResult<List<AnnouncementOptionVo>> options(String type);

    /**
     * 创建人漏斗筛选
     */
    BaseResult<Page<UserIdName>> funnelCreator(BizOaAnnouncementPageReqVo reqVo);
}
