package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizOaAnnouncementService;
import com.huake.erp.business.vo.dto.AnnouncementOptionVo;
import com.huake.erp.business.vo.req.BizOaAnnouncementOperateVo;
import com.huake.erp.business.vo.req.BizOaAnnouncementSaveVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementDetailVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementPageReqVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementPageRespVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadListVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadRespVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadSummaryRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 行政-通知公告控制层
 *
 * @author huake
 * @since 2026-08-17
 */
@Api(tags = "行政-通知公告")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "oa/announcement")
public class BizOaAnnouncementController {

    @Resource
    private BizOaAnnouncementService announcementService;

    /**
     * 分页查询（管理视图）
     */
    @ApiOperation("分页查询公告(管理视图)")
    @PostMapping("/page")
    public BaseResult<Page<BizOaAnnouncementPageRespVo>> page(@RequestBody BizOaAnnouncementPageReqVo reqVo) {
        return announcementService.page(reqVo);
    }

    /**
     * 分页查询（接收人可见视图）
     */
    @ApiOperation("分页查询公告(接收人可见)")
    @PostMapping("/visiblePage")
    public BaseResult<Page<BizOaAnnouncementPageRespVo>> visiblePage(@RequestBody BizOaAnnouncementPageReqVo reqVo) {
        return announcementService.visiblePage(reqVo);
    }

    /**
     * 分页查询（app接收人可见视图）
     */
    @ApiOperation("分页查询公告(接收人可见)")
    @PostMapping("/visiblePage/app")
    public BaseResult<Page<BizOaAnnouncementPageRespVo>> visiblePageApp(@RequestBody BizOaAnnouncementPageReqVo reqVo) {
        return announcementService.visiblePageApp(reqVo);
    }

    /**
     * 公告详情
     */
    @ApiOperation("公告详情")
    @GetMapping("/detail/{id}")
    public BaseResult<BizOaAnnouncementDetailVo> detail(@PathVariable("id") Long id) {
        return announcementService.detail(id);
    }

    /**
     * 已读记录分页
     */
    @ApiOperation("已读记录分页")
    @PostMapping("/readList")
    public BaseResult<List<BizOaAnnouncementReadRespVo>> readList(@RequestBody BizOaAnnouncementReadListVo readListVo) {
        return announcementService.readList(readListVo);
    }

    /**
     * 当前发布版本的已读、未读人数。
     */
    @ApiOperation("公告已读未读统计")
    @GetMapping("/readSummary/{id}")
    public BaseResult<BizOaAnnouncementReadSummaryRespVo> readSummary(@PathVariable("id") Long id) {
        return announcementService.readSummary(id);
    }

    /**
     * 保存（未发布）
     */
    @ApiOperation("保存")
    @PostMapping("/save")
    @SysLog(value = "保存公告", logType = LogEnumType.INSERT)
    public BaseResult<Long> save(@Validated @RequestBody BizOaAnnouncementSaveVo saveVo) {
        return announcementService.save(saveVo);
    }

    /**
     * 发布（无 PCS 审核模型时直接发布）
     */
    @ApiOperation("发布")
    @PostMapping("/publish")
    @SysLog(value = "发布公告", logType = LogEnumType.UPDATE)
    public BaseResult<Long> publish(@Validated @RequestBody BizOaAnnouncementSaveVo saveVo) {
        return announcementService.publish(saveVo);
    }

    /**
     * 保存并提交（按请求中的 PCS 模型进入审核；无模型时自动通过发布）
     */
    @ApiOperation("保存并提交")
    @PostMapping("/submit")
    @SysLog(value = "提交公告", logType = LogEnumType.UPDATE)
    public BaseResult<Long> submit(@Validated @RequestBody BizOaAnnouncementSaveVo saveVo) {
        return announcementService.submit(saveVo);
    }

    /**
     * 撤回
     */
    @ApiOperation("撤回公告")
    @PostMapping("/recall")
    @SysLog(value = "撤回公告", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> recall(@RequestBody BizOaAnnouncementOperateVo operateVo) {
        return announcementService.recall(operateVo.getAnnouncementId());
    }

    /**
     * 置顶/取消置顶
     */
    @ApiOperation("置顶/取消置顶")
    @PostMapping("/pin")
    @SysLog(value = "公告置顶", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> pin(@RequestBody BizOaAnnouncementOperateVo operateVo) {
        return announcementService.pin(operateVo);
    }

    /**
     * 删除（进入回收站）
     */
    @ApiOperation("删除公告(进入回收站)")
    @PostMapping("/delete")
    @SysLog(value = "删除公告", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> ids) {
        return announcementService.delete(ids);
    }

    /**
     * 归档
     */
    @ApiOperation("归档公告")
    @PostMapping("/archive")
    @SysLog(value = "归档公告", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> archive(@RequestBody List<Long> ids) {
        return announcementService.archive(ids);
    }

    /**
     * 取消归档
     */
    @ApiOperation("取消归档")
    @PostMapping("/unarchive")
    @SysLog(value = "取消归档公告", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> unarchive(@RequestBody List<Long> ids) {
        return announcementService.unarchive(ids);
    }

    /**
     * 恢复公告
     */
    @ApiOperation("恢复公告")
    @PostMapping("/recycle/restore")
    @SysLog(value = "恢复公告", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> restore(@RequestBody BizOaAnnouncementOperateVo operateVo) {
        return announcementService.restore(operateVo.getAnnouncementId());
    }

    /**
     * 回收站彻底删除
     */
    @ApiOperation("彻底删除")
    @PostMapping("/recycle/permanentDelete")
    @SysLog(value = "彻底删除公告", logType = LogEnumType.DEL)
    public BaseResult<Boolean> permanentDelete(@RequestBody List<Long> ids) {
        return announcementService.permanentDelete(ids);
    }

    /**
     * 确认已知晓（要求确认已读开启时，接收人显式确认，不允许撤销）
     */
    @ApiOperation("确认已知晓")
    @PostMapping("/acknowledge")
    @SysLog(value = "确认公告已知晓", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> acknowledge(@RequestParam Long id) {
        return announcementService.acknowledge(id);
    }

    /**
     * 确认已读（兼容别名，等同确认已知晓）
     */
    @ApiOperation("确认已读")
    @PostMapping("/confirmRead")
    @SysLog(value = "确认公告已读", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> confirmRead(@RequestParam Long id) {
        return announcementService.acknowledge(id);
    }

    /**
     * 下拉枚举
     */
    @ApiOperation("下拉枚举")
    @GetMapping("/options")
    public BaseResult<List<AnnouncementOptionVo>> options(@RequestParam String type) {
        return announcementService.options(type);
    }

    /**
     * 工作台未读公告数
     */
    @ApiOperation("工作台未读公告数")
    @GetMapping("/workbench/unreadCount")
    public BaseResult<Long> workbenchUnreadCount() {
        return announcementService.workbenchUnreadCount();
    }

    @ApiOperation("创建人漏斗筛选")
    @PostMapping("/funnel/creator")
    public BaseResult<Page<UserIdName>> funnelCreator(@RequestBody BizOaAnnouncementPageReqVo reqVo) {
        return announcementService.funnelCreator(reqVo);
    }
}
