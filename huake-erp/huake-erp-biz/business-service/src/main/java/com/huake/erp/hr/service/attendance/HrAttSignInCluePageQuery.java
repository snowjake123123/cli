package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bo.dto.BoClueBasePageReqDto;
import com.huake.erp.bo.vo.BoClueBaseVo;
import com.huake.erp.bo.entity.BoClueContactRecords;

/**
 * 工作签到调用线索原分页的本地模块桥接，避免business-service反向依赖edm-service。
 *
 * @author lwk
 * @since 2026-10-21
 */
public interface HrAttSignInCluePageQuery {

    /**
     * 使用当前请求上下文调用原线索分页，不另行查询状态或权限。
     *
     * @param request 按目标线索ID限定的分页请求
     * @return 原分页查询结果，查询异常继续抛出
     */
    Page<BoClueBaseVo> list(BoClueBasePageReqDto request);

    /**
     * 创建线索跟进并返回主键，加入调用方的本地事务。
     *
     * @param clueId 线索ID
     * @param content 跟进内容
     * @param theme 由签到写入入口按纯文本前20个字符生成的主题
     * @return 联系记录ID
     */
    Long saveContact(Long clueId, String content, String theme);

    /**
     * 读取线索联系记录，组织和对象归属由调用方复核。
     *
     * @param id 联系记录ID
     * @return 联系记录，不存在时为空
     */
    BoClueContactRecords contact(Long id);
}
